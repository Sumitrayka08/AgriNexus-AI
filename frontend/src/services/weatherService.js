import api from './api';

export const weatherService = {
  getFarmWeather: async (farmId) => {
    const response = await api.get('/weather', { params: { farmId } });
    return response.data;
  },
};
