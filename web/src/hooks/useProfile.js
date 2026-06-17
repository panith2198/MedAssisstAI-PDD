import React, { useEffect } from 'react';
import { useMutation, useQuery } from '@tanstack/react-query';
import { profileApi } from '../api/profileApi';
import { useAuthStore } from '../store/authStore';
import { queryClient } from '../config/queryClient';
import { useUiStore } from '../store/uiStore';

export const useProfile = () => {
  const updateStoreProfile = useAuthStore((state) => state.updateProfile);
  const updateStoreHealthProfile = useAuthStore((state) => state.updateHealthProfile);
  const showToast = useUiStore((state) => state.showToast);

  const profileQuery = useQuery({
    queryKey: ['profile'],
    queryFn: profileApi.getProfile,
  });

  // Robust synchronization from query state to Zustand auth store
  useEffect(() => {
    if (profileQuery.data) {
      updateStoreProfile(profileQuery.data);
    }
  }, [profileQuery.data, updateStoreProfile]);

  const updateProfileMutation = useMutation({
    mutationFn: profileApi.updateProfile,
    onSuccess: (data) => {
      queryClient.invalidateQueries({ queryKey: ['profile'] });
      updateStoreProfile(data);
      showToast('Profile updated successfully', 'success');
    },
    onError: (error) => {
      showToast(error.response?.data?.message || error.message || 'Failed to update profile', 'error');
    },
  });

  const updateHealthProfileMutation = useMutation({
    mutationFn: profileApi.updateHealthProfile,
    onSuccess: (data) => {
      queryClient.invalidateQueries({ queryKey: ['profile'] });
      updateStoreHealthProfile(data);
      showToast('Clinical profile updated', 'success');
    },
    onError: (error) => {
      showToast(error.response?.data?.message || error.message || 'Failed to update clinical profile', 'error');
    },
  });

  return {
    profile: profileQuery.data,
    isLoadingProfile: profileQuery.isLoading,
    refetchProfile: profileQuery.refetch,

    updateProfile: updateProfileMutation.mutateAsync,
    isUpdatingProfile: updateProfileMutation.isPending,
    updateProfileError: updateProfileMutation.error,

    updateHealthProfile: updateHealthProfileMutation.mutateAsync,
    isUpdatingHealthProfile: updateHealthProfileMutation.isPending,
    updateHealthError: updateHealthProfileMutation.error,
  };
};
