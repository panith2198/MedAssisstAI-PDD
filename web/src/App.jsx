import React from 'react';
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import { QueryClientProvider } from '@tanstack/react-query';
import { queryClient } from './config/queryClient';
import { ROUTES } from './config/routes';
import { Toaster } from './components/ui/sonner';

// Layouts
import AppLayout from './components/layout/AppLayout';
import AuthLayout from './components/layout/AuthLayout';
import ProtectedRoute from './components/layout/ProtectedRoute';
import PublicRoute from './components/layout/PublicRoute';

// Pages
import LandingPage from './pages/landing/LandingPage';
import LoginPage from './pages/auth/LoginPage';
import RegisterPage from './pages/auth/RegisterPage';
import ForgotPasswordPage from './pages/auth/ForgotPasswordPage';
import OtpVerifyPage from './pages/auth/OtpVerifyPage';
import DashboardPage from './pages/dashboard/DashboardPage';
import SymptomInputPage from './pages/symptom/SymptomInputPage';
import SymptomResultPage from './pages/symptom/SymptomResultPage';
import LabUploadPage from './pages/lab/LabUploadPage';
import LabResultPage from './pages/lab/LabResultPage';
import ChatPage from './pages/chat/ChatPage';
import HistoryPage from './pages/history/HistoryPage';
import DietLogsPage from './pages/diet/DietLogsPage';
import MetricLogsPage from './pages/metrics/MetricLogsPage';
import ProfilePage from './pages/profile/ProfilePage';
import SettingsPage from './pages/settings/SettingsPage';
import MedicationRemindersPage from './pages/medication/MedicationRemindersPage';

const routerBasename = import.meta.env.BASE_URL === '/'
  ? undefined
  : import.meta.env.BASE_URL.replace(/\/$/, '');

export default function App() {
  return (
    <QueryClientProvider client={queryClient}>
      <BrowserRouter basename={routerBasename}>
        <Routes>
          {/* Public Landing */}
          <Route path={ROUTES.LANDING} element={<LandingPage />} />

          {/* Authentication Routes (Public Only) */}
          <Route element={<PublicRoute />}>
            <Route element={<AuthLayout />}>
              <Route path={ROUTES.LOGIN} element={<LoginPage />} />
              <Route path={ROUTES.REGISTER} element={<RegisterPage />} />
              <Route path={ROUTES.FORGOT_PASSWORD} element={<ForgotPasswordPage />} />
              <Route path={ROUTES.OTP_VERIFY} element={<OtpVerifyPage />} />
            </Route>
          </Route>

          {/* Protected Panel Layout (Authenticated Only) */}
          <Route element={<ProtectedRoute />}>
            <Route element={<AppLayout />}>
              <Route path={ROUTES.DASHBOARD} element={<DashboardPage />} />
              <Route path={ROUTES.SYMPTOMS_INPUT} element={<SymptomInputPage />} />
              <Route path={ROUTES.SYMPTOMS_RESULT} element={<SymptomResultPage />} />
              <Route path={ROUTES.LAB_UPLOAD} element={<LabUploadPage />} />
              <Route path={ROUTES.LAB_RESULT} element={<LabResultPage />} />
              <Route path={ROUTES.CHAT} element={<ChatPage />} />
              <Route path={ROUTES.HISTORY} element={<HistoryPage />} />
              <Route path={ROUTES.DIET_LOGS} element={<DietLogsPage />} />
              <Route path={ROUTES.METRIC_LOGS} element={<MetricLogsPage />} />
              <Route path={ROUTES.PROFILE} element={<ProfilePage />} />
              <Route path={ROUTES.SETTINGS} element={<SettingsPage />} />
              <Route path={ROUTES.MEDICATIONS} element={<MedicationRemindersPage />} />
            </Route>
          </Route>

          {/* Catch-all redirect */}
          <Route path="*" element={<Navigate to={ROUTES.LANDING} replace />} />
        </Routes>
      </BrowserRouter>
      <Toaster />
    </QueryClientProvider>
  );
}
