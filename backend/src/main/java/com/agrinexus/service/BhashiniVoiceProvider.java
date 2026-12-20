package com.agrinexus.service;

import com.agrinexus.config.VoiceProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

/**
 * Optional Bhashini (ULCA / Dhruva) pipeline client gated behind BHASHINI_ENABLED=false.
 * Follows the verified ULCA getModelsPipeline + Dhruva inference pipeline contract.
 * Never logs audio payloads or user transcripts.
 */
@Service
public class BhashiniVoiceProvider implements VoiceProvider {

    private static final Logger log = LoggerFactory.getLogger(BhashiniVoiceProvider.class);
    private static final ParameterizedTypeReference<Map<String, Object>> MAP_TYPE =
            new ParameterizedTypeReference<>() {};

    private final VoiceProperties voiceProperties;
    private final RestClient configClient;
    private final RestClient inferenceClient;

    public BhashiniVoiceProvider(RestClient.Builder restClientBuilder, VoiceProperties voiceProperties) {
        this.voiceProperties = voiceProperties;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(12000);
        this.configClient = restClientBuilder.clone().requestFactory(factory).build();
        this.inferenceClient = restClientBuilder.clone().requestFactory(factory).build();
    }

    @Override
    public String getName() {
        return "bhashini";
    }

    @Override
    public boolean isAvailable() {
        VoiceProperties.Bhashini cfg = voiceProperties.getBhashini();
        return cfg.isEnabled()
                && cfg.getUserId() != null && !cfg.getUserId().isBlank()
                && cfg.getApiKey() != null && !cfg.getApiKey().isBlank();
    }

    @Override
    @SuppressWarnings("unchecked")
    public String speechToText(String audioBase64, String sourceLang) {
        ensureAvailable();
        PipelineBinding binding = fetchPipelineConfig(List.of(
                Map.of("taskType", "asr", "config", Map.of("language", Map.of("sourceLanguage", normalizeBhashiniLang(sourceLang))))
        ));
        String serviceId = findServiceId(binding.responseConfigs(), "asr");

        Map<String, Object> payload = Map.of(
                "pipelineTasks", List.of(Map.of(
                        "taskType", "asr",
                        "config", Map.of(
                                "language", Map.of("sourceLanguage", normalizeBhashiniLang(sourceLang)),
                                "serviceId", serviceId,
                                "audioFormat", "wav",
                                "samplingRate", 16000
                        )
                )),
                "inputData", Map.of("audio", List.of(Map.of("audioContent", audioBase64)))
        );

        Map<String, Object> res = callInference(binding, payload);
        List<Map<String, Object>> responses = (List<Map<String, Object>>) res.get("pipelineResponse");
        if (responses == null || responses.isEmpty()) {
            throw new IllegalStateException("Bhashini ASR returned empty pipelineResponse");
        }
        List<Map<String, Object>> outputs = (List<Map<String, Object>>) responses.get(0).get("output");
        if (outputs == null || outputs.isEmpty()) {
            return "";
        }
        Object transcript = outputs.get(0).get("source");
        return transcript != null ? String.valueOf(transcript).trim() : "";
    }

    @Override
    @SuppressWarnings("unchecked")
    public String translate(String text, String sourceLang, String targetLang) {
        ensureAvailable();
        String src = normalizeBhashiniLang(sourceLang);
        String tgt = normalizeBhashiniLang(targetLang);
        if (src.equals(tgt)) {
            return text;
        }
        PipelineBinding binding = fetchPipelineConfig(List.of(
                Map.of("taskType", "translation", "config", Map.of(
                        "language", Map.of("sourceLanguage", src, "targetLanguage", tgt)
                ))
        ));
        String serviceId = findServiceId(binding.responseConfigs(), "translation");

        Map<String, Object> payload = Map.of(
                "pipelineTasks", List.of(Map.of(
                        "taskType", "translation",
                        "config", Map.of(
                                "language", Map.of("sourceLanguage", src, "targetLanguage", tgt),
                                "serviceId", serviceId
                        )
                )),
                "inputData", Map.of("input", List.of(Map.of("source", text)))
        );

        Map<String, Object> res = callInference(binding, payload);
        List<Map<String, Object>> responses = (List<Map<String, Object>>) res.get("pipelineResponse");
        if (responses == null || responses.isEmpty()) {
            throw new IllegalStateException("Bhashini translation returned empty pipelineResponse");
        }
        List<Map<String, Object>> outputs = (List<Map<String, Object>>) responses.get(0).get("output");
        if (outputs == null || outputs.isEmpty()) {
            return text;
        }
        Object translated = outputs.get(0).get("target");
        return translated != null ? String.valueOf(translated).trim() : text;
    }

    @Override
    @SuppressWarnings("unchecked")
    public String textToSpeech(String text, String lang, String gender) {
        ensureAvailable();
        String code = normalizeBhashiniLang(lang);
        PipelineBinding binding = fetchPipelineConfig(List.of(
                Map.of("taskType", "tts", "config", Map.of("language", Map.of("sourceLanguage", code)))
        ));
        String serviceId = findServiceId(binding.responseConfigs(), "tts");

        Map<String, Object> payload = Map.of(
                "pipelineTasks", List.of(Map.of(
                        "taskType", "tts",
                        "config", Map.of(
                                "language", Map.of("sourceLanguage", code),
                                "serviceId", serviceId,
                                "gender", (gender != null && !gender.isBlank()) ? gender : "female"
                        )
                )),
                "inputData", Map.of("input", List.of(Map.of("source", text)))
        );

        Map<String, Object> res = callInference(binding, payload);
        List<Map<String, Object>> responses = (List<Map<String, Object>>) res.get("pipelineResponse");
        if (responses == null || responses.isEmpty()) {
            throw new IllegalStateException("Bhashini TTS returned empty pipelineResponse");
        }
        List<Map<String, Object>> audioList = (List<Map<String, Object>>) responses.get(0).get("audio");
        if (audioList == null || audioList.isEmpty()) {
            throw new IllegalStateException("Bhashini TTS returned no audio content");
        }
        Object audioContent = audioList.get(0).get("audioContent");
        return audioContent != null ? String.valueOf(audioContent) : "";
    }

    @SuppressWarnings("unchecked")
    private PipelineBinding fetchPipelineConfig(List<Map<String, Object>> tasks) {
        VoiceProperties.Bhashini cfg = voiceProperties.getBhashini();
        Map<String, Object> reqBody = Map.of(
                "pipelineTasks", tasks,
                "pipelineRequestConfig", Map.of("pipelineId", cfg.getPipelineId())
        );

        Map<String, Object> body = configClient.post()
                .uri(cfg.getConfigUrl())
                .contentType(MediaType.APPLICATION_JSON)
                .header("userID", cfg.getUserId())
                .header("ulcaApiKey", cfg.getApiKey())
                .body(reqBody)
                .retrieve()
                .body(MAP_TYPE);

        if (body == null) {
            throw new IllegalStateException("Empty Bhashini pipeline config response");
        }

        Map<String, Object> endpoint = (Map<String, Object>) body.get("pipelineInferenceAPIEndPoint");
        String callbackUrl = endpoint != null && endpoint.get("callbackUrl") != null
                ? String.valueOf(endpoint.get("callbackUrl"))
                : cfg.getInferenceUrl();
        Map<String, Object> keyObj = endpoint != null ? (Map<String, Object>) endpoint.get("inferenceApiKey") : null;
        String headerName = keyObj != null && keyObj.get("name") != null
                ? String.valueOf(keyObj.get("name"))
                : HttpHeaders.AUTHORIZATION;
        String headerValue = keyObj != null && keyObj.get("value") != null
                ? String.valueOf(keyObj.get("value"))
                : "";
        List<Map<String, Object>> responseConfigs = body.get("pipelineResponseConfig") instanceof List<?> list
                ? (List<Map<String, Object>>) list
                : List.of();
        return new PipelineBinding(callbackUrl, headerName, headerValue, responseConfigs);
    }

    private Map<String, Object> callInference(PipelineBinding binding, Map<String, Object> payload) {
        Map<String, Object> res = inferenceClient.post()
                .uri(binding.callbackUrl())
                .contentType(MediaType.APPLICATION_JSON)
                .header(binding.authHeaderName(), binding.authHeaderValue())
                .body(payload)
                .retrieve()
                .body(MAP_TYPE);
        if (res == null) {
            throw new IllegalStateException("Empty response from Bhashini inference endpoint");
        }
        return res;
    }

    @SuppressWarnings("unchecked")
    private String findServiceId(List<Map<String, Object>> responseConfigs, String taskType) {
        for (Map<String, Object> cfg : responseConfigs) {
            if (taskType.equals(cfg.get("taskType")) && cfg.get("config") instanceof List<?> innerList && !innerList.isEmpty()) {
                Object first = innerList.get(0);
                if (first instanceof Map<?, ?> m && m.get("serviceId") != null) {
                    return String.valueOf(m.get("serviceId"));
                }
            }
        }
        return "";
    }

    private void ensureAvailable() {
        if (!isAvailable()) {
            log.debug("Bhashini provider requested while BHASHINI_ENABLED=false or credentials missing");
            throw new UnsupportedOperationException("Bhashini provider is disabled or unconfigured. Using browser Web Speech fallback.");
        }
    }

    private String normalizeBhashiniLang(String lang) {
        if (lang == null) return "en";
        String lower = lang.trim().toLowerCase();
        if (lower.startsWith("hi")) return "hi";
        if (lower.startsWith("te")) return "te";
        return "en";
    }

    private record PipelineBinding(
            String callbackUrl,
            String authHeaderName,
            String authHeaderValue,
            List<Map<String, Object>> responseConfigs
    ) {
    }
}
