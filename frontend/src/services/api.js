import axios from 'axios';

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || '/api';

const api = axios.create({
  baseURL: API_BASE_URL,
});

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('arogyadesk_token');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401 && !error.config?.url?.includes('/auth/login')) {
      localStorage.removeItem('arogyadesk_token');
      localStorage.removeItem('arogyadesk_user');
      if (window.location.pathname !== '/login') {
        window.location.href = '/login';
      }
    }
    return Promise.reject(error);
  }
);

export const healthApi = {
  check: () => api.get('/health').then((r) => r.data),
};

export const authApi = {
  login: (data) => api.post('/auth/login', data).then((r) => r.data),
  register: (data) => api.post('/auth/register', data).then((r) => r.data),
  logout: () => api.post('/auth/logout').then((r) => r.data),
  me: () => api.get('/auth/me').then((r) => r.data),
};

export const patientApi = {
  list: (q = '') => api.get('/patients', { params: q ? { q } : {} }).then((r) => r.data),
  get: (id) => api.get(`/patients/${id}`).then((r) => r.data),
  create: (data) => api.post('/patients', data).then((r) => r.data),
  update: (id, data) => api.put(`/patients/${id}`, data).then((r) => r.data),
};

export const appointmentApi = {
  list: (date = '') => api.get('/appointments', { params: date ? { date } : {} }).then((r) => r.data),
  create: (data) => api.post('/appointments', data).then((r) => r.data),
  update: (id, data) => api.put(`/appointments/${id}`, data).then((r) => r.data),
  updateStatus: (id, status, notes = '') =>
    api.patch(`/appointments/${id}/status`, { status, notes }).then((r) => r.data),
  cancel: (id) => api.delete(`/appointments/${id}`).then((r) => r.data),
};

export const reportApi = {
  upload: (files, reportCategory, reportDate, patientId, onUploadProgress) => {
    const formData = new FormData();
    files.forEach((f) => formData.append('files', f));
    if (reportCategory) formData.append('reportCategory', reportCategory);
    if (reportDate) formData.append('reportDate', reportDate);
    if (patientId) formData.append('patientId', patientId);
    return api
      .post('/reports/upload', formData, {
        headers: { 'Content-Type': 'multipart/form-data' },
        onUploadProgress,
      })
      .then((r) => r.data);
  },
  list: (patientId) => api.get('/reports', { params: patientId ? { patientId } : {} }).then((r) => r.data),
  get: (id) => api.get(`/reports/${id}`).then((r) => r.data),
  extract: (id) => api.post(`/reports/${id}/extract`).then((r) => r.data),
  analyzeSingle: (id) => api.post(`/reports/${id}/analyze`).then((r) => r.data),
  analyzeMultiple: (reportIds) => api.post('/reports/analyze-multiple', { reportIds }).then((r) => r.data),
  listAnalyses: (patientId) =>
    api.get('/reports/analyses', { params: patientId ? { patientId } : {} }).then((r) => r.data),
  getAnalysis: (analysisId) => api.get(`/reports/analyses/${analysisId}`).then((r) => r.data),
  downloadOriginalBlob: (id) => api.get(`/reports/${id}/file`, { responseType: 'blob' }).then((r) => r.data),
};

export const doctorApi = {
  dashboard: () => api.get('/doctor/dashboard').then((r) => r.data),
  reviewAnalysis: (analysisId, reviewStatus, doctorRemarks) =>
    api.post(`/doctor/analyses/${analysisId}/review`, { reviewStatus, doctorRemarks }).then((r) => r.data),
};

export const chatApi = {
  send: (message, language = 'English', sessionId = 'default') =>
    api.post('/chat', { message, language, sessionId }).then((r) => r.data),
  history: (sessionId = 'default') =>
    api.get('/chat/history', { params: { sessionId } }).then((r) => r.data),
  clear: (sessionId = 'default') =>
    api.delete('/chat/history', { params: { sessionId } }).then((r) => r.data),
};

export const trendApi = {
  list: (patientId) => api.get('/trends', { params: patientId ? { patientId } : {} }).then((r) => r.data),
};

export const pdfApi = {
  generate: (analysisId) => api.post(`/pdfs/generate/${analysisId}`).then((r) => r.data),
  list: (patientId) => api.get('/pdfs', { params: patientId ? { patientId } : {} }).then((r) => r.data),
  downloadBlob: (pdfId, disposition = 'attachment') =>
    api.get(`/pdfs/${pdfId}/download`, { params: { disposition }, responseType: 'blob' }).then((r) => r.data),
};

export default api;
