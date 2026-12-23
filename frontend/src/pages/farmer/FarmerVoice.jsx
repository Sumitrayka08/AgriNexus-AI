import React, { useEffect, useRef, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { voiceService } from '../../services/voiceService';
import { SpeakButton, VoicePrivacyNote } from '../../components/VoiceButtons';
import { useAccessibility } from '../../context/AccessibilityContext';
import { isSpeechRecognitionSupported, startListening, speakText } from '../../utils/speech';
import { Mic, MicOff, Send, ArrowRight, Volume2 } from 'lucide-react';

const FarmerVoice = () => {
  const { t, i18n } = useTranslation();
  const navigate = useNavigate();
  const lang = i18n.language || 'en';
  const { lowLiteracyMode } = useAccessibility();

  const [capabilities, setCapabilities] = useState(null);
  const [queryText, setQueryText] = useState('');
  const [listening, setListening] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [autoSpeak, setAutoSpeak] = useState(true);
  const [result, setResult] = useState(null);

  const recognitionRef = useRef(null);
  const speechSupported = isSpeechRecognitionSupported();

  useEffect(() => {
    voiceService
      .getCapabilities()
      .then((cap) => setCapabilities(cap))
      .catch(() => {});
    return () => {
      recognitionRef.current?.stop?.();
    };
  }, []);

  const runVoiceQuery = async (textToSend) => {
    const clean = (textToSend || '').trim();
    if (!clean || loading) return;
    setLoading(true);
    setError('');
    try {
      const res = await voiceService.query({ text: clean, lang });
      setResult(res);
      if (autoSpeak && res?.spokenReply) {
        speakText({ text: res.spokenReply, lang });
      }
    } catch {
      setError(t('voicePage.queryError'));
    } finally {
      setLoading(false);
    }
  };

  const handleToggleMic = () => {
    if (!speechSupported) return;
    if (listening) {
      recognitionRef.current?.stop?.();
      setListening(false);
      return;
    }
    setError('');
    setListening(true);
    recognitionRef.current = startListening({
      lang,
      onResult: (transcript) => {
        setQueryText(transcript);
        runVoiceQuery(transcript);
      },
      onError: (reason) => {
        setListening(false);
        if (reason !== 'aborted') {
          setError(t('voice.micError', { reason }));
        }
      },
      onEnd: () => {
        setListening(false);
      },
    });
  };

  const quickPrompts = [
    t('voicePage.samples.spray'),
    t('voicePage.samples.scan'),
    t('voicePage.samples.weather'),
    t('voicePage.samples.alerts'),
    t('voicePage.samples.schemes'),
  ];

  return (
    <div className="max-w-4xl mx-auto space-y-6">
      <div className="rounded-3xl bg-gradient-to-br from-violet-950/60 via-slate-900 to-slate-950 border border-violet-700/40 p-6 space-y-5 text-center">
        <div className="space-y-1">
          <h2 className={`font-bold text-white ${lowLiteracyMode ? 'text-2xl sm:text-3xl' : 'text-xl sm:text-2xl'}`}>
            {t('voicePage.title')}
          </h2>
          <p className="text-sm text-slate-300">{t('voicePage.subtitle')}</p>
        </div>

        <div className="flex flex-col items-center gap-3 py-2">
          {speechSupported ? (
            <button
              type="button"
              onClick={handleToggleMic}
              aria-pressed={listening}
              className={`w-24 h-24 rounded-full flex items-center justify-center border-4 transition-all shadow-xl ${
                listening
                  ? 'bg-rose-500 border-rose-200 text-white animate-pulse scale-105'
                  : 'bg-gradient-to-tr from-emerald-500 to-teal-400 border-emerald-200/70 text-slate-950 hover:scale-105'
              }`}
              aria-label={listening ? t('voice.stopListening') : t('voice.startListening')}
            >
              <Mic className="w-10 h-10" aria-hidden="true" />
            </button>
          ) : (
            <div className="w-20 h-20 rounded-full flex items-center justify-center border border-slate-700 bg-slate-900 text-slate-400">
              <MicOff className="w-8 h-8" aria-hidden="true" />
            </div>
          )}

          <p className="text-xs font-semibold text-slate-200">
            {!speechSupported
              ? t('voicePage.browserUnsupportedNote')
              : listening
              ? t('voice.listeningNow')
              : t('voicePage.tapMicHint')}
          </p>

          <div className="flex flex-wrap items-center justify-center gap-2 text-xs text-slate-300">
            <span className="px-3 py-1 rounded-full bg-slate-950 border border-slate-800">
              {t('voicePage.providerLabel')}: {capabilities?.provider || 'browser'}
            </span>
            <button
              type="button"
              onClick={() => setAutoSpeak((prev) => !prev)}
              aria-pressed={autoSpeak}
              className={`min-h-11 px-3.5 rounded-full border inline-flex items-center gap-1.5 font-semibold ${
                autoSpeak
                  ? 'bg-emerald-950/80 border-emerald-600/60 text-emerald-200'
                  : 'bg-slate-950 border-slate-700 text-slate-300'
              }`}
            >
              <Volume2 className="w-3.5 h-3.5" aria-hidden="true" />
              <span>{autoSpeak ? t('voicePage.autoSpeakOn') : t('voicePage.autoSpeakOff')}</span>
            </button>
          </div>
        </div>

        <form
          onSubmit={(e) => {
            e.preventDefault();
            runVoiceQuery(queryText);
          }}
          className="flex flex-col sm:flex-row gap-2.5"
        >
          <input
            type="text"
            value={queryText}
            onChange={(e) => setQueryText(e.target.value)}
            placeholder={t('voicePage.inputPlaceholder')}
            aria-label={t('voicePage.inputPlaceholder')}
            className="flex-1 min-h-12 rounded-2xl bg-slate-950 border border-slate-700 px-4 text-sm text-white placeholder-slate-400 focus:outline-none focus:ring-2 focus:ring-emerald-400"
          />
          <button
            type="submit"
            disabled={loading || !queryText.trim()}
            className="min-h-12 px-5 rounded-2xl bg-emerald-500 hover:bg-emerald-400 text-slate-950 font-bold text-sm inline-flex items-center justify-center gap-2 disabled:opacity-50"
          >
            <Send className="w-4 h-4" aria-hidden="true" />
            <span>{loading ? t('common.loading') : t('voicePage.askBtn')}</span>
          </button>
        </form>

        <VoicePrivacyNote />
      </div>

      <div className="rounded-3xl bg-slate-900/80 border border-slate-800 p-5 space-y-3">
        <p className="text-xs font-semibold text-slate-300">{t('voicePage.quickExamples')}</p>
        <div className="flex flex-wrap gap-2">
          {quickPrompts.map((prompt) => (
            <button
              key={prompt}
              type="button"
              onClick={() => {
                setQueryText(prompt);
                runVoiceQuery(prompt);
              }}
              className="min-h-11 px-3.5 py-2 rounded-xl bg-slate-950 hover:bg-slate-800 border border-slate-700 text-xs sm:text-sm text-slate-200 text-left transition-colors"
            >
              {prompt}
            </button>
          ))}
        </div>
      </div>

      {error && (
        <div className="rounded-2xl bg-rose-950/60 border border-rose-700 p-4 text-sm text-rose-200">{error}</div>
      )}

      {result && (
        <div className="rounded-3xl bg-slate-900/90 border border-emerald-600/40 p-6 space-y-4">
          <div className="flex items-center justify-between gap-3">
            <span className="text-xs font-bold uppercase tracking-wider text-emerald-300">
              {t('voicePage.answerHeading')}
            </span>
            <SpeakButton text={result.spokenReply} />
          </div>
          {result.intent === 'RAG_FALLBACK' && (
            <div className="rounded-2xl bg-amber-950/50 border border-amber-700/60 p-3.5 space-y-2">
              <p className="text-xs text-amber-200">{t('voicePage.fallbackHint')}</p>
              {Array.isArray(result.suggestions) && result.suggestions.length > 0 && (
                <div className="flex flex-wrap gap-2">
                  {result.suggestions.map((chip) => (
                    <button
                      key={chip}
                      type="button"
                      onClick={() => {
                        setQueryText(chip);
                        runVoiceQuery(chip);
                      }}
                      className="min-h-10 px-3 py-1.5 rounded-xl bg-slate-950 border border-slate-700 text-xs text-slate-200 hover:bg-slate-800"
                    >
                      {chip}
                    </button>
                  ))}
                </div>
              )}
            </div>
          )}
          <p className={`text-white leading-relaxed ${lowLiteracyMode ? 'text-lg' : 'text-base'}`}>
            {result.spokenReply}
          </p>
          {result.route && (
            <button
              type="button"
              onClick={() => navigate(result.route)}
              className="min-h-11 px-4 py-2.5 rounded-xl bg-emerald-500 hover:bg-emerald-400 text-slate-950 font-bold text-sm inline-flex items-center gap-2"
            >
              <span>{result.routeLabel || t('voicePage.openPage')}</span>
              <ArrowRight className="w-4 h-4" aria-hidden="true" />
            </button>
          )}
        </div>
      )}
    </div>
  );
};

export default FarmerVoice;
