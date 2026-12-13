package com.agrinexus.exception;

/**
 * Thrown when the downstream AI microservice returns a non-2xx response, times out, or is unreachable.
 * Carries only a safe Retry-After hint and never exposes raw upstream bodies to API callers.
 */
public class AiServiceUnavailableException extends RuntimeException {

    private final int retryAfterSeconds;

    public AiServiceUnavailableException(int retryAfterSeconds, Throwable cause) {
        super("AI service unavailable", cause);
        this.retryAfterSeconds = retryAfterSeconds;
    }

    public int getRetryAfterSeconds() {
        return retryAfterSeconds;
    }
}
