package com.agrinexus.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

public class AlertDtos {

    public static class AlertItem {
        private String alertKey;
        private String severity; // RED | YELLOW | GREEN
        private String icon;     // ban | alert-triangle | check-circle | droplet | camera | sparkles | award
        private String severityLabel;
        private String source;   // SPRAY | IRRIGATION | CROP | SCAN | EXPERT | SCHEME
        private String title;
        private String message;
        private LocalDate dueDate;
        private String actionRoute;
        private boolean dismissed;

        public AlertItem() {
        }

        public AlertItem(String alertKey, String severity, String icon, String severityLabel,
                         String source, String title, String message, LocalDate dueDate,
                         String actionRoute, boolean dismissed) {
            this.alertKey = alertKey;
            this.severity = severity;
            this.icon = icon;
            this.severityLabel = severityLabel;
            this.source = source;
            this.title = title;
            this.message = message;
            this.dueDate = dueDate;
            this.actionRoute = actionRoute;
            this.dismissed = dismissed;
        }

        public String getAlertKey() { return alertKey; }
        public void setAlertKey(String alertKey) { this.alertKey = alertKey; }
        public String getSeverity() { return severity; }
        public void setSeverity(String severity) { this.severity = severity; }
        public String getIcon() { return icon; }
        public void setIcon(String icon) { this.icon = icon; }
        public String getSeverityLabel() { return severityLabel; }
        public void setSeverityLabel(String severityLabel) { this.severityLabel = severityLabel; }
        public String getSource() { return source; }
        public void setSource(String source) { this.source = source; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
        public LocalDate getDueDate() { return dueDate; }
        public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }
        public String getActionRoute() { return actionRoute; }
        public void setActionRoute(String actionRoute) { this.actionRoute = actionRoute; }
        public boolean isDismissed() { return dismissed; }
        public void setDismissed(boolean dismissed) { this.dismissed = dismissed; }
    }

    public static class AlertsListResponse {
        private List<AlertItem> alerts;
        private long urgentCount;
        private long cautionCount;
        private long activeCount;
        private long dismissedCount;
        private String generatedAtIst;

        public List<AlertItem> getAlerts() { return alerts; }
        public void setAlerts(List<AlertItem> alerts) { this.alerts = alerts; }
        public long getUrgentCount() { return urgentCount; }
        public void setUrgentCount(long urgentCount) { this.urgentCount = urgentCount; }
        public long getCautionCount() { return cautionCount; }
        public void setCautionCount(long cautionCount) { this.cautionCount = cautionCount; }
        public long getActiveCount() { return activeCount; }
        public void setActiveCount(long activeCount) { this.activeCount = activeCount; }
        public long getDismissedCount() { return dismissedCount; }
        public void setDismissedCount(long dismissedCount) { this.dismissedCount = dismissedCount; }
        public String getGeneratedAtIst() { return generatedAtIst; }
        public void setGeneratedAtIst(String generatedAtIst) { this.generatedAtIst = generatedAtIst; }
    }

    public static class AlertDismissRequest {
        @NotBlank(message = "alertKey is required")
        @Size(max = 160, message = "alertKey must be at most 160 characters")
        private String alertKey;

        public String getAlertKey() { return alertKey; }
        public void setAlertKey(String alertKey) { this.alertKey = alertKey; }
    }

    public static class DailyBriefResponse {
        private String lang;
        private String dateIst;
        private String spokenText;
        private String weatherLine;
        private String sprayStatus;
        private String sprayLine;
        private String alertsLine;
        private String schemesLine;
        private long urgentAlertsCount;
        private long upcomingSchemeCount;
        private List<AlertItem> topAlerts;

        public String getLang() { return lang; }
        public void setLang(String lang) { this.lang = lang; }
        public String getDateIst() { return dateIst; }
        public void setDateIst(String dateIst) { this.dateIst = dateIst; }
        public String getSpokenText() { return spokenText; }
        public void setSpokenText(String spokenText) { this.spokenText = spokenText; }
        public String getWeatherLine() { return weatherLine; }
        public void setWeatherLine(String weatherLine) { this.weatherLine = weatherLine; }
        public String getSprayStatus() { return sprayStatus; }
        public void setSprayStatus(String sprayStatus) { this.sprayStatus = sprayStatus; }
        public String getSprayLine() { return sprayLine; }
        public void setSprayLine(String sprayLine) { this.sprayLine = sprayLine; }
        public String getAlertsLine() { return alertsLine; }
        public void setAlertsLine(String alertsLine) { this.alertsLine = alertsLine; }
        public String getSchemesLine() { return schemesLine; }
        public void setSchemesLine(String schemesLine) { this.schemesLine = schemesLine; }
        public long getUrgentAlertsCount() { return urgentAlertsCount; }
        public void setUrgentAlertsCount(long urgentAlertsCount) { this.urgentAlertsCount = urgentAlertsCount; }
        public long getUpcomingSchemeCount() { return upcomingSchemeCount; }
        public void setUpcomingSchemeCount(long upcomingSchemeCount) { this.upcomingSchemeCount = upcomingSchemeCount; }
        public List<AlertItem> getTopAlerts() { return topAlerts; }
        public void setTopAlerts(List<AlertItem> topAlerts) { this.topAlerts = topAlerts; }
    }
}
