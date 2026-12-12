package com.agrinexus.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import com.agrinexus.dto.AiPredictionResponse;
import com.agrinexus.entity.CropImageAnalysis;
import com.agrinexus.entity.User;
import com.agrinexus.repository.CropImageAnalysisRepository;

@Service
public class CropImageAnalysisService {

    private static final Logger log = LoggerFactory.getLogger(CropImageAnalysisService.class);

    private final CropImageAnalysisRepository cropImageAnalysisRepository;

    private final RestClient restClient;

    private final String aiServiceUrl;

    public CropImageAnalysisService(
            CropImageAnalysisRepository cropImageAnalysisRepository,
            RestClient.Builder restClientBuilder,
            @Value("${ai.service.url:https://agrinexus-ai-service.onrender.com}") String aiServiceUrl) {

        this.cropImageAnalysisRepository =
                cropImageAnalysisRepository;
        this.aiServiceUrl = aiServiceUrl;

        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(45000);
        requestFactory.setReadTimeout(90000);

        this.restClient = restClientBuilder
                .baseUrl(aiServiceUrl)
                .requestFactory(requestFactory)
                .build();
    }

    public CropImageAnalysis analyzeImage(
            User user,
            String imageName,
            Path imagePath) {

        try {

            byte[] imageBytes =
                    Files.readAllBytes(imagePath);

            final String safeFileName = (imageName != null && !imageName.trim().isEmpty())
                    ? imageName
                    : "crop_leaf.jpg";

            ByteArrayResource imageResource =
                    new ByteArrayResource(imageBytes) {

                        @Override
                        public String getFilename() {
                            return safeFileName.contains(".") ? safeFileName : safeFileName + ".jpg";
                        }
                    };

            HttpHeaders fileHeaders = new HttpHeaders();
            String detectedContentType = Files.probeContentType(imagePath);
            if (detectedContentType == null || !detectedContentType.startsWith("image/")) {
                fileHeaders.setContentType(MediaType.IMAGE_JPEG);
            } else {
                fileHeaders.setContentType(MediaType.parseMediaType(detectedContentType));
            }

            HttpEntity<ByteArrayResource> fileEntity =
                    new HttpEntity<>(imageResource, fileHeaders);

            MultiValueMap<String, Object> body =
                    new LinkedMultiValueMap<>();

            body.add("file", fileEntity);

            AiPredictionResponse prediction = null;
            Exception lastException = null;
            int maxAttempts = 3;

            for (int attempt = 1; attempt <= maxAttempts; attempt++) {
                try {
                    log.info("Sending prediction request to AI microservice (attempt {}/{}): {}", attempt, maxAttempts, aiServiceUrl);
                    prediction = restClient
                            .post()
                            .uri("/predict")
                            .contentType(
                                    MediaType.MULTIPART_FORM_DATA)
                            .body(body)
                            .retrieve()
                            .body(AiPredictionResponse.class);

                    if (prediction != null) {
                        log.info("AI microservice prediction succeeded on attempt {}: disease={}, confidence={}",
                                attempt, prediction.getDisease(), prediction.getConfidence());
                        break;
                    }
                } catch (Exception e) {
                    lastException = e;
                    log.warn("AI microservice attempt {}/{} failed: {}", attempt, maxAttempts, e.getMessage());
                    if (attempt < maxAttempts) {
                        try {
                            Thread.sleep(3000);
                        } catch (InterruptedException ie) {
                            Thread.currentThread().interrupt();
                            break;
                        }
                    }
                }
            }

            if (prediction == null) {
                String errorMsg = lastException != null ? lastException.getMessage() : "empty response from AI microservice";
                log.error("Failed to get prediction from AI service after {} attempts: {}", maxAttempts, errorMsg);
                throw new RuntimeException(
                        "Failed to get prediction from AI service: " + errorMsg,
                        lastException);
            }

            String disease =
                    prediction.getDisease();

            Double confidence =
                    prediction.getConfidence();

            String recommendation = prediction.getRecommendation();
            if (recommendation == null || recommendation.trim().isEmpty()) {
                recommendation = generateRecommendation(disease);
            }

            CropImageAnalysis analysis =
                    new CropImageAnalysis();

            analysis.setUser(user);
            analysis.setImageName(safeFileName);
            analysis.setDisease(disease);
            analysis.setConfidence(confidence);
            analysis.setRecommendation(recommendation);
            analysis.setCreatedAt(LocalDateTime.now());

            return cropImageAnalysisRepository.save(analysis);

        } catch (IOException e) {

            throw new RuntimeException(
                    "Failed to read uploaded image",
                    e);

        } catch (RuntimeException e) {

            throw e;

        } catch (Exception e) {

            throw new RuntimeException(
                    "Failed to get prediction from AI service: " + e.getMessage(),
                    e);
        }
    }

    private String generateRecommendation(
            String disease) {

        if (disease == null) {

            return "Unable to determine crop disease.";
        }

        if (disease.contains("healthy")) {

            return "Crop appears healthy. Continue regular irrigation, "
                    + "fertilization and pest monitoring.";
        }

        if (disease.contains("Apple_scab")) {

            return "Apple scab detected. Remove infected leaves and fruit, "
                    + "improve air circulation and consider appropriate "
                    + "fungicide treatment according to agricultural guidance.";
        }

        if (disease.contains("Black_rot")) {

            return "Black rot detected. Remove infected plant material, "
                    + "maintain field sanitation and consider appropriate "
                    + "fungicide treatment.";
        }

        if (disease.contains("Early_blight")) {

            return "Early blight detected. Remove affected leaves, "
                    + "avoid overhead irrigation and maintain proper "
                    + "plant spacing.";
        }

        if (disease.contains("Late_blight")) {

            return "Late blight detected. Remove affected plant material, "
                    + "avoid prolonged leaf wetness and seek appropriate "
                    + "disease-management treatment.";
        }

        if (disease.contains("Bacterial_spot")) {

            return "Bacterial spot detected. Remove severely affected "
                    + "plant material, avoid overhead irrigation and "
                    + "maintain good field sanitation.";
        }

        if (disease.contains("Powdery_mildew")) {

            return "Powdery mildew detected. Improve air circulation, "
                    + "avoid excessive humidity and consider an appropriate "
                    + "fungicide treatment.";
        }

        return "Disease detected. Inspect the affected crop carefully "
                + "and consult an agricultural expert for appropriate "
                + "treatment.";
    }

    public List<CropImageAnalysis> getHistory(
            User user) {

        return cropImageAnalysisRepository
                .findByUser(user);
    }

    public Page<CropImageAnalysis> getHistory(
            User user,
            Pageable pageable) {

        return cropImageAnalysisRepository
                .findByUser(user, pageable);
    }
}