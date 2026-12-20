import api from './api';

export async function computeFileSha256(file) {
  if (!file || typeof crypto === 'undefined' || !crypto.subtle) {
    return '';
  }
  const buffer = typeof file.arrayBuffer === 'function'
    ? await file.arrayBuffer()
    : await new Response(file).arrayBuffer();
  const digest = await crypto.subtle.digest('SHA-256', buffer);
  return Array.from(new Uint8Array(digest))
    .map((b) => b.toString(16).padStart(2, '0'))
    .join('');
}

export const lossReportService = {
  createDraft: async (payload) => {
    const response = await api.post('/loss-reports', payload);
    return response.data;
  },

  uploadPhoto: async (reportId, { file, clientSha256, latitude, longitude, capturedAtClientIso }) => {
    const formData = new FormData();
    formData.append('file', file);
    if (clientSha256) formData.append('clientSha256', clientSha256);
    if (latitude != null) formData.append('latitude', String(latitude));
    if (longitude != null) formData.append('longitude', String(longitude));
    if (capturedAtClientIso) formData.append('capturedAtClientIso', capturedAtClientIso);

    const response = await api.post(`/loss-reports/${reportId}/photos`, formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    });
    return response.data;
  },

  finalizeReport: async (reportId) => {
    const response = await api.post(`/loss-reports/${reportId}/finalize`);
    return response.data;
  },

  listReports: async ({ page = 0, size = 10 } = {}) => {
    const response = await api.get('/loss-reports', { params: { page, size } });
    return response.data;
  },

  getReport: async (reportId) => {
    const response = await api.get(`/loss-reports/${reportId}`);
    return response.data;
  },

  downloadPdf: async (reportId, publicReportId) => {
    const response = await api.get(`/loss-reports/${reportId}/pdf`, { responseType: 'blob' });
    const url = window.URL.createObjectURL(new Blob([response.data], { type: 'application/pdf' }));
    const link = document.createElement('a');
    link.href = url;
    link.setAttribute('download', `${publicReportId || `loss-${reportId}`}-evidence.pdf`);
    document.body.appendChild(link);
    link.click();
    link.remove();
    window.URL.revokeObjectURL(url);
  },

  verifyPublicReport: async (publicReportId) => {
    const response = await api.get(`/public/verify/${encodeURIComponent(publicReportId)}`);
    return response.data;
  },
};
