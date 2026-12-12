import base64
from io import BytesIO

from fastapi.testclient import TestClient
from PIL import Image

from app import app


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

        info_resp = client.get("/model-info")
        assert info_resp.status_code == 200
        info_data = info_resp.json()
        assert info_data["num_classes"] == 38
        assert len(info_data["class_names"]) == 38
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


def test_predict_rejects_non_image():
    with TestClient(app) as client:
        resp = client.post(
            "/predict",
            files={"file": ("notes.txt", b"not-an-image", "text/plain")},
        )
        assert resp.status_code == 400
