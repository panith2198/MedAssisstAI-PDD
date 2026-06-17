import { api } from '../lib/api';

export const labReportApi = {
  upload: async (file) => {
    const formData = new FormData();
    formData.append('file', file);
    const response = await api.post('/lab-reports/upload', formData, {
      headers: {
        'Content-Type': 'multipart/form-data',
      },
    });
    return response.data;
  },

  getStatus: async (reportId) => {
    const response = await api.get(`/lab-reports/${reportId}/status`);
    return response.data;
  },

  list: async () => {
    const response = await api.get('/lab-reports');
    return response.data;
  },

  getFileBlob: async (reportId) => {
    const response = await api.get(`/lab-reports/${reportId}/file`, {
      responseType: 'blob',
    });
    return response.data;
  },

  delete: async (reportId) => {
    const response = await api.delete(`/lab-reports/${reportId}`);
    return response.data;
  },
};
