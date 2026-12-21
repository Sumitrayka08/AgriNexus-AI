package com.agrinexus.config;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.ConsumptionProbe;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@Component
public class RateLimitingFilter extends OncePerRequestFilter {

    private final Map<String, Bucket> buckets = new ConcurrentHashMap<>();

    @Value("${rate-limit.enabled:true}")
    private boolean enabled;

    @Value("${rate-limit.auth.capacity:5}")
    private int authCapacity;

    @Value("${rate-limit.auth.refill-minutes:1}")
    private long authRefillMinutes;

    @Value("${rate-limit.ai.capacity:20}")
    private int aiCapacity;

    @Value("${rate-limit.ai.refill-minutes:1}")
    private long aiRefillMinutes;

    @Value("${rate-limit.warmup.capacity:12}")
    private int warmupCapacity;

    @Value("${rate-limit.warmup.refill-minutes:1}")
    private long warmupRefillMinutes;

    @Value("${rate-limit.voice.capacity:25}")
    private int voiceCapacity;

    @Value("${rate-limit.voice.refill-minutes:1}")
    private long voiceRefillMinutes;

    @Value("${rate-limit.public-verify.capacity:30}")
    private int publicVerifyCapacity;

    @Value("${rate-limit.public-verify.refill-minutes:1}")
    private long publicVerifyRefillMinutes;

    @Value("${rate-limit.loss.capacity:30}")
    private int lossCapacity;

    @Value("${rate-limit.loss.refill-minutes:1}")
    private long lossRefillMinutes;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {
        if (!enabled || HttpMethod.OPTIONS.matches(request.getMethod())) {
            filterChain.doFilter(request, response);
            return;
        }

        String uri = request.getRequestURI();
        String method = request.getMethod();

        RateRule rule = resolveRule(method, uri);
        if (rule == null) {
            filterChain.doFilter(request, response);
            return;
        }

        String clientKey = rule.group + ":" + resolveClientIdentifier(request);
        Bucket bucket = buckets.computeIfAbsent(clientKey, k -> createBucket(rule.capacity, rule.refillMinutes));

        ConsumptionProbe probe = bucket.tryConsumeAndReturnRemaining(1);
        if (probe.isConsumed()) {
            response.setHeader("X-RateLimit-Remaining", String.valueOf(probe.getRemainingTokens()));
            filterChain.doFilter(request, response);
            return;
        }

        long nanosToWait = probe.getNanosToWaitForRefill();
        long retryAfterSeconds = Math.max(1L, TimeUnit.NANOSECONDS.toSeconds(nanosToWait) + 1L);

        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setHeader("Retry-After", String.valueOf(retryAfterSeconds));
        response.setHeader("X-RateLimit-Remaining", "0");
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(String.format(
                "{\"status\":429,\"error\":\"Too Many Requests\",\"message\":\"Rate limit exceeded. Please retry after %d seconds.\",\"retryAfterSeconds\":%d}",
                retryAfterSeconds, retryAfterSeconds
        ));
    }

    private RateRule resolveRule(String method, String uri) {
        if (HttpMethod.GET.matches(method) && uri != null && uri.startsWith("/api/public/verify/")) {
            return new RateRule("public-verify", publicVerifyCapacity, publicVerifyRefillMinutes);
        }
        if (HttpMethod.GET.matches(method) && "/api/public/status".equals(uri)) {
            return new RateRule("warmup", warmupCapacity, warmupRefillMinutes);
        }
        if (!HttpMethod.POST.matches(method)) {
            return null;
        }
        if ("/api/auth/login".equals(uri) || "/api/auth/register".equals(uri)) {
            return new RateRule("auth", authCapacity, authRefillMinutes);
        }
        if ("/api/crop-image/analyze".equals(uri) || "/api/assistant/chat".equals(uri)) {
            return new RateRule("ai", aiCapacity, aiRefillMinutes);
        }
        if ("/api/ai/warmup".equals(uri)) {
            return new RateRule("warmup", warmupCapacity, warmupRefillMinutes);
        }
        if (uri != null && uri.startsWith("/api/voice/")) {
            return new RateRule("voice", voiceCapacity, voiceRefillMinutes);
        }
        if (uri != null && uri.startsWith("/api/loss-reports")) {
            return new RateRule("loss", lossCapacity, lossRefillMinutes);
        }
        if (uri != null && (uri.startsWith("/api/equipment") || uri.startsWith("/api/pools"))) {
            return new RateRule("marketplace", lossCapacity, lossRefillMinutes);
        }
        return null;
    }

    private Bucket createBucket(int capacity, long refillMinutes) {
        Bandwidth limit = Bandwidth.builder()
                .capacity(capacity)
                .refillGreedy(capacity, Duration.ofMinutes(refillMinutes))
                .build();
        return Bucket.builder().addLimit(limit).build();
    }

    private String resolveClientIdentifier(HttpServletRequest request) {
        String forwardedFor = request.getHeader("X-Forwarded-For");
        if (forwardedFor != null && !forwardedFor.isBlank()) {
            return forwardedFor.split(",")[0].trim();
        }
        String remoteAddr = request.getRemoteAddr();
        return remoteAddr != null ? remoteAddr : "unknown";
    }

    public void clearBuckets() {
        buckets.clear();
    }

    private record RateRule(String group, int capacity, long refillMinutes) {
    }
}
