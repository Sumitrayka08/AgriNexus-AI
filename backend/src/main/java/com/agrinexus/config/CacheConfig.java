package com.agrinexus.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCache;
import org.springframework.cache.support.SimpleCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;
import java.util.concurrent.TimeUnit;

@Configuration
@EnableCaching
public class CacheConfig {

    public static final String CROP_RECOMMENDATION_RULES_CACHE = "cropRecommendationRules";
    public static final String WEATHER_FORECAST_CACHE = "weatherForecast";
    public static final String WEATHER_HOURLY_CACHE = "weatherHourlyForecast";
    public static final String WEATHER_GEOCODING_CACHE = "weatherGeocoding";
    public static final String SUPPORTED_CROPS_CACHE = "supportedCrops";

    @Bean
    public CacheManager cacheManager() {
        SimpleCacheManager manager = new SimpleCacheManager();
        manager.setCaches(List.of(
                buildCache(CROP_RECOMMENDATION_RULES_CACHE, 30, TimeUnit.MINUTES, 500),
                buildCache(WEATHER_FORECAST_CACHE, 30, TimeUnit.MINUTES, 500),
                buildCache(WEATHER_HOURLY_CACHE, 30, TimeUnit.MINUTES, 500),
                buildCache(WEATHER_GEOCODING_CACHE, 24, TimeUnit.HOURS, 1000),
                buildCache(SUPPORTED_CROPS_CACHE, 30, TimeUnit.MINUTES, 10)
        ));
        return manager;
    }

    private CaffeineCache buildCache(String name, long duration, TimeUnit unit, long maxSize) {
        return new CaffeineCache(name, Caffeine.newBuilder()
                .expireAfterWrite(duration, unit)
                .maximumSize(maxSize)
                .recordStats()
                .build());
    }
}
