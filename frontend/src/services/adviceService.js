import api from './api';

export const adviceService = {
  getSprayWindow: async ({ farmId, crop, lang } = {}) => {
    const params = {};
    if (farmId) params.farmId = farmId;
    if (crop) params.crop = crop;
    if (lang) params.lang = lang;
    const response = await api.get('/advice/spray-window', { params });
    return response.data;
  },
};
