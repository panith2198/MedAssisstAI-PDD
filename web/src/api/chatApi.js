import { api } from '../lib/api';

export const chatApi = {
  createConversation: async (payload) => {
    const response = await api.post('/chat/conversations', {
      context_type: payload.context_type || 'general',
      reference_id: payload.reference_id,
      title: payload.title,
    });
    return response.data;
  },

  getConversations: async () => {
    const response = await api.get('/chat/conversations');
    return response.data;
  },

  getMessages: async (convId) => {
    const response = await api.get(`/chat/conversations/${convId}/messages`);
    return response.data;
  },

  sendMessage: async (convId, payload) => {
    const response = await api.post(`/chat/conversations/${convId}/messages`, {
      content: payload.content,
      language: payload.language || 'en',
    });
    return response.data;
  },

  deleteConversation: async (convId) => {
    const response = await api.delete(`/chat/conversations/${convId}`);
    return response.data;
  },

  clearMessages: async (convId) => {
    const response = await api.delete(`/chat/conversations/${convId}/messages`);
    return response.data;
  },
};
