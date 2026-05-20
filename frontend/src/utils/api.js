import axios from 'axios';

const BASE_URL = process.env.REACT_APP_API_URL || 'http://localhost:8080/api';

const api = axios.create({
  baseURL: BASE_URL,
  timeout: 15000,
  headers: { 'Content-Type': 'application/json' },
});

// Response interceptor for unified error handling
api.interceptors.response.use(
  (res) => res.data,
  (err) => {
    const message = err.response?.data?.message || err.message || 'Unknown error';
    return Promise.reject(new Error(message));
  }
);

// ── Jobs ────────────────────────────────────────────────────────────────────
export const jobsApi = {
  getAll:     ()         => api.get('/jobs'),
  getById:    (id)       => api.get(`/jobs/${id}`),
  create:     (data)     => api.post('/jobs', data),
  update:     (id, data) => api.put(`/jobs/${id}`, data),
  delete:     (id)       => api.delete(`/jobs/${id}`),
  toggle:     (id)       => api.put(`/jobs/${id}/toggle`),
  trigger:    (id)       => api.post(`/jobs/${id}/trigger`),
  executions: (id, page=0, size=20) => api.get(`/jobs/${id}/executions?page=${page}&size=${size}`),
};

// ── Executions ───────────────────────────────────────────────────────────────
export const executionsApi = {
  getAll: (page=0, size=50) => api.get(`/executions?page=${page}&size=${size}`),
};

// ── Workers ──────────────────────────────────────────────────────────────────
export const workersApi = {
  getAll: () => api.get('/workers'),
};

// ── Dashboard ─────────────────────────────────────────────────────────────────
export const dashboardApi = {
  getStats: () => api.get('/dashboard/stats'),
};

export default api;
