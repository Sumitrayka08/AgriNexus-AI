import base64
import json
import os
from io import BytesIO

from fastapi.testclient import TestClient
from PIL import Image

from app import app, classifier_service
from evaluate import evaluate_directory


def _make_sample_png_bytes() -> bytes:
    image = Image.new("RGB", (64, 64), color=(34, 139, 34))
    buffer = BytesIO()
    image.save(buffer, format="PNG")
    return buffer.getvalue()


def test_health_and_model_info():
    with TestClient(app) as client:
        health_resp = client.get("/health")
        assert health_resp.status_code == 200
        health_data = health_resp.json()
        assert health_data["status"] == "healthy"
        assert health_data["model"] == "MobileNetV2"
        assert health_data["supported_classes"] == 38
        assert health_data["supported_crops_count"] == 14

        crops_resp = client.get("/crops")
        assert crops_resp.status_code == 200
        crops_data = crops_resp.json()
        assert crops_data["count"] == 14
        assert "Tomato" in crops_data["crops"]
        assert "Potato" in crops_data["crops"]

        info_resp = client.get("/model-info")
        assert info_resp.status_code == 200
        info_data = info_resp.json()
        assert info_data["num_classes"] == 38
        assert len(info_data["class_names"]) == 38
        assert len(info_data["supported_crops"]) == 14
        assert info_data["gradcam_supported"] is True
        assert info_data["model_loaded"] is True


def test_predict_returns_top3_and_optional_gradcam():
    png_bytes = _make_sample_png_bytes()
    with TestClient(app) as client:
        resp_basic = client.post(
            "/predict",
            files={"file": ("leaf.png", png_bytes, "image/png")},
        )
        assert resp_basic.status_code == 200
        basic_data = resp_basic.json()
        assert "disease" in basic_data
        assert "confidence" in basic_data
        assert "recommendation" in basic_data
        assert basic_data["crop_filter_applied"] is False
        assert basic_data["selected_crop"] is None
        assert len(basic_data["top_predictions"]) == 3
        assert isinstance(basic_data["low_confidence"], bool)
        assert basic_data["heatmap_base64"] is None

        resp_cam = client.post(
            "/predict?gradcam=true",
            files={"file": ("leaf.png", png_bytes, "image/png")},
        )
        assert resp_cam.status_code == 200
        cam_data = resp_cam.json()
        assert len(cam_data["top_predictions"]) == 3
        assert cam_data["heatmap_base64"]
        decoded_png = base64.b64decode(cam_data["heatmap_base64"])
        assert decoded_png.startswith(b"\x89PNG\r\n\x1a\n")


def test_predict_with_crop_filter_and_unknown_crop_400():
    png_bytes = _make_sample_png_bytes()
    with TestClient(app) as client:
        resp_tomato = client.post(
            "/predict?crop=Tomato",
            files={"file": ("leaf.png", png_bytes, "image/png")},
        )
        assert resp_tomato.status_code == 200
        tomato_data = resp_tomato.json()
        assert tomato_data["crop_filter_applied"] is True
        assert tomato_data["selected_crop"] == "Tomato"
        assert tomato_data["disease"].startswith("Tomato___")
        assert len(tomato_data["top_predictions"]) == 3
        for item in tomato_data["top_predictions"]:
            assert item["disease"].startswith("Tomato___")

        resp_bad_crop = client.post(
            "/predict?crop=MangoUnknownXYZ",
            files={"file": ("leaf.png", png_bytes, "image/png")},
        )
        assert resp_bad_crop.status_code == 400
        assert "Unsupported crop" in resp_bad_crop.json()["detail"]


def test_evaluate_missing_dir_exits_cleanly_and_valid_dir_writes_report(tmp_path):
    missing_dir = tmp_path / "does_not_exist"
    missing_out = tmp_path / "missing_report.json"
    assert evaluate_directory(str(missing_dir), str(missing_out), classifier=classifier_service) is None
    assert not missing_out.exists()

    eval_dir = tmp_path / "eval_data"
    tomato_dir = eval_dir / "Tomato___healthy"
    tomato_dir.mkdir(parents=True)
    img_path = tomato_dir / "sample.jpg"
    Image.new("RGB", (64, 64), color=(34, 139, 34)).save(img_path, format="JPEG")

    out_path = tmp_path / "eval_report.json"
    with TestClient(app):
        report = evaluate_directory(str(eval_dir), str(out_path), classifier=classifier_service)

    assert report is not None
    assert os.path.isfile(out_path)
    loaded = json.loads(out_path.read_text(encoding="utf-8"))
    assert loaded["image_count"] == 1
    assert "without_crop_filter" in loaded
    assert "with_crop_filter" in loaded
    assert "confusion_matrix" in loaded["with_crop_filter"]
    assert "Tomato___healthy" in loaded["with_crop_filter"]["per_class"]


def test_predict_rejects_non_image():
    with TestClient(app) as client:
        resp = client.post(
            "/predict",
            files={"file": ("notes.txt", b"not-an-image", "text/plain")},
        )
        assert resp.status_code == 400


def test_consecutive_gradcam_predictions_do_not_allocate_parameter_grads():
    png_bytes = _make_sample_png_bytes()
    with TestClient(app) as client:
        queries = ["?gradcam=true&crop=Apple", "?gradcam=true", "?gradcam=true&crop=Tomato"] * 2
        for q in queries:
            resp = client.post(
                f"/predict{q}",
                files={"file": ("leaf.png", png_bytes, "image/png")},
            )
            assert resp.status_code == 200
            payload = resp.json()
            assert payload["heatmap_base64"]
            assert base64.b64decode(payload["heatmap_base64"]).startswith(b"\x89PNG\r\n\x1a\n")

        for param in classifier_service.model.parameters():
            assert param.requires_grad is False
            assert param.grad is None
