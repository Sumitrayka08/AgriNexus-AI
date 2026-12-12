package com.agrinexus.service;

import com.agrinexus.dto.CropRecommendationRequest;
import com.agrinexus.dto.CropRecommendationResponse;
import com.agrinexus.dto.WeatherResponse;
import com.agrinexus.entity.CropRecommendation;
import com.agrinexus.entity.Farm;
import com.agrinexus.entity.User;
import com.agrinexus.repository.CropRecommendationRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CropRecommendationService {

    private final CropRecommendationRepository cropRecommendationRepository;
    private final AgronomicRuleEngine agronomicRuleEngine;
    private final FarmService farmService;
    private final WeatherService weatherService;

    public CropRecommendationService(CropRecommendationRepository cropRecommendationRepository) {
        this(cropRecommendationRepository, new AgronomicRuleEngine(), null, null);
    }

    public CropRecommendationService(CropRecommendationRepository cropRecommendationRepository,
                                     AgronomicRuleEngine agronomicRuleEngine) {
        this(cropRecommendationRepository, agronomicRuleEngine, null, null);
    }

    @Autowired
    public CropRecommendationService(CropRecommendationRepository cropRecommendationRepository,
                                     AgronomicRuleEngine agronomicRuleEngine,
                                     FarmService farmService,
                                     WeatherService weatherService) {
        this.cropRecommendationRepository = cropRecommendationRepository;
        this.agronomicRuleEngine = agronomicRuleEngine;
        this.farmService = farmService;
        this.weatherService = weatherService;
    }

    public CropRecommendationResponse processRecommendation(User user, CropRecommendationRequest req) {
        double effectiveTemp = req.getTemperature();
        double effectiveHumidity = req.getHumidity();
        double effectiveRainfall = req.getRainfall();

        AgronomicRuleEngine.AgronomicResult baseline = agronomicRuleEngine.evaluate(
                req.getNitrogen(),
                req.getPhosphorus(),
                req.getPotassium(),
                effectiveTemp,
                effectiveHumidity,
                req.getPh(),
                effectiveRainfall
        );

        boolean weatherApplied = false;
        String weatherAdjustmentNote = null;
        String resolvedLocation = req.getLocation();

        if (req.getFarmId() != null && Boolean.TRUE.equals(req.getUseLiveWeather())
                && farmService != null && weatherService != null) {
            Farm farm = farmService.getFarmByIdAndUser(req.getFarmId(), user);
            WeatherResponse weather = weatherService.getWeatherForFarm(farm);
            if (resolvedLocation == null || resolvedLocation.isBlank()) {
                resolvedLocation = farm.getLocation();
            }

            Double liveTemp = weather.getCurrent() != null ? weather.getCurrent().getTemperatureC() : null;
            Double liveHumidity = weather.getCurrent() != null ? weather.getCurrent().getHumidityPercent() : null;
            double sevenDayRain = weather.getDailyForecast().stream()
                    .mapToDouble(d -> d.getPrecipitationMm() != null ? d.getPrecipitationMm() : 0.0)
                    .sum();

            if (liveTemp != null) {
                effectiveTemp = Math.round(((req.getTemperature() + liveTemp) / 2.0) * 10.0) / 10.0;
            }
            if (liveHumidity != null) {
                effectiveHumidity = Math.round(((req.getHumidity() + liveHumidity) / 2.0) * 10.0) / 10.0;
            }
            if (sevenDayRain > 0.0) {
                // Amplify short-term weekly precipitation signal into seasonal rainfall estimation
                effectiveRainfall = Math.round((req.getRainfall() + (sevenDayRain * 4.0)) * 10.0) / 10.0;
            }
            weatherApplied = true;

            AgronomicRuleEngine.AgronomicResult adjusted = agronomicRuleEngine.evaluate(
                    req.getNitrogen(),
                    req.getPhosphorus(),
                    req.getPotassium(),
                    effectiveTemp,
                    effectiveHumidity,
                    req.getPh(),
                    effectiveRainfall
            );

            if (!adjusted.crop().equals(baseline.crop())) {
                weatherAdjustmentNote = String.format(
                        "Farm weather for %s (%s: %.1f°C, %.0f%% humidity, %.1f mm 7-day forecast rain) shifted the recommendation from %s to %s because adjusted climate inputs (%.1f°C, %.0f%% humidity, %.1f mm effective rain) better match %s.",
                        farm.getFarmName(), weather.getSource(),
                        liveTemp != null ? liveTemp : req.getTemperature(),
                        liveHumidity != null ? liveHumidity : req.getHumidity(),
                        sevenDayRain, baseline.crop(), adjusted.crop(),
                        effectiveTemp, effectiveHumidity, effectiveRainfall, adjusted.crop()
                );
            } else {
                weatherAdjustmentNote = String.format(
                        "Farm weather for %s (%s: %.1f°C, %.0f%% humidity, %.1f mm 7-day forecast rain) confirmed %s suitability (effective inputs: %.1f°C, %.0f%% humidity, %.1f mm).",
                        farm.getFarmName(), weather.getSource(),
                        liveTemp != null ? liveTemp : req.getTemperature(),
                        liveHumidity != null ? liveHumidity : req.getHumidity(),
                        sevenDayRain, adjusted.crop(),
                        effectiveTemp, effectiveHumidity, effectiveRainfall
                );
            }
            baseline = adjusted;
        }

        CropRecommendation entity = new CropRecommendation();
        entity.setUser(user);
        entity.setSoilType(req.getSoilType());
        entity.setNitrogen(req.getNitrogen());
        entity.setPhosphorus(req.getPhosphorus());
        entity.setPotassium(req.getPotassium());
        entity.setTemperature(effectiveTemp);
        entity.setHumidity(effectiveHumidity);
        entity.setPh(req.getPh());
        entity.setRainfall(effectiveRainfall);
        entity.setLocation(resolvedLocation);
        entity.setSeason(req.getSeason());

        String finalReason = weatherAdjustmentNote != null
                ? baseline.reason() + " " + weatherAdjustmentNote
                : baseline.reason();

        entity.setRecommendedCrop(baseline.crop());
        entity.setConfidenceScore(baseline.confidence());
        entity.setReason(finalReason);
        entity.setGuidance(baseline.guidance());

        CropRecommendation saved = cropRecommendationRepository.save(entity);

        CropRecommendationResponse response = new CropRecommendationResponse(
                saved.getId(),
                saved.getRecommendedCrop(),
                saved.getConfidenceScore(),
                saved.getReason(),
                saved.getGuidance(),
                weatherApplied ? "AGRONOMIC_RULE_ENGINE_WITH_WEATHER" : "AGRONOMIC_RULE_ENGINE"
        );
        response.setWeatherApplied(weatherApplied);
        response.setWeatherAdjustmentNote(weatherAdjustmentNote);
        return response;
    }

    public List<CropRecommendation> getRecommendations(User user) {
        return cropRecommendationRepository.findByUser(user);
    }

    public Page<CropRecommendation> getRecommendations(User user, Pageable pageable) {
        return cropRecommendationRepository.findByUser(user, pageable);
    }
}