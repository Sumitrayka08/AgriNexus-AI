package com.agrinexus.service;

public interface VoiceProvider {

    String getName();

    boolean isAvailable();

    String speechToText(String audioBase64, String sourceLang);

    String translate(String text, String sourceLang, String targetLang);

    String textToSpeech(String text, String lang, String gender);
}
