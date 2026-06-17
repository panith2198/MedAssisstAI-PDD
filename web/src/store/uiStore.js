import { create } from 'zustand';
import { toast } from 'sonner';

export const useUiStore = create((set, get) => ({
  sidebarOpen: true,
  mobileSidebarOpen: false,
  notifications: [],
  unreadCount: 0,
  toast: null, // { message, type: 'success' | 'error' | 'info' }

  toggleSidebar: () => set((state) => ({ sidebarOpen: !state.sidebarOpen })),
  setSidebarOpen: (sidebarOpen) => set({ sidebarOpen }),
  setMobileSidebarOpen: (mobileSidebarOpen) => set({ mobileSidebarOpen }),

  
  setNotifications: (notifications) => {
    const unreadCount = notifications.filter(n => !n.is_read).length;
    set({ notifications, unreadCount });
  },

  addNotification: (notification) => {
    set((state) => {
      const updated = [notification, ...state.notifications];
      return {
        notifications: updated,
        unreadCount: updated.filter(n => !n.is_read).length
      };
    });
  },

  markAllAsRead: () => set((state) => {
    const updated = state.notifications.map(n => ({ ...n, is_read: true }));
    return {
      notifications: updated,
      unreadCount: 0
    };
  }),

  showToast: (message, type = 'info') => {
    set({ toast: { message, type } });
    
    // Trigger sonner toast notifications
    if (type === 'success') {
      toast.success(message);
    } else if (type === 'error') {
      toast.error(message);
    } else if (type === 'warning') {
      toast.warning(message);
    } else {
      toast.info(message);
    }

    // Auto clear
    setTimeout(() => {
      const currentToast = get().toast;
      if (currentToast && currentToast.message === message) {
        set({ toast: null });
      }
    }, 4000);
  },

  clearToast: () => set({ toast: null }),
}));
