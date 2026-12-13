export const SPEECH_LOCALE_BY_LANG = {
  en: 'en-IN',
  hi: 'hi-IN',
  te: 'te-IN',
};

export function resolveSpeechLocale(lang = 'en') {
  const short = (lang || 'en').slice(0, 2).toLowerCase();
  return SPEECH_LOCALE_BY_LANG[short] || 'en-IN';
}

export function getSpeechRecognitionConstructor() {
  if (typeof window === 'undefined') return null;
  return window.SpeechRecognition || window.webkitSpeechRecognition || null;
}

export function isSpeechRecognitionSupported() {
  return Boolean(getSpeechRecognitionConstructor());
}

export function isSpeechSynthesisSupported() {
  return (
    typeof window !== 'undefined' &&
    'speechSynthesis' in window &&
    typeof window.SpeechSynthesisUtterance === 'function'
  );
}

export function hasVoiceForLanguage(lang = 'en') {
  if (!isSpeechSynthesisSupported()) return false;
  const synth = window.speechSynthesis;
  const voices = typeof synth.getVoices === 'function' ? synth.getVoices() : [];
  if (!voices || voices.length === 0) {
    // Some browsers populate getVoices() asynchronously; assume potentially available until loaded
    return true;
  }
  const short = (lang || 'en').slice(0, 2).toLowerCase();
  return voices.some((v) => v?.lang && v.lang.toLowerCase().startsWith(short));
}

export function startListening({ lang = 'en', onResult, onError, onEnd } = {}) {
  const Recognition = getSpeechRecognitionConstructor();
  if (!Recognition) {
    onError?.('unsupported');
    return { stop: () => {} };
  }

  const recognition = new Recognition();
  recognition.lang = resolveSpeechLocale(lang);
  recognition.interimResults = false;
  recognition.continuous = false;
  recognition.maxAlternatives = 1;

  recognition.onresult = (event) => {
    const transcript = event?.results?.[0]?.[0]?.transcript || '';
    if (transcript.trim()) {
      onResult?.(transcript.trim());
    }
  };

  recognition.onerror = (event) => {
    onError?.(event?.error || 'speech-error');
  };

  recognition.onend = () => {
    onEnd?.();
  };

  recognition.start();

  return {
    stop: () => {
      try {
        recognition.stop();
      } catch {
        // Ignore stop errors if already ended
      }
    },
  };
}

export function stopSpeaking() {
  if (!isSpeechSynthesisSupported()) return;
  try {
    window.speechSynthesis.cancel();
  } catch {
    // Ignore synthesis cancel errors in restricted environments
  }
}

export function speakText({ text, lang = 'en', onStart, onEnd, onError } = {}) {
  if (!isSpeechSynthesisSupported() || !text) {
    onError?.('unsupported');
    return false;
  }

  try {
    window.speechSynthesis.cancel();
    const utterance = new window.SpeechSynthesisUtterance(text);
    const targetLocale = resolveSpeechLocale(lang);
    utterance.lang = targetLocale;

    const voices =
      typeof window.speechSynthesis.getVoices === 'function'
        ? window.speechSynthesis.getVoices()
        : [];
    const short = (lang || 'en').slice(0, 2).toLowerCase();
    const matchingVoice =
      voices.find((v) => v?.lang?.toLowerCase() === targetLocale.toLowerCase()) ||
      voices.find((v) => v?.lang?.toLowerCase().startsWith(short));
    if (matchingVoice) {
      utterance.voice = matchingVoice;
    }

    utterance.onstart = () => onStart?.();
    utterance.onend = () => onEnd?.();
    utterance.onerror = (e) => onError?.(e?.error || 'synthesis-error');

    window.speechSynthesis.speak(utterance);
    return true;
  } catch {
    onError?.('synthesis-error');
    return false;
  }
}
