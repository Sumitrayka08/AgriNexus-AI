package com.agrinexus.dto;

public class IrrigationAdviceResponse {

    private Long farmId;
    private String farmName;
    private String location;
    private boolean irrigationNeededToday;
    private String recommendedAction;
    private String weatherImpactReason;
    private Double forecastTemperatureC;
    private Double forecastHumidityPercent;
    private Double threeDayRainMm;
    private Double sevenDayRainMm;
    private boolean weatherFallbackUsed;

    public Long getFarmId() { return farmId; }
    public void setFarmId(Long farmId) { this.farmId = farmId; }

    public String getFarmName() { return farmName; }
    public void setFarmName(String farmName) { this.farmName = farmName; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public boolean isIrrigationNeededToday() { return irrigationNeededToday; }
    public void setIrrigationNeededToday(boolean irrigationNeededToday) { this.irrigationNeededToday = irrigationNeededToday; }

    public String getRecommendedAction() { return recommendedAction; }
    public void setRecommendedAction(String recommendedAction) { this.recommendedAction = recommendedAction; }

    public String getWeatherImpactReason() { return weatherImpactReason; }
    public void setWeatherImpactReason(String weatherImpactReason) { this.weatherImpactReason = weatherImpactReason; }

    public Double getForecastTemperatureC() { return forecastTemperatureC; }
    public void setForecastTemperatureC(Double forecastTemperatureC) { this.forecastTemperatureC = forecastTemperatureC; }

    public Double getForecastHumidityPercent() { return forecastHumidityPercent; }
    public void setForecastHumidityPercent(Double forecastHumidityPercent) { this.forecastHumidityPercent = forecastHumidityPercent; }

    public Double getThreeDayRainMm() { return threeDayRainMm; }
    public void setThreeDayRainMm(Double threeDayRainMm) { this.threeDayRainMm = threeDayRainMm; }

    public Double getSevenDayRainMm() { return sevenDayRainMm; }
    public void setSevenDayRainMm(Double sevenDayRainMm) { this.sevenDayRainMm = sevenDayRainMm; }

    public boolean isWeatherFallbackUsed() { return weatherFallbackUsed; }
    public void setWeatherFallbackUsed(boolean weatherFallbackUsed) { this.weatherFallbackUsed = weatherFallbackUsed; }
}
