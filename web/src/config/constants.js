export const API_BASE_URL = import.meta.env.VITE_API_URL || 'https://medassisstai-api.welcos.in/api/v1';

export const LANGUAGES = [
  { code: 'auto', name: 'Auto-detect' },
  { code: 'en', name: 'English' },
  { code: 'hi', name: 'हिन्दी' },
  { code: 'te', name: 'తెలుగు' },
  { code: 'es', name: 'Español' },
  { code: 'fr', name: 'Français' },
  { code: 'de', name: 'Deutsch' },
];

export const URGENCY_LEVELS = {
  LOW: 'low',
  MEDIUM: 'medium',
  HIGH: 'high',
  EMERGENCY: 'emergency',
};

export const STORAGE_KEYS = {
  ACCESS_TOKEN: 'medassist_access_token',
  USER_PROFILE: 'medassist_user_profile',
  THEME: 'medassist_theme',
};
