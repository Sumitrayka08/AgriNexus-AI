import i18n from 'i18next';
import { initReactI18next } from 'react-i18next';
import en from './locales/en.json';
import hi from './locales/hi.json';
import te from './locales/te.json';
import { loadFontsForLanguage } from './fonts';

export const LANG_STORAGE_KEY = 'agrinexus_lang';
export const LANG_SUGGESTION_DISMISSED_KEY = 'agrinexus_lang_prompt_dismissed';
export const SUPPORTED_LANGUAGES = [
  { code: 'en', label: 'English', shortLabel: 'EN' },
  { code: 'hi', label: 'हिन्दी', shortLabel: 'HI' },
  { code: 'te', label: 'తెలుగు', shortLabel: 'TE' },
];

const getInitialLanguage = () => {
  try {
    const saved = localStorage.getItem(LANG_STORAGE_KEY);
    if (saved && ['en', 'hi', 'te'].includes(saved)) {
      return saved;
    }
  } catch {
    // Ignore storage access errors in restricted test environments
  }
  return 'en';
};

export function detectSuggestedLanguage() {
  try {
    if (localStorage.getItem(LANG_STORAGE_KEY)) return null;
    if (localStorage.getItem(LANG_SUGGESTION_DISMISSED_KEY) === '1') return null;
    if (typeof navigator === 'undefined') return null;
    const langs = [navigator.language, ...(navigator.languages || [])].filter(Boolean);
    for (const candidate of langs) {
      const code = candidate.slice(0, 2).toLowerCase();
      if (code === 'hi' || code === 'te') {
        return code;
      }
    }
  } catch {
    return null;
  }
  return null;
}

export function dismissLanguageSuggestion() {
  try {
    localStorage.setItem(LANG_SUGGESTION_DISMISSED_KEY, '1');
  } catch {
    // Ignore storage access errors
  }
}

i18n.use(initReactI18next).init({
  resources: {
    en: { translation: en },
    hi: { translation: hi },
    te: { translation: te },
  },
  lng: getInitialLanguage(),
  fallbackLng: 'en',
  interpolation: {
    escapeValue: false,
  },
});

loadFontsForLanguage(i18n.language);

i18n.on('languageChanged', (lng) => {
  try {
    localStorage.setItem(LANG_STORAGE_KEY, lng);
  } catch {
    // Ignore storage access errors
  }
  loadFontsForLanguage(lng);
});

export default i18n;
