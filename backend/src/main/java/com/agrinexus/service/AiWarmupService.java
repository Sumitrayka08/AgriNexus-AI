package com.agrinexus.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

@Service
public class AiWarmupService {

    private static final Logger log = LoggerFactory.getLogger(AiWarmupService.class);
    private static final Duration READY_CACHE_TTL = Duration.ofSeconds(15);

    private final RestClient restClient;
    private final int probeWaitMs;
    private final AtomicBoolean warmingInFlight = new AtomicBoolean(false);
    private volatile Instant lastReadyAt;

    private final ExecutorService warmupExecutor = Executors.newFixedThreadPool(2, runnable -> {
        Thread thread = new Thread(runnable, "ai-warmup-worker");
        thread.setDaemon(true);
        return thread;
    });

    public AiWarmupService(
            RestClient.Builder restClientBuilder,
            @Value("${ai.service.url:https://agrinexus-ai-service-rf6v.onrender.com}") String aiServiceUrl) {
        this(restClientBuilder, aiServiceUrl, 2500, 1500);
    }

    @Autowired
    public AiWarmupService(
            RestClient.Builder restClientBuilder,
            @Value("${ai.service.url:https://agrinexus-ai-service-rf6v.onrender.com}") String aiServiceUrl,
            @Value("${ai.warmup.timeout-ms:2500}") int timeoutMs,
            @Value("${ai.warmup.wait-ms:1500}") int probeWaitMs) {
        int clampedTimeout = Math.max(200, timeoutMs);
        this.probeWaitMs = Math.max(100, probeWaitMs);

        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(clampedTimeout);
        requestFactory.setReadTimeout(clampedTimeout);

        this.restClient = restClientBuilder
                .baseUrl(aiServiceUrl)
                .requestFactory(requestFactory)
                .build();
    }

    public String triggerWarmup() {
        Instant cachedReady = this.lastReadyAt;
        if (cachedReady != null && Duration.between(cachedReady, Instant.now()).compareTo(READY_CACHE_TTL) < 0) {
            return "ready";
        }

        CompletableFuture<Boolean> probe = CompletableFuture.supplyAsync(this::pingHealth, warmupExecutor);
        try {
            Boolean healthy = probe.get(probeWaitMs, TimeUnit.MILLISECONDS);
            if (Boolean.TRUE.equals(healthy)) {
                return "ready";
            }
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        } catch (Exception ignored) {
            // Probe timed out or failed; fall through to async background warmup ping
        }

        scheduleBackgroundWakeup();
        return "warming";
    }

    private void scheduleBackgroundWakeup() {
        if (warmingInFlight.compareAndSet(false, true)) {
            CompletableFuture.runAsync(() -> {
                try {
                    pingHealth();
                } finally {
                    warmingInFlight.set(false);
                }
            }, warmupExecutor);
        }
    }

    @SuppressWarnings("unchecked")
    private boolean pingHealth() {
        try {
            Map<String, Object> body = restClient.get()
                    .uri("/health")
                    .retrieve()
                    .body(Map.class);
            boolean healthy = body != null && "healthy".equalsIgnoreCase(String.valueOf(body.get("status")));
            if (healthy) {
                lastReadyAt = Instant.now();
            }
            return healthy;
        } catch (Exception ex) {
            log.debug("AI warmup /health probe did not report ready yet: {}", ex.getMessage());
            return false;
        }
    }
}
