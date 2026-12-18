package com.agrinexus;

import com.agrinexus.dto.CropImageAnalysisResponse;
import com.agrinexus.entity.CropImageAnalysis;
import com.agrinexus.entity.Role;
import com.agrinexus.entity.User;
import com.agrinexus.exception.AiServiceUnavailableException;
import com.agrinexus.repository.CropImageAnalysisRepository;
import com.agrinexus.service.CropImageAnalysisService;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.ObjectMapper;

import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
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

    @Test
    void non2xxAiResponseThrowsUnavailableWithoutLeakingUpstreamBody() throws Exception {
        String upstreamSecretMarker = "UPSTREAM_INTERNAL_STACKTRACE_DO_NOT_EXPOSE";
        HttpServer server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/predict", exchange -> {
            byte[] errBytes = upstreamSecretMarker.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(502, errBytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(errBytes);
            }
        });
        server.start();

        try {
            String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
            CropImageAnalysisRepository repo = mock(CropImageAnalysisRepository.class);
            CropImageAnalysisService service = new CropImageAnalysisService(
                    repo, RestClient.builder(), new ObjectMapper(), baseUrl, 2, 0L
            );

            Path imageFile = tempDir.resolve("bad-upstream.png");
            Files.write(imageFile, new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A});
            User farmer = new User("Farmer", "f@test.com", "pw", Role.FARMER);

            AiServiceUnavailableException ex = assertThrows(AiServiceUnavailableException.class,
                    () -> service.analyzeImage(farmer, "bad-upstream.png", imageFile, false));
            assertEquals(60, ex.getRetryAfterSeconds());
            assertFalse(ex.getMessage().contains(upstreamSecretMarker));
        } finally {
            server.stop(0);
        }
    }

    @Test
    void unreachableOrTimedOutAiServiceThrowsUnavailable() throws Exception {
        int unusedPort;
        try (ServerSocket socket = new ServerSocket(0)) {
            unusedPort = socket.getLocalPort();
        }
        CropImageAnalysisRepository repo = mock(CropImageAnalysisRepository.class);
        Path imageFile = tempDir.resolve("unreachable.png");
        Files.write(imageFile, new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A});
        User farmer = new User("Farmer", "f@test.com", "pw", Role.FARMER);

        CropImageAnalysisService unreachableService = new CropImageAnalysisService(
                repo, RestClient.builder(), new ObjectMapper(), "http://127.0.0.1:" + unusedPort, 2, 0L
        );
        AiServiceUnavailableException unreachableEx = assertThrows(AiServiceUnavailableException.class,
                () -> unreachableService.analyzeImage(farmer, "unreachable.png", imageFile, false));
        assertEquals(60, unreachableEx.getRetryAfterSeconds());

        HttpServer slowServer = HttpServer.create(new InetSocketAddress(0), 0);
        slowServer.createContext("/predict", exchange -> {
            try {
                Thread.sleep(600);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
            exchange.sendResponseHeaders(200, 0);
            exchange.close();
        });
        slowServer.start();

        try {
            String slowBaseUrl = "http://127.0.0.1:" + slowServer.getAddress().getPort();
            CropImageAnalysisService timeoutService = new CropImageAnalysisService(
                    repo, RestClient.builder(), new ObjectMapper(), slowBaseUrl, 1, 0L, 500, 150
            );
            AiServiceUnavailableException timeoutEx = assertThrows(AiServiceUnavailableException.class,
                    () -> timeoutService.analyzeImage(farmer, "unreachable.png", imageFile, false));
            assertEquals(60, timeoutEx.getRetryAfterSeconds());
        } finally {
            slowServer.stop(0);
        }
    }

    @Test
    void concurrentRequestsPastBulkheadFailFastWith503WithoutExhaustingThreads() throws Exception {
        CountDownLatch requestEntered = new CountDownLatch(1);
        CountDownLatch releaseServer = new CountDownLatch(1);

        HttpServer blockingServer = HttpServer.create(new InetSocketAddress(0), 0);
        blockingServer.createContext("/predict", exchange -> {
            requestEntered.countDown();
            try {
                releaseServer.await(3, TimeUnit.SECONDS);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
            byte[] respBytes = "{\"disease\":\"Tomato___healthy\",\"confidence\":90.0}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, respBytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(respBytes);
            }
        });
        blockingServer.start();

        ExecutorService pool = Executors.newSingleThreadExecutor();
        try {
            CropImageAnalysisRepository repo = mock(CropImageAnalysisRepository.class);
            when(repo.save(any(CropImageAnalysis.class))).thenAnswer(inv -> inv.getArgument(0));
            String baseUrl = "http://127.0.0.1:" + blockingServer.getAddress().getPort();

            CropImageAnalysisService bulkheadService = new CropImageAnalysisService(
                    repo, RestClient.builder(), new ObjectMapper(), baseUrl, 1, 0L, 2000, 4000, 4000L, 1
            );

            Path imageFile = tempDir.resolve("bulkhead.png");
            Files.write(imageFile, new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A});
            User farmer = new User("Farmer", "f@test.com", "pw", Role.FARMER);

            Future<CropImageAnalysis> inFlight = pool.submit(
                    () -> bulkheadService.analyzeImage(farmer, "bulkhead.png", imageFile, false)
            );
            assertTrue(requestEntered.await(2, TimeUnit.SECONDS));

            AiServiceUnavailableException saturatedEx = assertThrows(AiServiceUnavailableException.class,
                    () -> bulkheadService.analyzeImage(farmer, "bulkhead.png", imageFile, false));
            assertEquals(60, saturatedEx.getRetryAfterSeconds());

            releaseServer.countDown();
            assertEquals("Tomato___healthy", inFlight.get(3, TimeUnit.SECONDS).getDisease());
        } finally {
            releaseServer.countDown();
            pool.shutdownNow();
            blockingServer.stop(0);
        }
    }

    @Test
    void oldStyleAiResponseLeavesCropFilterAppliedUnsetEvenWhenCropRequested() throws Exception {
        HttpServer legacyServer = HttpServer.create(new InetSocketAddress(0), 0);
        legacyServer.createContext("/predict", exchange -> {
            byte[] respBytes = """
                    {
                      "disease": "Tomato___healthy",
                      "confidence": 73.36,
                      "recommendation": "Tomato plant is healthy."
                    }
                    """.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, respBytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(respBytes);
            }
        });
        legacyServer.start();

        try {
            CropImageAnalysisRepository repo = mock(CropImageAnalysisRepository.class);
            when(repo.save(any(CropImageAnalysis.class))).thenAnswer(inv -> {
                CropImageAnalysis entity = inv.getArgument(0);
                entity.setId(55L);
                return entity;
            });

            String baseUrl = "http://127.0.0.1:" + legacyServer.getAddress().getPort();
            CropImageAnalysisService service = new CropImageAnalysisService(
                    repo, RestClient.builder(), new ObjectMapper(), baseUrl, 1, 0L
            );

            Path imageFile = tempDir.resolve("legacy-apple.png");
            Files.write(imageFile, new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A});
            User farmer = new User("Farmer", "legacy@test.com", "pw", Role.FARMER);

            CropImageAnalysis saved = service.analyzeImage(farmer, "legacy-apple.png", imageFile, true, "Apple");
            CropImageAnalysisResponse response = service.toResponse(saved);

            assertEquals("Apple", response.getSelectedCrop());
            assertFalse(Boolean.TRUE.equals(response.getCropFilterApplied()),
                    "cropFilterApplied must NOT be true when AI service omitted crop_filter_applied");
            assertNull(response.getHeatmapBase64());
            assertTrue(response.getTopPredictions().isEmpty());
        } finally {
            legacyServer.stop(0);
        }
    }

    @Test
    void newStyleAiResponsePropagatesCropFilterAppliedTop3AndHeatmap() throws Exception {
        HttpServer modernServer = HttpServer.create(new InetSocketAddress(0), 0);
        modernServer.createContext("/predict", exchange -> {
            byte[] respBytes = """
                    {
                      "disease": "Apple___Apple_scab",
                      "confidence": 51.46,
                      "recommendation": "Prune affected leaves.",
                      "low_confidence": true,
                      "crop_filter_applied": true,
                      "selected_crop": "Apple",
                      "heatmap_base64": "iVBORw0KGgoAAAANSUhEUg==",
                      "top_predictions": [
                        {"disease": "Apple___Apple_scab", "confidence": 51.46, "recommendation": "Prune affected leaves."},
                        {"disease": "Apple___healthy", "confidence": 48.40, "recommendation": "Monitor orchard."},
                        {"disease": "Apple___Black_rot", "confidence": 0.14, "recommendation": "Clean mummified fruit."}
                      ]
                    }
                    """.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, respBytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(respBytes);
            }
        });
        modernServer.start();

        try {
            CropImageAnalysisRepository repo = mock(CropImageAnalysisRepository.class);
            when(repo.save(any(CropImageAnalysis.class))).thenAnswer(inv -> {
                CropImageAnalysis entity = inv.getArgument(0);
                entity.setId(56L);
                return entity;
            });

            String baseUrl = "http://127.0.0.1:" + modernServer.getAddress().getPort();
            CropImageAnalysisService service = new CropImageAnalysisService(
                    repo, RestClient.builder(), new ObjectMapper(), baseUrl, 1, 0L
            );

            Path imageFile = tempDir.resolve("modern-apple.png");
            Files.write(imageFile, new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A});
            User farmer = new User("Farmer", "modern@test.com", "pw", Role.FARMER);

            CropImageAnalysis saved = service.analyzeImage(farmer, "modern-apple.png", imageFile, true, "Apple");
            CropImageAnalysisResponse response = service.toResponse(saved);

            assertEquals("Apple", response.getSelectedCrop());
            assertEquals(Boolean.TRUE, response.getCropFilterApplied());
            assertEquals(Boolean.TRUE, response.getLowConfidence());
            assertEquals("iVBORw0KGgoAAAANSUhEUg==", response.getHeatmapBase64());
            assertEquals(3, response.getTopPredictions().size());
        } finally {
            modernServer.stop(0);
        }
    }
}
