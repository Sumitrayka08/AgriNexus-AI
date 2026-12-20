import api from './api';

export const voiceService = {
  getCapabilities: async () => {
    const response = await api.get('/voice/capabilities');
    return response.data;
  },

  query: async ({ text, lang, farmId } = {}) => {
    const response = await api.post('/voice/query', {
      text,
      lang,
      farmId: farmId || null,
    });
    return response.data;
  },

  asr: async ({ audioBase64, lang } = {}) => {
    const response = await api.post('/voice/asr', { audioBase64, lang });
    return response.data;
  },

  translate: async ({ text, sourceLang, targetLang } = {}) => {
    const response = await api.post('/voice/translate', { text, sourceLang, targetLang });
    return response.data;
  },

  tts: async ({ text, lang, gender = 'female' } = {}) => {
    const response = await api.post('/voice/tts', { text, lang, gender });
    return response.data;
  },
};
