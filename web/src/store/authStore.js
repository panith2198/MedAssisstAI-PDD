import { create } from 'zustand';
import { STORAGE_KEYS } from '../config/constants';
import { clearAuthSession, getUserProfile, setAccessToken, setUserProfile } from '../lib/auth';

export const useAuthStore = create((set, get) => ({
  user: getUserProfile(),
  token: localStorage.getItem(STORAGE_KEYS.ACCESS_TOKEN) || null,
  isAuthenticated: !!localStorage.getItem(STORAGE_KEYS.ACCESS_TOKEN),
  isLoading: false,
  error: null,

  setLoading: (isLoading) => set({ isLoading }),
  setError: (error) => set({ error }),

  login: (user, token) => {
    setAccessToken(token);
    setUserProfile(user);
    set({
      user,
      token,
      isAuthenticated: true,
      error: null,
    });
  },

  logout: () => {
    clearAuthSession();
    set({
      user: null,
      token: null,
      isAuthenticated: false,
      error: null,
    });
  },

  updateProfile: (updatedFields) => {
    const currentUser = get().user || {};
    const updatedUser = { ...currentUser, ...updatedFields };
    setUserProfile(updatedUser);
    set({ user: updatedUser });
  },
  
  updateHealthProfile: (healthProfile) => {
    const currentUser = get().user || {};
    const updatedUser = { 
      ...currentUser, 
      health_profile: {
        ...(currentUser.health_profile || {}),
        ...healthProfile
      }
    };
    setUserProfile(updatedUser);
    set({ user: updatedUser });
  }
}));

// Listen to custom expired event and trigger logout
window.addEventListener('auth-session-expired', () => {
  useAuthStore.getState().logout();
});
