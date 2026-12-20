package com.agrinexus.service;

import com.agrinexus.config.VoiceProperties;
import org.springframework.stereotype.Service;

/**
 * Disabled-by-default OpenAI-compatible audio transcription adapter.
 * Satisfies the VoiceProvider interface so deployments can swap providers via configuration
 * without modifying route controllers or leaking transcripts in logs.
 */
@Service
public class OpenAiVoiceAdapter implements VoiceProvider {

    private final VoiceProperties voiceProperties;

    public OpenAiVoiceAdapter(VoiceProperties voiceProperties) {
        this.voiceProperties = voiceProperties;
    }

    @Override
    public String getName() {
        return "openai";
    }

    @Override
    public boolean isAvailable() {
        VoiceProperties.OpenAi cfg = voiceProperties.getOpenai();
        return cfg.isEnabled() && cfg.getApiKey() != null && !cfg.getApiKey().isBlank();
    }

    @Override
    public String speechToText(String audioBase64, String sourceLang) {
        if (!isAvailable()) {
            throw new UnsupportedOperationException("OpenAI voice adapter is disabled by default (VOICE_OPENAI_ENABLED=false).");
        }
        throw new UnsupportedOperationException("OpenAI voice adapter requires multipart audio configuration and is disabled by default.");
    }

    @Override
    public String translate(String text, String sourceLang, String targetLang) {
        return text;
    }

    @Override
    public String textToSpeech(String text, String lang, String gender) {
        throw new UnsupportedOperationException("OpenAI voice adapter TTS is disabled by default; use browser Web Speech.");
    }
}
