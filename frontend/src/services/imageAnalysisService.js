import api from './api';

export const imageAnalysisService = {
  warmup: async () => {
    const response = await api.post('/ai/warmup');
    return response.data;
  },

  getCrops: async () => {
    const response = await api.get('/crop-image/crops');
    return response.data;
  },

  analyzeImage: async (file, { gradcam = true, crop = '' } = {}) => {
    const formData = new FormData();
    formData.append('file', file);

    const params = new URLSearchParams({ gradcam: String(gradcam) });
    if (crop) {
      params.set('crop', crop);
    }

    const response = await api.post(`/crop-image/analyze?${params.toString()}`, formData, {
      headers: {
        'Content-Type': 'multipart/form-data',
      },
    });
    return response.data;
  },

  submitFeedback: async (analysisId, payload) => {
    const response = await api.post(`/crop-image/${analysisId}/feedback`, payload);
    return response.data;
  },

  getHistory: async (params = {}) => {
    const cleanParams = Object.fromEntries(
      Object.entries(params).filter(([, value]) => value !== '' && value !== null && value !== undefined)
    );
    const response = await api.get('/crop-image/history', { params: cleanParams });
    return response.data;
  },

  getHistorySummary: async (params = {}) => {
    const cleanParams = Object.fromEntries(
      Object.entries(params).filter(([, value]) => value !== '' && value !== null && value !== undefined)
    );
    const response = await api.get('/crop-image/history/summary', { params: cleanParams });
    return response.data;
  },

  downloadReport: async (id) => {
    const response = await api.get(`/crop-image/${id}/report`, {
      responseType: 'blob',
    });
    const blobUrl = window.URL.createObjectURL(new Blob([response.data], { type: 'application/pdf' }));
    const link = document.createElement('a');
    link.href = blobUrl;
    link.setAttribute('download', `agrinexus-analysis-${id}.pdf`);
    document.body.appendChild(link);
    link.click();
    link.remove();
    window.URL.revokeObjectURL(blobUrl);
  },
};

