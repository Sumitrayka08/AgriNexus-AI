import api from './api';

export const farmService = {
  getFarms: async (params = {}) => {
    const response = await api.get('/farms', { params });
    return response.data;
  },

  getFarmById: async (id) => {
    const response = await api.get(`/farms/${id}`);
    return response.data;
  },

  addFarm: async (farmData) => {
    const response = await api.post('/farms', farmData);
    return response.data;
  },

  updateFarm: async (id, farmData) => {
    const response = await api.put(`/farms/${id}`, farmData);
    return response.data;
  },

  deleteFarm: async (id) => {
    const response = await api.delete(`/farms/${id}`);
    return response.data;
  }
};

