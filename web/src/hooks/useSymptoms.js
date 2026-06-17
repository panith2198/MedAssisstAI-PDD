import { useMutation, useQuery } from '@tanstack/react-query';
import { symptomApi } from '../api/symptomApi';
import { useSymptomStore } from '../store/symptomStore';
import { queryClient } from '../config/queryClient';

export const useSymptoms = () => {
  const setCurrentResult = useSymptomStore((state) => state.setCurrentResult);
  const setHistory = useSymptomStore((state) => state.setHistory);

  const analyzeMutation = useMutation({
    mutationFn: symptomApi.analyze,
    onSuccess: (data) => {
      setCurrentResult(data);
      queryClient.invalidateQueries({ queryKey: ['symptomHistory'] });
    },
  });

  const useHistoryQuery = (params = {}) => {
    const paramsString = JSON.stringify(params);
    return useQuery({
      queryKey: ['symptomHistory', paramsString],
      queryFn: async () => {
        const data = await symptomApi.getHistory(params);
        setHistory(data.items || []);
        return data;
      },
    });
  };

  const useDetailsQuery = (checkId) => {
    return useQuery({
      queryKey: ['symptomDetails', checkId],
      queryFn: async () => {
        const data = await symptomApi.getDetails(checkId);
        setCurrentResult(data);
        return data;
      },
      enabled: !!checkId,
    });
  };

  const deleteMutation = useMutation({
    mutationFn: symptomApi.delete,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['symptomHistory'] });
    },
  });

  return {
    analyze: analyzeMutation.mutateAsync,
    isAnalyzing: analyzeMutation.isPending,
    analyzeError: analyzeMutation.error,
    useHistoryQuery,
    useDetailsQuery,
    deleteSymptom: deleteMutation.mutateAsync,
    isDeletingSymptom: deleteMutation.isPending,
  };
};

