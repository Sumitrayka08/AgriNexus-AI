import base64
import json
import os
import threading
from io import BytesIO
from typing import Optional

import numpy as np
import torch
import torch.nn as nn
from PIL import Image
from torchvision import models, transforms

from utils.remedies import get_remedy


class DiseaseClassifierService:
    def __init__(
        self,
        model_path: str,
        class_names_path: str,
        confidence_threshold: Optional[float] = None,
    ):
        self.device = torch.device("cpu")
        self.model_path = model_path
        self.class_names_path = class_names_path
        if confidence_threshold is not None:
            self.confidence_threshold = float(confidence_threshold)
        else:
            self.confidence_threshold = float(os.getenv("CONFIDENCE_THRESHOLD", "60.0"))
        self.class_names = []
        self.model = None
        self._gradcam_lock = threading.Lock()
        self.transform = transforms.Compose([
            transforms.Resize((224, 224)),
            transforms.ToTensor(),
            transforms.Normalize(
                [0.485, 0.456, 0.406],
                [0.229, 0.224, 0.225],
            ),
        ])

    def load_model(self):
        print(f"Loading class names from {self.class_names_path}...")
        with open(self.class_names_path, "r", encoding="utf-8") as f:
            self.class_names = json.load(f)

        print(f"Initializing MobileNetV2 architecture for {len(self.class_names)} classes...")
        self.model = models.mobilenet_v2(weights=None)
        self.model.classifier[1] = nn.Sequential(
            nn.Dropout(0.2),
            nn.Linear(self.model.classifier[1].in_features, len(self.class_names)),
        )

        print(f"Loading trained weights from {self.model_path}...")
        state_dict = torch.load(self.model_path, map_location=self.device, weights_only=True)
        self.model.load_state_dict(state_dict)
        self.model.to(self.device)
        self.model.eval()
        print("MobileNetV2 Plant Disease Classifier loaded successfully!")

    def predict(self, image_bytes: bytes, include_gradcam: bool = False) -> dict:
        if self.model is None:
            raise RuntimeError("Model is not initialized")

        image = Image.open(BytesIO(image_bytes)).convert("RGB")
        input_tensor = self.transform(image).unsqueeze(0).to(self.device)

        heatmap_base64: Optional[str] = None
        if include_gradcam:
            probabilities, heatmap_base64 = self._predict_with_gradcam(image, input_tensor)
        else:
            with torch.no_grad():
                outputs = self.model(input_tensor)
                probabilities = torch.softmax(outputs, dim=1)[0]

        k = min(3, len(self.class_names))
        top_probs, top_indices = torch.topk(probabilities, k=k)

        top_predictions = []
        for prob, idx in zip(top_probs, top_indices):
            cls_name = self.class_names[int(idx.item())]
            cls_conf = round(float(prob.item() * 100.0), 2)
            top_predictions.append({
                "disease": cls_name,
                "confidence": cls_conf,
                "recommendation": get_remedy(cls_name),
            })

        primary = top_predictions[0]
        return {
            "disease": primary["disease"],
            "confidence": primary["confidence"],
            "recommendation": primary["recommendation"],
            "top_predictions": top_predictions,
            "low_confidence": primary["confidence"] < self.confidence_threshold,
            "confidence_threshold": self.confidence_threshold,
            "heatmap_base64": heatmap_base64,
        }

    def _predict_with_gradcam(self, original_image: Image.Image, input_tensor: torch.Tensor):
        target_layer = self.model.features[-1]
        captured_activations = []
        captured_gradients = []

        def forward_hook(_module, _inp, output):
            captured_activations.append(output.detach())
            output.register_hook(lambda grad: captured_gradients.append(grad.detach()))

        with self._gradcam_lock:
            self.model.zero_grad(set_to_none=True)
            handle = target_layer.register_forward_hook(forward_hook)
            try:
                outputs = self.model(input_tensor)
                probabilities = torch.softmax(outputs, dim=1)[0].detach()
                predicted_index = int(probabilities.argmax().item())
                outputs[0, predicted_index].backward()
            finally:
                handle.remove()
                self.model.zero_grad(set_to_none=True)

        if not captured_activations or not captured_gradients:
            return probabilities, None

        activations = captured_activations[0][0]  # [C, H, W]
        gradients = captured_gradients[0][0]      # [C, H, W]
        weights = gradients.mean(dim=(1, 2), keepdim=True)
        cam = torch.relu((weights * activations).sum(dim=0)).cpu().numpy()

        max_val = float(cam.max()) if cam.size > 0 else 0.0
        if max_val > 0.0:
            cam = cam / max_val
        else:
            cam = np.zeros_like(cam, dtype=np.float32)

        heatmap_base64 = self._render_gradcam_overlay(original_image, cam)
        return probabilities, heatmap_base64

    @staticmethod
    def _render_gradcam_overlay(original_image: Image.Image, cam: np.ndarray) -> str:
        base_rgb = original_image.resize((224, 224), Image.BILINEAR)
        base_np = np.asarray(base_rgb, dtype=np.float32)

        cam_uint8 = np.clip(cam * 255.0, 0, 255).astype(np.uint8)
        cam_resized = np.asarray(
            Image.fromarray(cam_uint8, mode="L").resize((224, 224), Image.BILINEAR),
            dtype=np.float32,
        ) / 255.0

        # Smooth thermal colormap (deep blue -> cyan -> yellow -> red)
        r = np.clip(1.5 - np.abs(4.0 * cam_resized - 3.0), 0.0, 1.0)
        g = np.clip(1.5 - np.abs(4.0 * cam_resized - 2.0), 0.0, 1.0)
        b = np.clip(1.5 - np.abs(4.0 * cam_resized - 1.0), 0.0, 1.0)
        heat_rgb = np.stack([r, g, b], axis=-1) * 255.0

        overlay = np.clip(0.55 * base_np + 0.45 * heat_rgb, 0, 255).astype(np.uint8)
        buffer = BytesIO()
        Image.fromarray(overlay, mode="RGB").save(buffer, format="PNG")
        return base64.b64encode(buffer.getvalue()).decode("ascii")
