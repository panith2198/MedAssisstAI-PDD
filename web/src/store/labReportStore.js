import { create } from 'zustand';

export const useLabReportStore = create((set) => ({
  reports: [],
  currentReport: null,
  isPolling: false,
  isLoading: false,

  setReports: (reports) => set({ reports }),
  setCurrentReport: (currentReport) => set({ currentReport }),
  setIsPolling: (isPolling) => set({ isPolling }),
  setLoading: (isLoading) => set({ isLoading }),
  
  clearCurrentReport: () => set({ currentReport: null }),
  resetStore: () => set({ reports: [], currentReport: null, isPolling: false, isLoading: false }),
}));
