package com.agrinexus.service;

import com.agrinexus.dto.IrrigationAdviceResponse;
import com.agrinexus.dto.WeatherResponse;
import com.agrinexus.entity.Farm;
import com.agrinexus.entity.IrrigationInformation;
import com.agrinexus.entity.User;
import com.agrinexus.repository.IrrigationInformationRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class IrrigationService {

    private final IrrigationInformationRepository irrigationRepository;
    private final FarmService farmService;
    private final WeatherService weatherService;

    public IrrigationService(IrrigationInformationRepository irrigationRepository, FarmService farmService) {
        this(irrigationRepository, farmService, null);
    }

    @Autowired
    public IrrigationService(IrrigationInformationRepository irrigationRepository,
                             FarmService farmService,
                             WeatherService weatherService) {
        this.irrigationRepository = irrigationRepository;
        this.farmService = farmService;
        this.weatherService = weatherService;
    }

    public IrrigationInformation saveIrrigation(User user, Long farmId, IrrigationInformation info) {
        Farm farm = farmService.getFarmByIdAndUser(farmId, user);
        info.setFarm(farm);
        return irrigationRepository.save(info);
    }

    public List<IrrigationInformation> getIrrigationByFarm(Long farmId, User user) {
        farmService.getFarmByIdAndUser(farmId, user);
        return irrigationRepository.findByFarmId(farmId);
    }

    public IrrigationInformation updateIrrigation(Long id, User user, IrrigationInformation updated) {
        IrrigationInformation existing = irrigationRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Irrigation record not found with id: " + id));

        farmService.getFarmByIdAndUser(existing.getFarm().getId(), user);

        if (updated.getIrrigationType() != null) existing.setIrrigationType(updated.getIrrigationType());
        if (updated.getFrequency() != null) existing.setFrequency(updated.getFrequency());
        if (updated.getWaterSource() != null) existing.setWaterSource(updated.getWaterSource());
        if (updated.getLastIrrigationDate() != null) existing.setLastIrrigationDate(updated.getLastIrrigationDate());
        if (updated.getNextIrrigationDate() != null) existing.setNextIrrigationDate(updated.getNextIrrigationDate());
        if (updated.getNotes() != null) existing.setNotes(updated.getNotes());

        return irrigationRepository.save(existing);
    }

    public IrrigationAdviceResponse getIrrigationAdvice(Long farmId, User user) {
        Farm farm = farmService.getFarmByIdAndUser(farmId, user);
        List<IrrigationInformation> records = irrigationRepository.findByFarmId(farmId);
        String method = records.isEmpty()
                ? (farm.getIrrigationMethod() != null ? farm.getIrrigationMethod() : "Drip Irrigation")
                : records.get(records.size() - 1).getIrrigationType();

        WeatherResponse weather = weatherService != null ? weatherService.getWeatherForFarm(farm) : null;
        double currentTemp = weather != null && weather.getCurrent() != null && weather.getCurrent().getTemperatureC() != null
                ? weather.getCurrent().getTemperatureC() : 27.0;
        double currentHumidity = weather != null && weather.getCurrent() != null && weather.getCurrent().getHumidityPercent() != null
                ? weather.getCurrent().getHumidityPercent() : 62.0;

        List<WeatherResponse.DailyForecast> forecast = weather != null ? weather.getDailyForecast() : List.of();
        double threeDayRain = forecast.stream().limit(3)
                .mapToDouble(d -> d.getPrecipitationMm() != null ? d.getPrecipitationMm() : 0.0).sum();
        double sevenDayRain = forecast.stream()
                .mapToDouble(d -> d.getPrecipitationMm() != null ? d.getPrecipitationMm() : 0.0).sum();

        IrrigationAdviceResponse advice = new IrrigationAdviceResponse();
        advice.setFarmId(farm.getId());
        advice.setFarmName(farm.getFarmName());
        advice.setLocation(farm.getLocation());
        advice.setForecastTemperatureC(Math.round(currentTemp * 10.0) / 10.0);
        advice.setForecastHumidityPercent(Math.round(currentHumidity * 10.0) / 10.0);
        advice.setThreeDayRainMm(Math.round(threeDayRain * 10.0) / 10.0);
        advice.setSevenDayRainMm(Math.round(sevenDayRain * 10.0) / 10.0);
        advice.setWeatherFallbackUsed(weather == null || weather.isFallbackUsed());

        if (threeDayRain >= 15.0) {
            advice.setIrrigationNeededToday(false);
            advice.setRecommendedAction("Skip today's " + method + " cycle and inspect field drainage.");
            advice.setWeatherImpactReason(String.format(
                    "Forecast shows %.1f mm rainfall in the next 3 days (%.1f mm over 7 days), so natural precipitation will cover root-zone moisture.",
                    threeDayRain, sevenDayRain));
        } else if (threeDayRain >= 5.0 || currentHumidity >= 80.0) {
            advice.setIrrigationNeededToday(false);
            advice.setRecommendedAction("Reduce " + method + " volume by 50% and delay 24–48 hours.");
            advice.setWeatherImpactReason(String.format(
                    "Light rainfall (%.1f mm over 3 days) and %.0f%% relative humidity reduce evapotranspiration demand.",
                    threeDayRain, currentHumidity));
        } else if (currentTemp >= 33.0 || (currentHumidity <= 45.0 && sevenDayRain < 5.0)) {
            advice.setIrrigationNeededToday(true);
            advice.setRecommendedAction("Schedule high-efficiency " + method + " early morning or dusk (+25% duration).");
            advice.setWeatherImpactReason(String.format(
                    "High ambient temperature (%.1f°C), %.0f%% humidity, and dry 3-day outlook (%.1f mm rain) increase crop water loss.",
                    currentTemp, currentHumidity, threeDayRain));
        } else {
            advice.setIrrigationNeededToday(true);
            advice.setRecommendedAction("Maintain standard " + method + " schedule.");
            advice.setWeatherImpactReason(String.format(
                    "Moderate temperature (%.1f°C), %.0f%% humidity, and minimal 3-day rainfall (%.1f mm) support normal soil moisture replenishment.",
                    currentTemp, currentHumidity, threeDayRain));
        }

        return advice;
    }
}

