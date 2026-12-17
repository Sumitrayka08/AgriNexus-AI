import api from './api';

export const adminService = {
  getUsers: async (roleFilter, params = {}) => {
    const queryParams = { ...params };
    if (roleFilter) {
      queryParams.role = roleFilter;
    }
    const response = await api.get('/admin/users', { params: queryParams });
    return response.data;
  },

  updateUserRole: async (userId, newRole) => {
    const response = await api.put(`/admin/users/${userId}/role`, { role: newRole });
    return response.data;
  },

  getAnalytics: async () => {
    const response = await api.get('/admin/analytics');
    return response.data;
  },

  getModelEvaluation: async () => {
    const response = await api.get('/admin/model-evaluation');
    return response.data;
  },

  getKnowledgeDocuments: async (params = {}) => {
    const response = await api.get('/admin/knowledge', { params });
    return response.data;
  },

  addKnowledgeDocument: async (docData) => {
    const response = await api.post('/admin/knowledge', docData);
    return response.data;
  },

  deleteKnowledgeDocument: async (id) => {
    const response = await api.delete(`/admin/knowledge/${id}`);
    return response.data;
  }
};

