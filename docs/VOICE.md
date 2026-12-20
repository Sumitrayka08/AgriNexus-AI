# AgriNexus AI — Voice Architecture & Privacy Guide

## 1. Default Mode: Browser Web Speech API (`VOICE_PROVIDER=browser`)
- **Zero-cost default**: Uses client-side Web Speech API (`SpeechRecognition` / `webkitSpeechRecognition` and `speechSynthesis`) mapped to `en-IN`, `hi-IN`, and `te-IN`.
- **Zero server audio persistence**: In browser mode, audio never leaves the farmer's device. Unsupported browsers fall back cleanly to typed text queries and on-screen quick prompt buttons.
- **Deterministic Intent Router (`VoiceIntentService`)**: Spoken or typed queries (`POST /api/voice/query`) are matched across English, Hindi (Devanagari), and Telugu keywords (spray window, leaf scanner, weather, irrigation, schemes, crop loss, equipment, alerts, today) and either return live farm answers or route through `RagAssistantService.answerTransientQuestion` without storing or logging raw user transcripts.

## 2. Optional Server Provider Abstraction (`BhashiniVoiceProvider`, `OpenAiVoiceAdapter`)
- Controlled via environment variables (all disabled by default):
  - `VOICE_PROVIDER=browser`
  - `BHASHINI_ENABLED=false`
  - `BHASHINI_USER_ID`, `BHASHINI_API_KEY`, `BHASHINI_PIPELINE_ID`
  - `BHASHINI_CONFIG_URL` (`https://meity-auth.ulcacontrib.org/ulca/apis/v0/model/getModelsPipeline`)
  - `BHASHINI_INFERENCE_URL` (`https://dhruva-api.bhashini.gov.in/services/inference/pipeline`)
  - `VOICE_OPENAI_ENABLED=false`
- **Important Note on Bhashini Registration & Billing**: Bhashini has transitioned production enterprise usage onto the registered **Bhashini Udyat Portal** tier; therefore `BHASHINI_ENABLED` ships as `false` out of the box so deployments never fail or leak credentials. When disabled or unavailable, `/api/voice/asr`, `/api/voice/translate`, and `/api/voice/tts` return HTTP `503` with `{"fallbackToBrowser": true}` so the UI degrades cleanly to Web Speech & text input.

## 3. Privacy & Caps
- Maximum audio payload: `2,621,440` bytes (`~2.5 MB`, covering `~30s` compressed speech).
- Maximum text length: `500` characters per query.
- Protected by Bucket4j rate limiting (`RATE_LIMIT_VOICE_CAPACITY=25` / minute).
- **No audio recordings or user transcripts are logged or written to disk.**
