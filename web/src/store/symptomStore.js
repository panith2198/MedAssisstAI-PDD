import { create } from 'zustand';

export const useSymptomStore = create((set) => ({
  history: [],
  currentResult: null,
  inputText: '',
  language: 'en',
  isLoading: false,

  setHistory: (history) => set({ history }),
  setCurrentResult: (currentResult) => set({ currentResult }),
  setInputText: (inputText) => set({ inputText }),
  setLanguage: (language) => set({ language }),
  setLoading: (isLoading) => set({ isLoading }),
  
  clearCurrentResult: () => set({ currentResult: null }),
  resetStore: () => set({ history: [], currentResult: null, inputText: '', language: 'en', isLoading: false }),
}));
