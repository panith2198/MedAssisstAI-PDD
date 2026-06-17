import { useMutation, useQuery } from '@tanstack/react-query';
import { labReportApi } from '../api/labReportApi';
import { useLabReportStore } from '../store/labReportStore';
import { queryClient } from '../config/queryClient';

export const useLabReports = () => {
  const setReports = useLabReportStore((state) => state.setReports);
  const setCurrentReport = useLabReportStore((state) => state.setCurrentReport);

  const listQuery = useQuery({
    queryKey: ['labReports'],
    queryFn: async () => {
      const data = await labReportApi.list();
      setReports(data.items || []);
      return data;
    },
  });

  const uploadMutation = useMutation({
    mutationFn: labReportApi.upload,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['labReports'] });
    },
  });

  const useStatusQuery = (reportId, options = {}) => {
    return useQuery({
      queryKey: ['labReportStatus', reportId],
      queryFn: async () => {
        const data = await labReportApi.getStatus(reportId);
        setCurrentReport(data);
        return data;
      },
      enabled: !!reportId,
      // Refetch every 3 seconds if status is "processing"
      refetchInterval: (query) => {
        const data = query.state.data;
        if (data && data.status === 'processing') {
          return 3000;
        }
        return false;
      },
      ...options,
    });
  };

  const deleteMutation = useMutation({
    mutationFn: labReportApi.delete,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['labReports'] });
    },
  });

  return {
    reports: listQuery.data?.items || [],
    isLoadingReports: listQuery.isLoading,
    refetchReports: listQuery.refetch,
    
    upload: uploadMutation.mutateAsync,
    isUploading: uploadMutation.isPending,
    uploadError: uploadMutation.error,

    useStatusQuery,

    getFileBlob: labReportApi.getFileBlob,

    deleteReport: deleteMutation.mutateAsync,
    isDeleting: deleteMutation.isPending,
  };
};
