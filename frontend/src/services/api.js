import axios from 'axios';

const local = import.meta.env.DEV ||
  ['localhost', '127.0.0.1', '[::1]'].includes(window.location.hostname);
const api = axios.create({
  baseURL: local ? 'http://localhost:8080/api' : (import.meta.env.VITE_API_BASE_URL || '/api'),
  headers: {
    'Content-Type': 'application/json',
  },
});

// Attach JWT token to requests if present
api.interceptors.request.use(
  (config) => {
    let token = localStorage.getItem('token');
    if (!token) {
      const storedUser = localStorage.getItem('user');
      if (storedUser) {
        try {
          const parsedUser = JSON.parse(storedUser);
          token = parsedUser?.token;
        } catch (e) {
          // ignore error
        }
      }
    }
    if (config.data instanceof FormData) {
      delete config.headers['Content-Type'];
    }
    if (token) {
      config.headers['Authorization'] = `Bearer ${token}`;
    }
    return config;
  },
  (error) => {
    return Promise.reject(error);
  }
);

// Response interceptor to handle token expiration (HTTP 401)
api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response && error.response.status === 401) {
      // Clear expired credentials from localStorage
      localStorage.removeItem('user');
      localStorage.removeItem('token');

      // Redirect to login page if token is expired and user is not already on login page
      if (typeof window !== 'undefined' && !window.location.pathname.includes('/login')) {
        window.location.href = '/login?expired=true';
      }
    }
    return Promise.reject(error);
  }
);

export default api;
