package com.agrinexus.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

public class VoiceDtos {

    public static class VoiceQueryRequest {
        @NotBlank(message = "Voice query text is required")
        @Size(max = 500, message = "Voice query must be at most 500 characters")
        private String text;

        @Size(max = 20)
        private String lang;

        private Long farmId;

        public String getText() { return text; }
        public void setText(String text) { this.text = text; }
        public String getLang() { return lang; }
        public void setLang(String lang) { this.lang = lang; }
        public Long getFarmId() { return farmId; }
        public void setFarmId(Long farmId) { this.farmId = farmId; }
    }

    public static class VoiceQueryResponse {
        private String intent;
        private String route;
        private String routeLabel;
        private String spokenReply;
        private String provider;
        private boolean fallbackUsed;
        private List<String> suggestions;

        public String getIntent() { return intent; }
        public void setIntent(String intent) { this.intent = intent; }
        public String getRoute() { return route; }
        public void setRoute(String route) { this.route = route; }
        public String getRouteLabel() { return routeLabel; }
        public void setRouteLabel(String routeLabel) { this.routeLabel = routeLabel; }
        public String getSpokenReply() { return spokenReply; }
        public void setSpokenReply(String spokenReply) { this.spokenReply = spokenReply; }
        public String getProvider() { return provider; }
        public void setProvider(String provider) { this.provider = provider; }
        public boolean isFallbackUsed() { return fallbackUsed; }
        public void setFallbackUsed(boolean fallbackUsed) { this.fallbackUsed = fallbackUsed; }
        public List<String> getSuggestions() { return suggestions; }
        public void setSuggestions(List<String> suggestions) { this.suggestions = suggestions; }
    }

    public static class VoiceAsrRequest {
        @NotBlank(message = "audioBase64 is required")
        private String audioBase64;

        @Size(max = 20)
        private String lang;

        public String getAudioBase64() { return audioBase64; }
        public void setAudioBase64(String audioBase64) { this.audioBase64 = audioBase64; }
        public String getLang() { return lang; }
        public void setLang(String lang) { this.lang = lang; }
    }

    public static class VoiceTranslateRequest {
        @NotBlank(message = "text is required")
        @Size(max = 500)
        private String text;

        @NotBlank(message = "sourceLang is required")
        @Size(max = 20)
        private String sourceLang;

        @NotBlank(message = "targetLang is required")
        @Size(max = 20)
        private String targetLang;

        public String getText() { return text; }
        public void setText(String text) { this.text = text; }
        public String getSourceLang() { return sourceLang; }
        public void setSourceLang(String sourceLang) { this.sourceLang = sourceLang; }
        public String getTargetLang() { return targetLang; }
        public void setTargetLang(String targetLang) { this.targetLang = targetLang; }
    }

    public static class VoiceTtsRequest {
        @NotBlank(message = "text is required")
        @Size(max = 500)
        private String text;

        @Size(max = 20)
        private String lang;

        @Size(max = 20)
        private String gender;

        public String getText() { return text; }
        public void setText(String text) { this.text = text; }
        public String getLang() { return lang; }
        public void setLang(String lang) { this.lang = lang; }
        public String getGender() { return gender; }
        public void setGender(String gender) { this.gender = gender; }
    }
}
