import { useMutation, useQuery } from '@tanstack/react-query';
import { historyApi } from '../api/historyApi';
import { queryClient } from '../config/queryClient';
import { useUiStore } from '../store/uiStore';

export const useHistory = () => {
  const setNotifications = useUiStore((state) => state.setNotifications);
  const showToast = useUiStore((state) => state.showToast);

  // Medications
  const medicationsQuery = useQuery({
    queryKey: ['medications'],
    queryFn: historyApi.getMedications,
  });

  const createMedicationMutation = useMutation({
    mutationFn: historyApi.createMedication,
    onSuccess: (data) => {
      queryClient.invalidateQueries({ queryKey: ['medications'] });
      queryClient.invalidateQueries({ queryKey: ['notifications'] });
      showToast(`Scheduled reminder for ${data.medication_name}!`, 'success');
    },
    onError: (error) => {
      showToast(error.response?.data?.message || error.message || 'Failed to schedule reminder', 'error');
    },
  });

  const toggleMedicationMutation = useMutation({
    mutationFn: historyApi.toggleMedication,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['medications'] });
    },
  });

  // Diet Logs
  const dietLogsQuery = useQuery({
    queryKey: ['dietLogs'],
    queryFn: historyApi.getDietLogs,
  });

  const createDietLogMutation = useMutation({
    mutationFn: historyApi.createDietLog,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['dietLogs'] });
      queryClient.invalidateQueries({ queryKey: ['notifications'] });
      showToast('Diet tracker updated successfully', 'success');
    },
    onError: (error) => {
      showToast(error.response?.data?.message || error.message || 'Failed to update diet tracker', 'error');
    },
  });

  const dietSuggestionsQuery = useQuery({
    queryKey: ['dietSuggestions'],
    queryFn: historyApi.getDietSuggestions,
  });

  // Health Metrics
  const healthMetricsQuery = useQuery({
    queryKey: ['healthMetrics'],
    queryFn: historyApi.getHealthMetrics,
  });

  const createHealthMetricMutation = useMutation({
    mutationFn: historyApi.createHealthMetric,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['healthMetrics'] });
      queryClient.invalidateQueries({ queryKey: ['notifications'] });
      showToast('Health metrics updated', 'success');
    },
    onError: (error) => {
      showToast(error.response?.data?.message || error.message || 'Failed to update health metrics', 'error');
    },
  });
  // Notifications
  const notificationsQuery = useQuery({
    queryKey: ['notifications'],
    queryFn: async () => {
      const data = await historyApi.getNotifications();
      setNotifications(data || []);
      return data;
    },
    refetchInterval: 10000, // Poll notifications every 10 seconds
  });

  const markNotificationsReadMutation = useMutation({
    mutationFn: historyApi.markNotificationsRead,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['notifications'] });
    },
  });

  return {
    // Medications
    medications: medicationsQuery.data || [],
    isLoadingMedications: medicationsQuery.isLoading,
    createMedication: createMedicationMutation.mutateAsync,
    isCreatingMedication: createMedicationMutation.isPending,
    toggleMedication: toggleMedicationMutation.mutateAsync,
    
    // Diet
    dietLogs: dietLogsQuery.data || [],
    isLoadingDiet: dietLogsQuery.isLoading,
    createDietLog: createDietLogMutation.mutateAsync,
    isCreatingDietLog: createDietLogMutation.isPending,
    dietSuggestions: dietSuggestionsQuery.data || { recommended_foods: [], avoid_foods: [], advice: '' },
    isLoadingSuggestions: dietSuggestionsQuery.isLoading,

    // Metrics
    healthMetrics: healthMetricsQuery.data || [],
    isLoadingMetrics: healthMetricsQuery.isLoading,
    createHealthMetric: createHealthMetricMutation.mutateAsync,
    isCreatingMetric: createHealthMetricMutation.isPending,

    // Notifications
    notifications: notificationsQuery.data || [],
    isLoadingNotifications: notificationsQuery.isLoading,
    markNotificationsRead: markNotificationsReadMutation.mutateAsync,
  };
};
