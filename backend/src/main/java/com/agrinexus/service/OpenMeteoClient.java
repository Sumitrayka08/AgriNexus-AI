package com.agrinexus.service;

import com.agrinexus.config.CacheConfig;
import com.agrinexus.dto.WeatherResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class OpenMeteoClient {

    private static final Logger log = LoggerFactory.getLogger(OpenMeteoClient.class);
    private static final ParameterizedTypeReference<Map<String, Object>> MAP_TYPE =
            new ParameterizedTypeReference<>() {};

    private final RestClient forecastClient;
    private final RestClient geocodingClient;

    public OpenMeteoClient(
            RestClient.Builder restClientBuilder,
            @Value("${weather.api.url:https://api.open-meteo.com}") String weatherApiUrl,
            @Value("${weather.geocoding.url:https://geocoding-api.open-meteo.com}") String geocodingUrl) {

        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(5000);
        requestFactory.setReadTimeout(8000);

        this.forecastClient = restClientBuilder.clone()
                .baseUrl(weatherApiUrl)
                .requestFactory(requestFactory)
                .build();

        this.geocodingClient = restClientBuilder.clone()
                .baseUrl(geocodingUrl)
                .requestFactory(requestFactory)
                .build();
    }

    @Cacheable(
            value = CacheConfig.WEATHER_GEOCODING_CACHE,
            key = "#location.trim().toLowerCase()",
            unless = "#result == null"
    )
    @SuppressWarnings("unchecked")
    public GeoPoint geocode(String location) {
        if (location == null || location.isBlank()) {
            return null;
        }
        // Strip extra commas or verbose suffixes step by step if exact query misses
        String primaryQuery = location.split(",")[0].trim();
        Map<String, Object> body = geocodingClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/v1/search")
                        .queryParam("name", primaryQuery.isEmpty() ? location.trim() : primaryQuery)
                        .queryParam("count", 1)
                        .queryParam("language", "en")
                        .queryParam("format", "json")
                        .build())
                .retrieve()
                .body(MAP_TYPE);

        if (body == null || !(body.get("results") instanceof List<?> results) || results.isEmpty()) {
            log.debug("Open-Meteo geocoding returned no results for '{}'", location);
            return null;
        }

        Object first = results.get(0);
        if (!(first instanceof Map<?, ?> resultMap)) {
            return null;
        }
        Double lat = toDouble(resultMap.get("latitude"));
        Double lon = toDouble(resultMap.get("longitude"));
        if (lat == null || lon == null) {
            return null;
        }
        return new GeoPoint(lat, lon);
    }

    @Cacheable(
            value = CacheConfig.WEATHER_FORECAST_CACHE,
            key = "T(java.lang.String).format('%.4f:%.4f', #latitude, #longitude)",
            unless = "#result == null"
    )
    public WeatherPayload fetchForecast(double latitude, double longitude) {
        Map<String, Object> body = forecastClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/v1/forecast")
                        .queryParam("latitude", latitude)
                        .queryParam("longitude", longitude)
                        .queryParam("current", "temperature_2m,relative_humidity_2m,precipitation,wind_speed_10m,weather_code")
                        .queryParam("daily", "weather_code,temperature_2m_max,temperature_2m_min,precipitation_sum,precipitation_probability_max")
                        .queryParam("timezone", "auto")
                        .queryParam("forecast_days", 7)
                        .build())
                .retrieve()
                .body(MAP_TYPE);

        if (body == null) {
            throw new IllegalStateException("Empty forecast response from Open-Meteo");
        }

        WeatherResponse.CurrentWeather current = parseCurrent(body.get("current"));
        List<WeatherResponse.DailyForecast> daily = parseDaily(body.get("daily"));
        return new WeatherPayload(current, daily);
    }

    @Cacheable(
            value = CacheConfig.WEATHER_HOURLY_CACHE,
            key = "T(java.lang.String).format('hourly:%.4f:%.4f', #latitude, #longitude)",
            unless = "#result == null || #result.isEmpty()"
    )
    @SuppressWarnings("unchecked")
    public List<HourlyForecastPoint> fetchHourlyForecast(double latitude, double longitude) {
        Map<String, Object> body = forecastClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/v1/forecast")
                        .queryParam("latitude", latitude)
                        .queryParam("longitude", longitude)
                        .queryParam("hourly", "temperature_2m,relative_humidity_2m,precipitation,precipitation_probability,wind_speed_10m,weather_code")
                        .queryParam("timezone", "Asia/Kolkata")
                        .queryParam("forecast_days", 3)
                        .build())
                .retrieve()
                .body(MAP_TYPE);

        if (body == null || !(body.get("hourly") instanceof Map<?, ?> map)) {
            throw new IllegalStateException("Empty hourly forecast response from Open-Meteo");
        }
        List<Object> times = map.get("time") instanceof List<?> l ? (List<Object>) l : List.of();
        List<Object> temps = map.get("temperature_2m") instanceof List<?> l ? (List<Object>) l : List.of();
        List<Object> humidities = map.get("relative_humidity_2m") instanceof List<?> l ? (List<Object>) l : List.of();
        List<Object> precip = map.get("precipitation") instanceof List<?> l ? (List<Object>) l : List.of();
        List<Object> probs = map.get("precipitation_probability") instanceof List<?> l ? (List<Object>) l : List.of();
        List<Object> winds = map.get("wind_speed_10m") instanceof List<?> l ? (List<Object>) l : List.of();
        List<Object> codes = map.get("weather_code") instanceof List<?> l ? (List<Object>) l : List.of();

        List<HourlyForecastPoint> result = new ArrayList<>(times.size());
        for (int i = 0; i < times.size(); i++) {
            result.add(new HourlyForecastPoint(
                    String.valueOf(times.get(i)),
                    i < temps.size() ? toDouble(temps.get(i)) : null,
                    i < humidities.size() ? toDouble(humidities.get(i)) : null,
                    i < precip.size() ? toDouble(precip.get(i)) : 0.0,
                    i < probs.size() ? toInt(probs.get(i)) : 0,
                    i < winds.size() ? toDouble(winds.get(i)) : null,
                    i < codes.size() ? toInt(codes.get(i)) : null
            ));
        }
        return result;
    }

    private WeatherResponse.CurrentWeather parseCurrent(Object currentObj) {
        WeatherResponse.CurrentWeather current = new WeatherResponse.CurrentWeather();
        if (!(currentObj instanceof Map<?, ?> map)) {
            return current;
        }
        current.setTemperatureC(toDouble(map.get("temperature_2m")));
        current.setHumidityPercent(toDouble(map.get("relative_humidity_2m")));
        current.setPrecipitationMm(toDouble(map.get("precipitation")));
        current.setWindSpeedKmh(toDouble(map.get("wind_speed_10m")));
        Integer code = toInt(map.get("weather_code"));
        current.setWeatherCode(code);
        current.setConditionLabel(describeWeatherCode(code));
        return current;
    }

    @SuppressWarnings("unchecked")
    private List<WeatherResponse.DailyForecast> parseDaily(Object dailyObj) {
        List<WeatherResponse.DailyForecast> list = new ArrayList<>();
        if (!(dailyObj instanceof Map<?, ?> map)) {
            return list;
        }
        List<Object> dates = map.get("time") instanceof List<?> l ? (List<Object>) l : List.of();
        List<Object> maxTemps = map.get("temperature_2m_max") instanceof List<?> l ? (List<Object>) l : List.of();
        List<Object> minTemps = map.get("temperature_2m_min") instanceof List<?> l ? (List<Object>) l : List.of();
        List<Object> precip = map.get("precipitation_sum") instanceof List<?> l ? (List<Object>) l : List.of();
        List<Object> probs = map.get("precipitation_probability_max") instanceof List<?> l ? (List<Object>) l : List.of();
        List<Object> codes = map.get("weather_code") instanceof List<?> l ? (List<Object>) l : List.of();

        int count = dates.size();
        for (int i = 0; i < count; i++) {
            WeatherResponse.DailyForecast day = new WeatherResponse.DailyForecast();
            day.setDate(String.valueOf(dates.get(i)));
            day.setTempMaxC(i < maxTemps.size() ? toDouble(maxTemps.get(i)) : null);
            day.setTempMinC(i < minTemps.size() ? toDouble(minTemps.get(i)) : null);
            day.setPrecipitationMm(i < precip.size() ? toDouble(precip.get(i)) : 0.0);
            day.setRainProbabilityPercent(i < probs.size() ? toInt(probs.get(i)) : 0);
            Integer code = i < codes.size() ? toInt(codes.get(i)) : null;
            day.setWeatherCode(code);
            day.setConditionLabel(describeWeatherCode(code));
            list.add(day);
        }
        return list;
    }

    public static String describeWeatherCode(Integer code) {
        if (code == null) return "Fair";
        if (code == 0) return "Clear Sky";
        if (code <= 3) return "Partly Cloudy";
        if (code <= 48) return "Fog / Mist";
        if (code <= 57) return "Light Drizzle";
        if (code <= 67) return "Rainfall";
        if (code <= 77) return "Snow / Sleet";
        if (code <= 82) return "Rain Showers";
        return "Thunderstorm";
    }

    private static Double toDouble(Object value) {
        return value instanceof Number n ? n.doubleValue() : null;
    }

    private static Integer toInt(Object value) {
        return value instanceof Number n ? n.intValue() : null;
    }

    public record GeoPoint(double latitude, double longitude) {
    }

    public record WeatherPayload(
            WeatherResponse.CurrentWeather current,
            List<WeatherResponse.DailyForecast> dailyForecast
    ) {
    }

    public record HourlyForecastPoint(
            String timeIso,
            Double temperatureC,
            Double humidityPercent,
            Double precipitationMm,
            Integer rainProbabilityPercent,
            Double windSpeedKmh,
            Integer weatherCode
    ) {
    }
}
