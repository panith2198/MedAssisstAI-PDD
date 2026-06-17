import { api } from '../lib/api';

export const historyApi = {
  // Medications reminders
  getMedications: async () => {
    const response = await api.get('/diet-med/medications');
    return response.data;
  },

  createMedication: async (payload) => {
    const response = await api.post('/diet-med/medications', {
      medication_name: payload.medication_name,
      dosage: payload.dosage,
      frequency: payload.frequency,
      reminder_time: payload.reminder_time,
      end_date: payload.end_date || null,
    });
    return response.data;
  },

  toggleMedication: async (medUuid) => {
    const response = await api.put(`/diet-med/medications/${medUuid}/toggle`);
    return response.data;
  },

  // Diet Logs
  getDietLogs: async () => {
    const response = await api.get('/diet-med/diet/logs');
    return response.data;
  },

  createDietLog: async (payload) => {
    const response = await api.post('/diet-med/diet/logs', {
      meal_type: payload.meal_type || 'Water',
      food_name: payload.food_name,
      calories: Number(payload.calories || 0),
      water_ml: Number(payload.water_ml || 0),
    });
    return response.data;
  },

  getDietSuggestions: async () => {
    const response = await api.get('/diet-med/diet/suggestions');
    return response.data;
  },

  // Health Metrics Analytics
  getHealthMetrics: async () => {
    const response = await api.get('/diet-med/analytics/metrics');
    return response.data;
  },

  createHealthMetric: async (payload) => {
    const response = await api.post('/diet-med/analytics/metrics', {
      metric_name: payload.metric_name,
      metric_value: Number(payload.metric_value),
    });
    return response.data;
  },

  // Notifications alerts
  getNotifications: async () => {
    const response = await api.get('/diet-med/notifications');
    return response.data;
  },

  markNotificationsRead: async () => {
    const response = await api.put('/diet-med/notifications/read');
    return response.data;
  },
};
