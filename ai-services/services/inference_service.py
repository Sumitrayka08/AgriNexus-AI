import base64
import gc
import json
import os
import threading
from io import BytesIO
from typing import Dict, List, Optional, Tuple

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
        self.class_names: List[str] = []
        self.supported_crops: List[str] = []
        self._crop_to_indices: Dict[str, List[int]] = {}
        self._crop_aliases: Dict[str, str] = {}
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

    @staticmethod
    def parse_crop_from_class_name(class_name: str) -> str:
        raw_prefix = class_name.split("___", 1)[0]
        return raw_prefix.replace("_", " ").strip()

    @staticmethod
    def _normalize_key(value: str) -> str:
        return " ".join(value.replace("_", " ").strip().lower().split())

    def _build_crop_index(self) -> None:
        crop_to_indices: Dict[str, List[int]] = {}
        aliases: Dict[str, str] = {}

        for idx, class_name in enumerate(self.class_names):
            raw_prefix = class_name.split("___", 1)[0]
            canonical = self.parse_crop_from_class_name(class_name)
            crop_to_indices.setdefault(canonical, []).append(idx)

            aliases[self._normalize_key(canonical)] = canonical
            aliases[self._normalize_key(raw_prefix)] = canonical
            # Common shorthand aliases (e.g. "Corn" -> "Corn (maize)", "Cherry" -> "Cherry (including sour)")
            short_head = canonical.split("(", 1)[0].split(",", 1)[0].strip()
            if short_head:
                aliases.setdefault(self._normalize_key(short_head), canonical)

        if "Pepper, bell" in crop_to_indices:
            aliases["bell pepper"] = "Pepper, bell"
        if "Corn (maize)" in crop_to_indices:
            aliases["maize"] = "Corn (maize)"

        self.supported_crops = list(crop_to_indices.keys())
        self._crop_to_indices = crop_to_indices
        self._crop_aliases = aliases

    def resolve_crop(self, crop_input: str) -> Tuple[str, List[int]]:
        normalized = self._normalize_key(crop_input)
        canonical = self._crop_aliases.get(normalized)
        if canonical is None or canonical not in self._crop_to_indices:
            raise ValueError(
                f"Unsupported crop '{crop_input}'. Supported crops: {', '.join(self.supported_crops)}"
            )
        return canonical, self._crop_to_indices[canonical]

    def load_model(self):
        print(f"Loading class names from {self.class_names_path}...")
        with open(self.class_names_path, "r", encoding="utf-8") as f:
            self.class_names = json.load(f)
        self._build_crop_index()

        print(f"Initializing MobileNetV2 architecture for {len(self.class_names)} classes across {len(self.supported_crops)} crops...")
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
        for param in self.model.parameters():
            param.requires_grad_(False)
        torch.set_num_threads(1)
        print("MobileNetV2 Plant Disease Classifier loaded successfully!")

    def predict(
        self,
        image_bytes: bytes,
        include_gradcam: bool = False,
        crop: Optional[str] = None,
    ) -> dict:
        if self.model is None:
            raise RuntimeError("Model is not initialized")

        selected_crop: Optional[str] = None
        allowed_indices: Optional[List[int]] = None
        crop_filter_applied = False

        if crop is not None and crop.strip() != "":
            selected_crop, allowed_indices = self.resolve_crop(crop)
            crop_filter_applied = True

        image = Image.open(BytesIO(image_bytes)).convert("RGB")
        # Bound decoded image dimensions so large camera uploads do not spike 512 MB CPU containers
        image.thumbnail((512, 512), Image.BILINEAR)
        input_tensor = self.transform(image).unsqueeze(0).to(self.device)

        heatmap_base64: Optional[str] = None
        if include_gradcam:
            probabilities, heatmap_base64 = self._predict_with_gradcam(
                image, input_tensor, allowed_indices=allowed_indices
            )
        else:
            with torch.no_grad():
                outputs = self.model(input_tensor)
                probabilities = torch.softmax(outputs, dim=1)[0]
                if allowed_indices is not None:
                    probabilities = self._renormalize_for_crop(probabilities, allowed_indices)

        if allowed_indices is not None:
            candidate_probs = probabilities[allowed_indices]
            k = min(3, len(allowed_indices))
            top_probs, rel_indices = torch.topk(candidate_probs, k=k)
            top_indices = [allowed_indices[int(r.item())] for r in rel_indices]
        else:
            k = min(3, len(self.class_names))
            top_probs, abs_indices = torch.topk(probabilities, k=k)
            top_indices = [int(i.item()) for i in abs_indices]

        top_predictions = []
        for prob, idx in zip(top_probs, top_indices):
            cls_name = self.class_names[idx]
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
            "crop_filter_applied": crop_filter_applied,
            "selected_crop": selected_crop,
        }

    @staticmethod
    def _renormalize_for_crop(
        probabilities: torch.Tensor, allowed_indices: List[int]
    ) -> torch.Tensor:
        masked = torch.zeros_like(probabilities)
        masked[allowed_indices] = probabilities[allowed_indices]
        total = float(masked.sum().item())
        if total > 0.0:
            return masked / masked.sum()
        uniform = torch.zeros_like(probabilities)
        uniform[allowed_indices] = 1.0 / len(allowed_indices)
        return uniform

    def _predict_with_gradcam(
        self,
        original_image: Image.Image,
        input_tensor: torch.Tensor,
        allowed_indices: Optional[List[int]] = None,
    ):
        """
        Compute Grad-CAM against features[-1] without retaining autograd graphs
        or parameter .grad buffers across the 19 backbone layers (keeps CPU RSS small).
        """
        with self._gradcam_lock:
            with torch.no_grad():
                features = self.model.features(input_tensor)
            feature_map = features.detach().requires_grad_(True)
            pooled = nn.functional.adaptive_avg_pool2d(feature_map, (1, 1))
            flattened = torch.flatten(pooled, 1)
            outputs = self.model.classifier(flattened)
            probabilities = torch.softmax(outputs, dim=1)[0].detach()
            if allowed_indices is not None:
                probabilities = self._renormalize_for_crop(probabilities, allowed_indices)
            predicted_index = int(probabilities.argmax().item())
            grads = torch.autograd.grad(outputs[0, predicted_index], feature_map)[0]

            activations_np = feature_map.detach()[0].cpu().numpy()
            gradients_np = grads.detach()[0].cpu().numpy()
            del features, feature_map, pooled, flattened, outputs, grads

        weights = gradients_np.mean(axis=(1, 2), keepdims=True)
        cam = np.maximum((weights * activations_np).sum(axis=0), 0.0)

        max_val = float(cam.max()) if cam.size > 0 else 0.0
        if max_val > 0.0:
            cam = cam / max_val
        else:
            cam = np.zeros_like(cam, dtype=np.float32)

        heatmap_base64 = self._render_gradcam_overlay(original_image, cam)
        gc.collect()
        return probabilities, heatmap_base64

    @staticmethod
    def _render_gradcam_overlay(original_image: Image.Image, cam: np.ndarray) -> str:
        overlay_size = (160, 160)
        base_rgb = original_image.resize(overlay_size, Image.BILINEAR)
        base_np = np.asarray(base_rgb, dtype=np.float32)

        cam_uint8 = np.clip(cam * 255.0, 0, 255).astype(np.uint8)
        cam_resized = np.asarray(
            Image.fromarray(cam_uint8, mode="L").resize(overlay_size, Image.BILINEAR),
            dtype=np.float32,
        ) / 255.0

        # Smooth thermal colormap (deep blue -> cyan -> yellow -> red)
        r = np.clip(1.5 - np.abs(4.0 * cam_resized - 3.0), 0.0, 1.0)
        g = np.clip(1.5 - np.abs(4.0 * cam_resized - 2.0), 0.0, 1.0)
        b = np.clip(1.5 - np.abs(4.0 * cam_resized - 1.0), 0.0, 1.0)
        heat_rgb = np.stack([r, g, b], axis=-1) * 255.0

        overlay = np.clip(0.55 * base_np + 0.45 * heat_rgb, 0, 255).astype(np.uint8)
        buffer = BytesIO()
        Image.fromarray(overlay, mode="RGB").save(buffer, format="PNG", optimize=True)
        return base64.b64encode(buffer.getvalue()).decode("ascii")
