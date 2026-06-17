import { api } from '../lib/api';

export const symptomApi = {
  analyze: async (payload) => {
    const response = await api.post('/symptoms/analyze', {
      text: payload.text,
      language: payload.language || 'en',
      include_history: payload.include_history ?? true,
      urgency_check: payload.urgency_check ?? true,
    });
    return response.data;
  },

  getHistory: async (params = {}) => {
    const response = await api.get('/symptoms/history', { params });
    return response.data;
  },

  getDetails: async (checkId) => {
    const response = await api.get(`/symptoms/${checkId}`);
    return response.data;
  },

  delete: async (checkId) => {
    const response = await api.delete(`/symptoms/${checkId}`);
    return response.data;
  },
};

