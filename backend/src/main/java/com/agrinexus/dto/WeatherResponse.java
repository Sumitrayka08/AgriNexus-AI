package com.agrinexus.dto;

import java.util.Collections;
import java.util.List;

public class WeatherResponse {

    private Long farmId;
    private String farmName;
    private String location;
    private Double latitude;
    private Double longitude;
    private boolean fallbackUsed;
    private String source;
    private String advisorySummary;
    private CurrentWeather current;
    private List<DailyForecast> dailyForecast = Collections.emptyList();

    public Long getFarmId() { return farmId; }
    public void setFarmId(Long farmId) { this.farmId = farmId; }

    public String getFarmName() { return farmName; }
    public void setFarmName(String farmName) { this.farmName = farmName; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }

    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }

    public boolean isFallbackUsed() { return fallbackUsed; }
    public void setFallbackUsed(boolean fallbackUsed) { this.fallbackUsed = fallbackUsed; }

    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }

    public String getAdvisorySummary() { return advisorySummary; }
    public void setAdvisorySummary(String advisorySummary) { this.advisorySummary = advisorySummary; }

    public CurrentWeather getCurrent() { return current; }
    public void setCurrent(CurrentWeather current) { this.current = current; }

    public List<DailyForecast> getDailyForecast() { return dailyForecast; }
    public void setDailyForecast(List<DailyForecast> dailyForecast) { this.dailyForecast = dailyForecast; }

    public static class CurrentWeather {
        private Double temperatureC;
        private Double humidityPercent;
        private Double precipitationMm;
        private Double windSpeedKmh;
        private Integer weatherCode;
        private String conditionLabel;

        public Double getTemperatureC() { return temperatureC; }
        public void setTemperatureC(Double temperatureC) { this.temperatureC = temperatureC; }

        public Double getHumidityPercent() { return humidityPercent; }
        public void setHumidityPercent(Double humidityPercent) { this.humidityPercent = humidityPercent; }

        public Double getPrecipitationMm() { return precipitationMm; }
        public void setPrecipitationMm(Double precipitationMm) { this.precipitationMm = precipitationMm; }

        public Double getWindSpeedKmh() { return windSpeedKmh; }
        public void setWindSpeedKmh(Double windSpeedKmh) { this.windSpeedKmh = windSpeedKmh; }

        public Integer getWeatherCode() { return weatherCode; }
        public void setWeatherCode(Integer weatherCode) { this.weatherCode = weatherCode; }

        public String getConditionLabel() { return conditionLabel; }
        public void setConditionLabel(String conditionLabel) { this.conditionLabel = conditionLabel; }
    }

    public static class DailyForecast {
        private String date;
        private Double tempMaxC;
        private Double tempMinC;
        private Double precipitationMm;
        private Integer rainProbabilityPercent;
        private Integer weatherCode;
        private String conditionLabel;

        public String getDate() { return date; }
        public void setDate(String date) { this.date = date; }

        public Double getTempMaxC() { return tempMaxC; }
        public void setTempMaxC(Double tempMaxC) { this.tempMaxC = tempMaxC; }

        public Double getTempMinC() { return tempMinC; }
        public void setTempMinC(Double tempMinC) { this.tempMinC = tempMinC; }

        public Double getPrecipitationMm() { return precipitationMm; }
        public void setPrecipitationMm(Double precipitationMm) { this.precipitationMm = precipitationMm; }

        public Integer getRainProbabilityPercent() { return rainProbabilityPercent; }
        public void setRainProbabilityPercent(Integer rainProbabilityPercent) { this.rainProbabilityPercent = rainProbabilityPercent; }

        public Integer getWeatherCode() { return weatherCode; }
        public void setWeatherCode(Integer weatherCode) { this.weatherCode = weatherCode; }

        public String getConditionLabel() { return conditionLabel; }
        public void setConditionLabel(String conditionLabel) { this.conditionLabel = conditionLabel; }
    }
}
