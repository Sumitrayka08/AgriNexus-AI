package com.agrinexus;

import com.agrinexus.dto.CropImageAnalysisResponse;
import com.agrinexus.entity.CropImageAnalysis;
import com.agrinexus.entity.Role;
import com.agrinexus.entity.User;
import com.agrinexus.repository.CropImageAnalysisRepository;
import com.agrinexus.service.CropImageAnalysisService;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.web.client.RestClient;

import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CropImageAnalysisServiceTests {

    @TempDir
    Path tempDir;

    @Test
    void analyzeImageParsesTop3LowConfidenceAndGradCamFromAiService() throws Exception {
        AtomicReference<String> capturedQuery = new AtomicReference<>();

        HttpServer server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/predict", exchange -> {
            capturedQuery.set(exchange.getRequestURI().getQuery());
            byte[] respBytes = """
                    {
                      "disease": "Tomato___Early_blight",
                      "confidence": 52.4,
                      "recommendation": "Remove infected lower leaves.",
                      "low_confidence": true,
                      "heatmap_base64": "iVBORw0KGgoAAAANSUhEUg==",
                      "top_predictions": [
                        {"disease": "Tomato___Early_blight", "confidence": 52.4, "recommendation": "Remove infected lower leaves."},
                        {"disease": "Tomato___Late_blight", "confidence": 28.1, "recommendation": "Avoid overhead watering."},
                        {"disease": "Tomato___healthy", "confidence": 10.2, "recommendation": "Continue monitoring."}
                      ]
                    }
                    """.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, respBytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(respBytes);
            }
        });
        server.start();

        try {
            String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
            CropImageAnalysisRepository repo = mock(CropImageAnalysisRepository.class);
            when(repo.save(any(CropImageAnalysis.class))).thenAnswer(inv -> {
                CropImageAnalysis entity = inv.getArgument(0);
                entity.setId(42L);
                return entity;
            });

            CropImageAnalysisService service = new CropImageAnalysisService(
                    repo, RestClient.builder(), baseUrl
            );

            Path imageFile = tempDir.resolve("sample.png");
            Files.write(imageFile, new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A});
            User farmer = new User("Farmer", "f@test.com", "pw", Role.FARMER);

            CropImageAnalysis saved = service.analyzeImage(farmer, "sample.png", imageFile, true);
            assertEquals("gradcam=true", capturedQuery.get());
            assertTrue(Boolean.TRUE.equals(saved.getLowConfidence()));
            assertEquals("iVBORw0KGgoAAAANSUhEUg==", saved.getHeatmapBase64());
            assertNotNull(saved.getTopPredictionsJson());

            CropImageAnalysisResponse dto = service.toResponse(saved);
            assertEquals("Tomato___Early_blight", dto.getDisease());
            assertEquals(52.4, dto.getConfidence());
            assertTrue(Boolean.TRUE.equals(dto.getLowConfidence()));
            assertEquals("iVBORw0KGgoAAAANSUhEUg==", dto.getHeatmapBase64());
            assertEquals(3, dto.getTopPredictions().size());
            assertEquals("Tomato___Late_blight", dto.getTopPredictions().get(1).getDisease());
        } finally {
            server.stop(0);
        }
    }
}
