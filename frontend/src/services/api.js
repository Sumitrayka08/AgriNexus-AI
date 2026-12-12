
import axios from 'axios';

const resolvedBaseUrl =
  import.meta.env.VITE_API_BASE_URL ||
  (import.meta.env.DEV
    ? 'http://localhost:8080/api'
    : 'https://backend-s38r.onrender.com/api');

if (import.meta.env.DEV) {
  console.info('[AgriNexus] Resolved API base URL:', resolvedBaseUrl);
}

const api = axios.create({
  baseURL: resolvedBaseUrl,
  headers: {
    'Content-Type': 'application/json',
  },
});

// Attach Bearer Token and active language preference
api.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('agrinexus_token');
    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    const lang = localStorage.getItem('agrinexus_lang') || 'en';
    config.headers['Accept-Language'] = lang;
    return config;
  },
  (error) => Promise.reject(error)
);

// Handle session expiration and errors
api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response && error.response.status === 401) {
      localStorage.removeItem('agrinexus_token');
      localStorage.removeItem('agrinexus_user');

      if (window.location.pathname !== '/login') {
        window.location.href = '/login';
      }
    }

    return Promise.reject(error);
  }
);

export default api;

