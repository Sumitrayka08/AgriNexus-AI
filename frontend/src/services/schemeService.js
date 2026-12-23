import api from './api';

export const schemeService = {
  getMatchedSchemes: async (lang) => {
    const response = await api.get('/schemes/matched', { params: lang ? { lang } : {} });
    return response.data;
  },

  getAllSchemes: async () => {
    const response = await api.get('/schemes');
    return response.data;
  },

  getMspPrices: async () => {
    const response = await api.get('/msp');
    return response.data;
  },

  adminListSchemes: async () => {
    const response = await api.get('/admin/schemes');
    return response.data;
  },

  adminSaveScheme: async (schemeData, id = null) => {
    if (id) {
      const response = await api.put(`/admin/schemes/${id}`, schemeData);
      return response.data;
    }
    const response = await api.post('/admin/schemes', schemeData);
    return response.data;
  },

  adminDeleteScheme: async (id) => {
    const response = await api.delete(`/admin/schemes/${id}`);
    return response.data;
  },

  adminImportSchemesCsv: async (csv) => {
    const response = await api.post('/admin/schemes/import-csv', { csv });
    return response.data;
  },

  adminImportDrafts: async () => {
    const response = await api.post('/admin/schemes/import-drafts');
    return response.data;
  },

  adminVerifyActivateScheme: async (id, payload) => {
    const response = await api.post(`/admin/schemes/${id}/verify-activate`, payload);
    return response.data;
  },

  adminListMsp: async () => {
    const response = await api.get('/admin/msp');
    return response.data;
  },

  adminAddMsp: async (mspData) => {
    const response = await api.post('/admin/msp', mspData);
    return response.data;
  },

  adminDeleteMsp: async (id) => {
    const response = await api.delete(`/admin/msp/${id}`);
    return response.data;
  },
};
