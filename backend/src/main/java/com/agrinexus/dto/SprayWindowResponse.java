package com.agrinexus.dto;

import java.util.List;

public class SprayWindowResponse {

    private Long farmId;
    private String farmName;
    private String location;
    private String crop;
    private String currentStatus; // GREEN | YELLOW | RED
    private String currentIcon;   // check-circle | alert-triangle | ban
    private String currentStatusLabel;
    private String summary;
    private String rainTomorrowAnswer;
    private String disclaimer;
    private boolean fallbackUsed;
    private String source;
    private String generatedAtIst;
    private List<RecommendedBlock> recommendedWindows;
    private List<HourlySlot> hourlySlots;

    public Long getFarmId() { return farmId; }
    public void setFarmId(Long farmId) { this.farmId = farmId; }

    public String getFarmName() { return farmName; }
    public void setFarmName(String farmName) { this.farmName = farmName; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public String getCrop() { return crop; }
    public void setCrop(String crop) { this.crop = crop; }

    public String getCurrentStatus() { return currentStatus; }
    public void setCurrentStatus(String currentStatus) { this.currentStatus = currentStatus; }

    public String getCurrentIcon() { return currentIcon; }
    public void setCurrentIcon(String currentIcon) { this.currentIcon = currentIcon; }

    public String getCurrentStatusLabel() { return currentStatusLabel; }
    public void setCurrentStatusLabel(String currentStatusLabel) { this.currentStatusLabel = currentStatusLabel; }

    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }

    public String getRainTomorrowAnswer() { return rainTomorrowAnswer; }
    public void setRainTomorrowAnswer(String rainTomorrowAnswer) { this.rainTomorrowAnswer = rainTomorrowAnswer; }

    public String getDisclaimer() { return disclaimer; }
    public void setDisclaimer(String disclaimer) { this.disclaimer = disclaimer; }

    public boolean isFallbackUsed() { return fallbackUsed; }
    public void setFallbackUsed(boolean fallbackUsed) { this.fallbackUsed = fallbackUsed; }

    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }

    public String getGeneratedAtIst() { return generatedAtIst; }
    public void setGeneratedAtIst(String generatedAtIst) { this.generatedAtIst = generatedAtIst; }

    public List<RecommendedBlock> getRecommendedWindows() { return recommendedWindows; }
    public void setRecommendedWindows(List<RecommendedBlock> recommendedWindows) { this.recommendedWindows = recommendedWindows; }

    public List<HourlySlot> getHourlySlots() { return hourlySlots; }
    public void setHourlySlots(List<HourlySlot> hourlySlots) { this.hourlySlots = hourlySlots; }

    public static class RecommendedBlock {
        private String startTimeIso;
        private String endTimeIso;
        private String status;
        private String icon;
        private String statusLabel;
        private int hoursCount;
        private String note;

        public String getStartTimeIso() { return startTimeIso; }
        public void setStartTimeIso(String startTimeIso) { this.startTimeIso = startTimeIso; }

        public String getEndTimeIso() { return endTimeIso; }
        public void setEndTimeIso(String endTimeIso) { this.endTimeIso = endTimeIso; }

        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }

        public String getIcon() { return icon; }
        public void setIcon(String icon) { this.icon = icon; }

        public String getStatusLabel() { return statusLabel; }
        public void setStatusLabel(String statusLabel) { this.statusLabel = statusLabel; }

        public int getHoursCount() { return hoursCount; }
        public void setHoursCount(int hoursCount) { this.hoursCount = hoursCount; }

        public String getNote() { return note; }
        public void setNote(String note) { this.note = note; }
    }

    public static class HourlySlot {
        private String timeIso;
        private String status; // GREEN | YELLOW | RED
        private String icon;
        private String statusLabel;
        private Double temperatureC;
        private Double humidityPercent;
        private Double precipitationMm;
        private Integer rainProbabilityPercent;
        private Double windSpeedKmh;
        private List<String> reasons;

        public String getTimeIso() { return timeIso; }
        public void setTimeIso(String timeIso) { this.timeIso = timeIso; }

        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }

        public String getIcon() { return icon; }
        public void setIcon(String icon) { this.icon = icon; }

        public String getStatusLabel() { return statusLabel; }
        public void setStatusLabel(String statusLabel) { this.statusLabel = statusLabel; }

        public Double getTemperatureC() { return temperatureC; }
        public void setTemperatureC(Double temperatureC) { this.temperatureC = temperatureC; }

        public Double getHumidityPercent() { return humidityPercent; }
        public void setHumidityPercent(Double humidityPercent) { this.humidityPercent = humidityPercent; }

        public Double getPrecipitationMm() { return precipitationMm; }
        public void setPrecipitationMm(Double precipitationMm) { this.precipitationMm = precipitationMm; }

        public Integer getRainProbabilityPercent() { return rainProbabilityPercent; }
        public void setRainProbabilityPercent(Integer rainProbabilityPercent) { this.rainProbabilityPercent = rainProbabilityPercent; }

        public Double getWindSpeedKmh() { return windSpeedKmh; }
        public void setWindSpeedKmh(Double windSpeedKmh) { this.windSpeedKmh = windSpeedKmh; }

        public List<String> getReasons() { return reasons; }
        public void setReasons(List<String> reasons) { this.reasons = reasons; }
    }
}
