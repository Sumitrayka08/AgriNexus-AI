import React, { useEffect, useRef, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { Mic, MicOff, Volume2, VolumeX, ShieldCheck } from 'lucide-react';
import {
  hasVoiceForLanguage,
  isSpeechRecognitionSupported,
  isSpeechSynthesisSupported,
  startListening,
  stopSpeaking,
  speakText,
} from '../utils/speech';

export const MicButton = ({ onTranscript, onVoiceError, disabled = false }) => {
  const { t, i18n } = useTranslation();
  const [listening, setListening] = useState(false);
  const recognitionRef = useRef(null);
  const supported = isSpeechRecognitionSupported();

  useEffect(() => {
    return () => {
      recognitionRef.current?.stop?.();
    };
  }, []);

  if (!supported) {
    return (
      <button
        type="button"
        disabled
        title={t('voice.micUnsupported')}
        aria-label={t('voice.micUnsupported')}
        className="min-h-11 min-w-11 inline-flex items-center justify-center rounded-xl border border-slate-800 bg-slate-900/60 text-slate-500 cursor-not-allowed shrink-0"
      >
        <MicOff className="w-4 h-4" />
      </button>
    );
  }

  const handleToggle = () => {
    if (disabled) return;
    if (listening) {
      recognitionRef.current?.stop?.();
      setListening(false);
      return;
    }

    setListening(true);
    recognitionRef.current = startListening({
      lang: i18n.language || 'en',
      onResult: (transcript) => {
        onTranscript?.(transcript);
      },
      onError: (reason) => {
        setListening(false);
        if (reason !== 'aborted') {
          onVoiceError?.(t('voice.micError', { reason }));
        }
      },
      onEnd: () => {
        setListening(false);
      },
    });
  };

  return (
    <button
      type="button"
      onClick={handleToggle}
      disabled={disabled}
      title={listening ? t('voice.stopListening') : t('voice.startListening')}
      aria-label={listening ? t('voice.stopListening') : t('voice.startListening')}
      aria-pressed={listening}
      className={`min-h-11 px-3 inline-flex items-center justify-center gap-1.5 rounded-xl border text-xs font-semibold transition-colors shrink-0 ${
        listening
          ? 'bg-rose-500/20 border-rose-500 text-rose-200 animate-pulse'
          : 'bg-slate-900 border-slate-700 text-emerald-300 hover:bg-slate-800'
      } disabled:opacity-50`}
    >
      <Mic className="w-4 h-4" />
      {listening && <span className="hidden sm:inline">{t('voice.listeningNow')}</span>}
    </button>
  );
};

export const SpeakButton = ({ text, className = '' }) => {
  const { t, i18n } = useTranslation();
  const [speaking, setSpeaking] = useState(false);
  const supported = isSpeechSynthesisSupported();

  useEffect(() => {
    return () => {
      stopSpeaking();
    };
  }, []);

  if (!text) return null;

  if (!supported) {
    return (
      <button
        type="button"
        disabled
        title={t('voice.ttsUnsupported')}
        aria-label={t('voice.ttsUnsupported')}
        className={`inline-flex items-center gap-1 px-2.5 min-h-9 rounded-lg border border-slate-800 text-[11px] text-slate-500 cursor-not-allowed ${className}`}
      >
        <VolumeX className="w-3.5 h-3.5" />
        <span>{t('voice.readAloud')}</span>
      </button>
    );
  }

  const handleToggle = () => {
    if (speaking) {
      stopSpeaking();
      setSpeaking(false);
      return;
    }

    speakText({
      text,
      lang: i18n.language || 'en',
      onStart: () => setSpeaking(true),
      onEnd: () => setSpeaking(false),
      onError: () => setSpeaking(false),
    });
  };

  return (
    <button
      type="button"
      onClick={handleToggle}
      title={speaking ? t('voice.stopSpeaking') : t('voice.readAloud')}
      aria-label={speaking ? t('voice.stopSpeaking') : t('voice.readAloud')}
      aria-pressed={speaking}
      className={`inline-flex items-center gap-1.5 px-2.5 min-h-9 rounded-lg border text-[11px] font-medium transition-colors ${
        speaking
          ? 'bg-emerald-500/20 border-emerald-500 text-emerald-200'
          : 'bg-slate-950/70 border-slate-700 text-slate-300 hover:text-white hover:border-slate-500'
      } ${className}`}
    >
      {speaking ? <VolumeX className="w-3.5 h-3.5" /> : <Volume2 className="w-3.5 h-3.5" />}
      <span>{speaking ? t('voice.stopSpeaking') : t('voice.readAloud')}</span>
    </button>
  );
};

export const VoicePrivacyNote = () => {
  const { t, i18n } = useTranslation();
  const micSupported = isSpeechRecognitionSupported();
  const ttsSupported = isSpeechSynthesisSupported();
  const hasLangVoice = hasVoiceForLanguage(i18n.language || 'en');

  if (!micSupported && !ttsSupported) {
    return (
      <p className="text-[11px] text-slate-400">
        {t('voice.micUnsupported')} {t('voice.ttsUnsupported')}
      </p>
    );
  }

  return (
    <div className="space-y-1 text-[11px] text-slate-400">
      <p className="flex items-center gap-1.5">
        <ShieldCheck className="w-3.5 h-3.5 text-emerald-400 shrink-0" />
        <span>{t('voice.privacyNote')}</span>
      </p>
      {ttsSupported && !hasLangVoice && (
        <p className="text-amber-300/90">{t('voice.voiceMissingForLang')}</p>
      )}
    </div>
  );
};
