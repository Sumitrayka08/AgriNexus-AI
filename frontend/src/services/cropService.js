import api from './api';

export const cropService = {
  getCrops: async (params = {}) => {
    const response = await api.get('/crops', { params });
    return response.data;
  },

  getCropsByFarm: async (farmId, params = {}) => {
    const response = await api.get(`/crops/farm/${farmId}`, { params });
    return response.data;
  },

  getCropById: async (id) => {
    const response = await api.get(`/crops/${id}`);
    return response.data;
  },

  addCrop: async (cropData, farmId) => {
    const response = await api.post(`/crops${farmId ? `?farmId=${farmId}` : ''}`, cropData);
    return response.data;
  },

  updateCrop: async (id, cropData) => {
    const response = await api.put(`/crops/${id}`, cropData);
    return response.data;
  },

  deleteCrop: async (id) => {
    const response = await api.delete(`/crops/${id}`);
    return response.data;
  }
};

