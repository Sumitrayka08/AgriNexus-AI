package com.agrinexus.service;

import com.agrinexus.config.CacheConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class CropCatalogService {

    private static final Logger log = LoggerFactory.getLogger(CropCatalogService.class);

    // Derived directly from ai-services/model/class_names.json when AI service is temporarily unreachable
    private static final List<String> FALLBACK_CROPS = List.of(
            "Apple",
            "Blueberry",
            "Cherry (including sour)",
            "Corn (maize)",
            "Grape",
            "Orange",
            "Peach",
            "Pepper, bell",
            "Potato",
            "Raspberry",
            "Soybean",
            "Squash",
            "Strawberry",
            "Tomato"
    );

    private final RestClient restClient;

    public CropCatalogService(
            RestClient.Builder restClientBuilder,
            @Value("${ai.service.url:https://agrinexus-ai-service-rf6v.onrender.com}") String aiServiceUrl) {
        this(restClientBuilder, aiServiceUrl, 2500);
    }

    @Autowired
    public CropCatalogService(
            RestClient.Builder restClientBuilder,
            @Value("${ai.service.url:https://agrinexus-ai-service-rf6v.onrender.com}") String aiServiceUrl,
            @Value("${ai.crops.timeout-ms:2500}") int timeoutMs) {
        int clampedTimeout = Math.max(200, timeoutMs);
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(clampedTimeout);
        requestFactory.setReadTimeout(clampedTimeout);

        this.restClient = restClientBuilder
                .baseUrl(aiServiceUrl)
                .requestFactory(requestFactory)
                .build();
    }

    @SuppressWarnings("unchecked")
    @Cacheable(CacheConfig.SUPPORTED_CROPS_CACHE)
    public List<String> getSupportedCrops() {
        try {
            Map<String, Object> body = restClient.get()
                    .uri("/crops")
                    .retrieve()
                    .body(Map.class);
            if (body != null && body.get("crops") instanceof List<?> rawList && !rawList.isEmpty()) {
                List<String> crops = new ArrayList<>();
                for (Object item : rawList) {
                    if (item != null && !item.toString().isBlank()) {
                        crops.add(item.toString().trim());
                    }
                }
                if (!crops.isEmpty()) {
                    return List.copyOf(crops);
                }
            }
        } catch (Exception ex) {
            log.warn("Unable to fetch /crops from AI service; using cached fallback crop catalog: {}", ex.getMessage());
        }
        return FALLBACK_CROPS;
    }

    public String validateAndNormalizeCrop(String rawCrop) {
        if (rawCrop == null || rawCrop.isBlank()) {
            return null;
        }
        List<String> supported = getSupportedCrops();
        Map<String, String> aliasMap = new LinkedHashMap<>();
        for (String crop : supported) {
            aliasMap.put(normalizeKey(crop), crop);
            String shortHead = crop.split("\\(", 2)[0].split(",", 2)[0].trim();
            if (!shortHead.isEmpty()) {
                aliasMap.putIfAbsent(normalizeKey(shortHead), crop);
            }
        }
        aliasMap.putIfAbsent("maize", findMatch(supported, "Corn (maize)"));
        aliasMap.putIfAbsent("bell pepper", findMatch(supported, "Pepper, bell"));

        String resolved = aliasMap.get(normalizeKey(rawCrop));
        if (resolved == null) {
            throw new IllegalArgumentException("Unsupported crop '" + rawCrop.trim() + "'. Choose from the supported crop list or 'Not sure'.");
        }
        return resolved;
    }

    private String findMatch(List<String> list, String target) {
        for (String item : list) {
            if (item.equalsIgnoreCase(target)) {
                return item;
            }
        }
        return null;
    }

    private String normalizeKey(String value) {
        return value.replace("_", " ").trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }
}
