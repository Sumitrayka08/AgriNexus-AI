import api from './api';

export const imageAnalysisService = {
  analyzeImage: async (file, { gradcam = true } = {}) => {
    const formData = new FormData();
    formData.append('file', file);

    const response = await api.post(`/crop-image/analyze?gradcam=${gradcam}`, formData, {
      headers: {
        'Content-Type': 'multipart/form-data',
      },
    });
    return response.data;
  },

  getHistory: async (params = {}) => {
    const response = await api.get('/crop-image/history', { params });
    return response.data;
  }
};

