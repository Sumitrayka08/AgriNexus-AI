package com.agrinexus.service;

import com.agrinexus.dto.WeatherResponse;
import com.agrinexus.entity.Farm;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
public class WeatherService {

    private static final Logger log = LoggerFactory.getLogger(WeatherService.class);
    private static final double DEFAULT_LAT = 20.5937;
    private static final double DEFAULT_LON = 78.9629;

    private final OpenMeteoClient openMeteoClient;
    private final FarmService farmService;

    public WeatherService(OpenMeteoClient openMeteoClient, FarmService farmService) {
        this.openMeteoClient = openMeteoClient;
        this.farmService = farmService;
    }

    public WeatherResponse getWeatherForFarm(Farm farm) {
        Double lat = farm.getLatitude();
        Double lon = farm.getLongitude();

        if ((lat == null || lon == null) && farm.getLocation() != null && !farm.getLocation().isBlank()) {
            try {
                OpenMeteoClient.GeoPoint resolved = openMeteoClient.geocode(farm.getLocation());
                if (resolved != null) {
                    lat = resolved.latitude();
                    lon = resolved.longitude();
                    farmService.updateCoordinates(farm, lat, lon);
                }
            } catch (Exception e) {
                log.warn("Geocoding failed for farm '{}' ({}): {}", farm.getFarmName(), farm.getLocation(), e.getMessage());
            }
        }

        if (lat == null || lon == null) {
            return buildFallbackResponse(farm, lat, lon,
                    "Farm coordinates could not be resolved for '" + (farm.getLocation() != null ? farm.getLocation() : "unknown location") + "'; displaying seasonal baseline.");
        }

        try {
            OpenMeteoClient.WeatherPayload payload = openMeteoClient.fetchForecast(lat, lon);
            WeatherResponse response = new WeatherResponse();
            response.setFarmId(farm.getId());
            response.setFarmName(farm.getFarmName());
            response.setLocation(farm.getLocation());
            response.setLatitude(lat);
            response.setLongitude(lon);
            response.setFallbackUsed(false);
            response.setSource("OPEN_METEO");
            response.setCurrent(payload.current());
            response.setDailyForecast(payload.dailyForecast());
            response.setAdvisorySummary(buildAdvisorySummary(payload.current(), payload.dailyForecast()));
            return response;
        } catch (Exception e) {
            log.warn("Open-Meteo forecast call failed for farm {} ({}, {}): {}", farm.getId(), lat, lon, e.getMessage());
            return buildFallbackResponse(farm, lat, lon,
                    "Live weather service is temporarily unreachable; showing seasonal baseline forecast.");
        }
    }

    private WeatherResponse buildFallbackResponse(Farm farm, Double lat, Double lon, String reason) {
        WeatherResponse response = new WeatherResponse();
        response.setFarmId(farm.getId());
        response.setFarmName(farm.getFarmName());
        response.setLocation(farm.getLocation());
        response.setLatitude(lat != null ? lat : DEFAULT_LAT);
        response.setLongitude(lon != null ? lon : DEFAULT_LON);
        response.setFallbackUsed(true);
        response.setSource("FALLBACK_ADVISORY");
        response.setAdvisorySummary(reason);

        WeatherResponse.CurrentWeather current = new WeatherResponse.CurrentWeather();
        current.setTemperatureC(27.0);
        current.setHumidityPercent(62.0);
        current.setPrecipitationMm(0.0);
        current.setWindSpeedKmh(10.0);
        current.setWeatherCode(1);
        current.setConditionLabel("Seasonal Baseline");
        response.setCurrent(current);

        List<WeatherResponse.DailyForecast> days = new ArrayList<>();
        LocalDate today = LocalDate.now();
        for (int i = 0; i < 7; i++) {
            WeatherResponse.DailyForecast day = new WeatherResponse.DailyForecast();
            day.setDate(today.plusDays(i).toString());
            day.setTempMaxC(30.0);
            day.setTempMinC(21.0);
            day.setPrecipitationMm(0.0);
            day.setRainProbabilityPercent(15);
            day.setWeatherCode(1);
            day.setConditionLabel("Seasonal Baseline");
            days.add(day);
        }
        response.setDailyForecast(days);
        return response;
    }

    private String buildAdvisorySummary(WeatherResponse.CurrentWeather current, List<WeatherResponse.DailyForecast> daily) {
        double sevenDayRain = daily.stream()
                .mapToDouble(d -> d.getPrecipitationMm() != null ? d.getPrecipitationMm() : 0.0)
                .sum();
        double maxTemp = daily.stream()
                .mapToDouble(d -> d.getTempMaxC() != null ? d.getTempMaxC() : (current != null && current.getTemperatureC() != null ? current.getTemperatureC() : 26.0))
                .max()
                .orElse(26.0);

        if (sevenDayRain >= 35.0) {
            return String.format("Heavy 7-day rain expected (%.1f mm total). Ensure field drainage and delay foliar spraying.", sevenDayRain);
        }
        if (sevenDayRain >= 10.0) {
            return String.format("Moderate rainfall expected (%.1f mm over 7 days). Conserve water by reducing irrigation cycles.", sevenDayRain);
        }
        if (maxTemp >= 36.0) {
            return String.format("High heat outlook (up to %.1f°C) with low rainfall (%.1f mm). Prioritize early-morning drip irrigation and mulching.", maxTemp, sevenDayRain);
        }
        return String.format("Favorable 7-day field window (peak %.1f°C, %.1f mm cumulative rainfall).", maxTemp, sevenDayRain);
    }
}
