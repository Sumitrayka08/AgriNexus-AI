package com.agrinexus.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "agrinexus.voice")
public class VoiceProperties {

    private String provider = "browser";
    private int maxAudioBytes = 2621440; // ~2.5 MB (~30s compressed speech)
    private int maxTextLength = 500;
    private Bhashini bhashini = new Bhashini();
    private OpenAi openai = new OpenAi();

    public String getProvider() { return provider; }
    public void setProvider(String provider) { this.provider = provider; }

    public int getMaxAudioBytes() { return maxAudioBytes; }
    public void setMaxAudioBytes(int maxAudioBytes) { this.maxAudioBytes = maxAudioBytes; }

    public int getMaxTextLength() { return maxTextLength; }
    public void setMaxTextLength(int maxTextLength) { this.maxTextLength = maxTextLength; }

    public Bhashini getBhashini() { return bhashini; }
    public void setBhashini(Bhashini bhashini) { this.bhashini = bhashini; }

    public OpenAi getOpenai() { return openai; }
    public void setOpenai(OpenAi openai) { this.openai = openai; }

    public static class Bhashini {
        private boolean enabled = false;
        private String configUrl = "https://meity-auth.ulcacontrib.org/ulca/apis/v0/model/getModelsPipeline";
        private String inferenceUrl = "https://dhruva-api.bhashini.gov.in/services/inference/pipeline";
        private String userId = "";
        private String apiKey = "";
        private String pipelineId = "64392f96daac500b55c543cd";

        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }

        public String getConfigUrl() { return configUrl; }
        public void setConfigUrl(String configUrl) { this.configUrl = configUrl; }

        public String getInferenceUrl() { return inferenceUrl; }
        public void setInferenceUrl(String inferenceUrl) { this.inferenceUrl = inferenceUrl; }

        public String getUserId() { return userId; }
        public void setUserId(String userId) { this.userId = userId; }

        public String getApiKey() { return apiKey; }
        public void setApiKey(String apiKey) { this.apiKey = apiKey; }

        public String getPipelineId() { return pipelineId; }
        public void setPipelineId(String pipelineId) { this.pipelineId = pipelineId; }
    }

    public static class OpenAi {
        private boolean enabled = false;
        private String url = "https://api.openai.com/v1/audio/transcriptions";
        private String apiKey = "";
        private String model = "whisper-1";

        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }

        public String getUrl() { return url; }
        public void setUrl(String url) { this.url = url; }

        public String getApiKey() { return apiKey; }
        public void setApiKey(String apiKey) { this.apiKey = apiKey; }

        public String getModel() { return model; }
        public void setModel(String model) { this.model = model; }
    }
}
