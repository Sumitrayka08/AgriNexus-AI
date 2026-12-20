import api from './api';

export const equipmentService = {
  search: async ({ district, type, date, lat, lng } = {}) => {
    const params = {};
    if (district) params.district = district;
    if (type) params.type = type;
    if (date) params.date = date;
    if (lat != null) params.lat = lat;
    if (lng != null) params.lng = lng;
    const response = await api.get('/equipment', { params });
    return response.data;
  },

  mine: async () => {
    const response = await api.get('/equipment/mine');
    return response.data;
  },

  createListing: async (payload) => {
    const response = await api.post('/equipment', payload);
    return response.data;
  },

  book: async (equipmentId, payload) => {
    const response = await api.post(`/equipment/${equipmentId}/book`, payload);
    return response.data;
  },

  getMyBookings: async () => {
    const response = await api.get('/equipment/bookings');
    return response.data;
  },

  respondBooking: async (bookingId, action) => {
    const response = await api.post(`/equipment/bookings/${bookingId}/respond`, { action });
    return response.data;
  },

  rateBooking: async (bookingId, rating, note = '') => {
    const response = await api.post(`/equipment/bookings/${bookingId}/rate`, { rating, note });
    return response.data;
  },

  reportListing: async (equipmentId, reason) => {
    const response = await api.post(`/equipment/${equipmentId}/report`, { reason });
    return response.data;
  },

  searchPools: async ({ district, market, date } = {}) => {
    const params = {};
    if (district) params.district = district;
    if (market) params.market = market;
    if (date) params.date = date;
    const response = await api.get('/pools', { params });
    return response.data;
  },

  createPool: async (payload) => {
    const response = await api.post('/pools', payload);
    return response.data;
  },

  joinPool: async (poolId, weightKg) => {
    const response = await api.post(`/pools/${poolId}/join`, { weightKg });
    return response.data;
  },

  adminGetReports: async () => {
    const response = await api.get('/admin/moderation/reports');
    return response.data;
  },

  adminModerateListing: async (equipmentId, status, adminNote = '') => {
    const response = await api.post(`/admin/moderation/equipment/${equipmentId}`, { status, adminNote });
    return response.data;
  },

  adminBanUser: async (userId, reason = '') => {
    const response = await api.post(`/admin/moderation/ban/${userId}`, { reason });
    return response.data;
  },

  adminUnbanUser: async (userId) => {
    const response = await api.post(`/admin/moderation/unban/${userId}`);
    return response.data;
  },
};
