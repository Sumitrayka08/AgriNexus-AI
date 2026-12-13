"""
Offline evaluation script for AgriNexus AI MobileNetV2 plant disease classifier.

Expected directory layout (git-ignored):
    ai-services/eval_data/<ClassName>/*.jpg  (also supports .jpeg and .png)

Where <ClassName> matches an exact class entry in model/class_names.json.
Uses numpy, torch, torchvision, and Pillow only (no scikit-learn dependency).
"""

import argparse
import json
import os
from datetime import datetime, timezone
from typing import Dict, List, Optional, Tuple

import numpy as np

from services.inference_service import DiseaseClassifierService

IMAGE_EXTENSIONS = (".jpg", ".jpeg", ".png")
BASE_DIR = os.path.dirname(os.path.abspath(__file__))
DEFAULT_DATA_DIR = os.path.join(BASE_DIR, "eval_data")
DEFAULT_OUTPUT_PATH = os.path.join(BASE_DIR, "eval_report.json")
MODEL_PATH = os.path.join(BASE_DIR, "model", "mobilenetv2_plant.pth")
CLASS_NAMES_PATH = os.path.join(BASE_DIR, "model", "class_names.json")


def compute_metrics(
    labels: List[str],
    y_true_indices: np.ndarray,
    y_pred_indices: np.ndarray,
) -> dict:
    num_labels = len(labels)
    confusion = np.zeros((num_labels, num_labels), dtype=np.int64)
    for t_idx, p_idx in zip(y_true_indices, y_pred_indices):
        confusion[int(t_idx), int(p_idx)] += 1

    total = int(len(y_true_indices))
    correct = int(np.sum(y_true_indices == y_pred_indices))
    overall_accuracy = round((correct / total) * 100.0, 2) if total > 0 else 0.0

    per_class: Dict[str, dict] = {}
    for i, label in enumerate(labels):
        tp = int(confusion[i, i])
        fp = int(np.sum(confusion[:, i]) - tp)
        fn = int(np.sum(confusion[i, :]) - tp)
        support = int(np.sum(confusion[i, :]))
        precision = round((tp / (tp + fp)) * 100.0, 2) if (tp + fp) > 0 else 0.0
        recall = round((tp / (tp + fn)) * 100.0, 2) if (tp + fn) > 0 else 0.0
        per_class[label] = {
            "precision": precision,
            "recall": recall,
            "support": support,
        }

    return {
        "image_count": total,
        "correct_count": correct,
        "overall_accuracy": overall_accuracy,
        "per_class": per_class,
        "confusion_matrix": {
            "labels": labels,
            "matrix": confusion.tolist(),
        },
    }


def _collect_labeled_samples(
    data_dir: str, valid_classes: set
) -> List[Tuple[str, str]]:
    samples: List[Tuple[str, str]] = []
    for entry in sorted(os.listdir(data_dir)):
        class_dir = os.path.join(data_dir, entry)
        if not os.path.isdir(class_dir) or entry not in valid_classes:
            continue
        for file_name in sorted(os.listdir(class_dir)):
            if file_name.lower().endswith(IMAGE_EXTENSIONS):
                samples.append((entry, os.path.join(class_dir, file_name)))
    return samples


def evaluate_directory(
    data_dir: str = DEFAULT_DATA_DIR,
    output_path: str = DEFAULT_OUTPUT_PATH,
    classifier: Optional[DiseaseClassifierService] = None,
) -> Optional[dict]:
    if not os.path.isdir(data_dir):
        print(
            f"Evaluation folder not found at: {data_dir}\n"
            "To generate an honest evaluation report, create labeled subfolders laid out as:\n"
            "  eval_data/<ClassName>/*.jpg\n"
            "where <ClassName> matches entries in ai-services/model/class_names.json, then re-run evaluate.py."
        )
        return None

    if classifier is None:
        classifier = DiseaseClassifierService(MODEL_PATH, CLASS_NAMES_PATH)
        classifier.load_model()

    valid_classes = set(classifier.class_names)
    samples = _collect_labeled_samples(data_dir, valid_classes)
    if not samples:
        print(
            f"No labeled images found under: {data_dir}\n"
            "Place .jpg/.jpeg/.png files inside eval_data/<ClassName>/ subfolders matching model/class_names.json."
        )
        return None

    present_classes = sorted({cls_name for cls_name, _ in samples})
    label_to_idx = {label: idx for idx, label in enumerate(present_classes)}

    y_true: List[int] = []
    preds_unfiltered: List[int] = []
    preds_filtered: List[int] = []

    for true_class, image_path in samples:
        with open(image_path, "rb") as img_file:
            image_bytes = img_file.read()

        true_idx = label_to_idx[true_class]
        y_true.append(true_idx)

        res_unfiltered = classifier.predict(image_bytes, include_gradcam=False, crop=None)
        pred_u = res_unfiltered["disease"]
        if pred_u not in label_to_idx:
            # Extend label set dynamically only if model predicted a class absent from samples
            present_classes.append(pred_u)
            label_to_idx[pred_u] = len(present_classes) - 1
        preds_unfiltered.append(label_to_idx[pred_u])

        true_crop = DiseaseClassifierService.parse_crop_from_class_name(true_class)
        res_filtered = classifier.predict(image_bytes, include_gradcam=False, crop=true_crop)
        pred_f = res_filtered["disease"]
        if pred_f not in label_to_idx:
            present_classes.append(pred_f)
            label_to_idx[pred_f] = len(present_classes) - 1
        preds_filtered.append(label_to_idx[pred_f])

    y_true_arr = np.asarray(y_true, dtype=np.int64)
    report = {
        "generated_at": datetime.now(timezone.utc).isoformat(),
        "dataset_path": os.path.relpath(data_dir, BASE_DIR),
        "image_count": len(samples),
        "evaluated_classes": present_classes,
        "without_crop_filter": compute_metrics(
            present_classes, y_true_arr, np.asarray(preds_unfiltered, dtype=np.int64)
        ),
        "with_crop_filter": compute_metrics(
            present_classes, y_true_arr, np.asarray(preds_filtered, dtype=np.int64)
        ),
    }

    output_dir = os.path.dirname(os.path.abspath(output_path))
    if output_dir:
        os.makedirs(output_dir, exist_ok=True)
    with open(output_path, "w", encoding="utf-8") as f:
        json.dump(report, f, indent=2)

    print(
        f"Evaluation complete on {len(samples)} images -> {output_path}\n"
        f"  Without crop filter accuracy: {report['without_crop_filter']['overall_accuracy']}%\n"
        f"  With crop filter accuracy   : {report['with_crop_filter']['overall_accuracy']}%"
    )
    return report


def main():
    parser = argparse.ArgumentParser(description="Evaluate MobileNetV2 on eval_data/<ClassName>/*.jpg")
    parser.add_argument("--data-dir", default=DEFAULT_DATA_DIR, help="Path to eval_data directory")
    parser.add_argument("--output", default=DEFAULT_OUTPUT_PATH, help="Output JSON report path")
    args = parser.parse_args()
    evaluate_directory(data_dir=args.data_dir, output_path=args.output)


if __name__ == "__main__":
    main()
