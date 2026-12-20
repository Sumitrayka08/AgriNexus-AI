import api from './api';

export const alertService = {
  getAlerts: async ({ lang, includeDismissed = false } = {}) => {
    const params = { includeDismissed };
    if (lang) params.lang = lang;
    const response = await api.get('/alerts', { params });
    return response.data;
  },

  dismissAlert: async (alertKey) => {
    const response = await api.post('/alerts/dismiss', { alertKey });
    return response.data;
  },

  getDailyBrief: async ({ farmId, lang } = {}) => {
    const params = {};
    if (farmId) params.farmId = farmId;
    if (lang) params.lang = lang;
    const response = await api.get('/brief/today', { params });
    return response.data;
  },
};
