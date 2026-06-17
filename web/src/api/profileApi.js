import { api } from '../lib/api';

export const profileApi = {
  getProfile: async () => {
    const response = await api.get('/users/me');
    return response.data;
  },

  updateProfile: async (userData) => {
    const response = await api.put('/users/me', userData);
    return response.data;
  },

  updateHealthProfile: async (healthData) => {
    const response = await api.put('/users/me/health-profile', {
      height_cm: healthData.height_cm,
      weight_kg: healthData.weight_kg,
      blood_group: healthData.blood_group,
      allergies: healthData.allergies || [],
      chronic_conditions: healthData.chronic_conditions || [],
      current_medications: healthData.current_medications || [],
      family_history: healthData.family_history || {},
    });
    return response.data;
  },
};
