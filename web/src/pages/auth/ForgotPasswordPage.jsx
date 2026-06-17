import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { authApi } from '../../api/authApi';
import { ROUTES } from '../../config/routes';
import { Input } from '../../components/ui/input';
import { Label } from '../../components/ui/label';
import { Button } from '../../components/ui/button';
import { Card, CardHeader, CardTitle, CardDescription, CardContent, CardFooter } from '../../components/ui/card';
import { InputOTP, InputOTPGroup, InputOTPSlot } from '../../components/ui/input-otp';
import { AlertCircle, CheckCircle, Mail, Sparkles, Loader2, Key, Info, ArrowLeft } from 'lucide-react';
import { motion, AnimatePresence } from 'framer-motion';

export default function ForgotPasswordPage() {
  const navigate = useNavigate();
  const [email, setEmail] = useState('');
  const [otpSent, setOtpSent] = useState(false);
  const [otp, setOtp] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  
  const [loading, setLoading] = useState(false);
  const [message, setMessage] = useState('');
  const [errorMsg, setErrorMsg] = useState('');

  const handleSendOtp = async (e) => {
    e.preventDefault();
    setErrorMsg('');
    setMessage('');
    if (!email) {
      setErrorMsg('Please enter your email.');
      return;
    }
    setLoading(true);
    try {
      const res = await authApi.forgotPassword(email);
      setMessage(res.message || 'A 6-digit verification OTP has been sent to your email.');
      setOtpSent(true);
    } catch (err) {
      setErrorMsg(err.response?.data?.detail || 'Failed to send OTP code.');
    } finally {
      setLoading(false);
    }
  };

  const handleResetPassword = async (e) => {
    e.preventDefault();
    setErrorMsg('');
    setMessage('');
    
    if (otp.length < 6) {
      setErrorMsg('Please enter the 6-digit OTP code.');
      return;
    }
    if (password.length < 8) {
      setErrorMsg('Password must be at least 8 characters long.');
      return;
    }
    if (password !== confirmPassword) {
      setErrorMsg('Passwords do not match.');
      return;
    }

    setLoading(true);
    try {
      const res = await authApi.resetPassword(email, otp, password);
      setMessage(res.message || 'Password successfully reset! Redirecting to login...');
      setTimeout(() => {
        navigate(ROUTES.LOGIN);
      }, 2000);
    } catch (err) {
      setErrorMsg(err.response?.data?.detail || 'Failed to reset password. Please check your OTP.');
    } finally {
      setLoading(false);
    }
  };

  const handleGoBack = () => {
    setOtpSent(false);
    setOtp('');
    setPassword('');
    setConfirmPassword('');
    setErrorMsg('');
    setMessage('');
  };

  return (
    <motion.div
      initial={{ opacity: 0, y: 15 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ duration: 0.35 }}
    >
      <Card className="border-border bg-card text-card-foreground shadow-2xl rounded-2xl overflow-hidden relative max-w-md w-full mx-auto">
        <div className="absolute top-0 left-0 right-0 h-1 bg-gradient-to-r from-teal-500 to-indigo-500" />
        
        {otpSent && (
          <div className="pt-6 pl-6">
            <button
              type="button"
              onClick={handleGoBack}
              className="inline-flex items-center gap-1 text-[10px] font-bold text-muted-foreground hover:text-foreground transition-colors uppercase tracking-wider bg-transparent border-0 cursor-pointer p-0"
            >
              <ArrowLeft className="w-3.5 h-3.5" /> Back to Email Entry
            </button>
          </div>
        )}

        <CardHeader className="space-y-1.5 pt-7 px-6">
          <div className="flex items-center justify-between">
            <CardTitle className="text-xl font-black tracking-tight text-foreground">
              {otpSent ? 'Reset Password' : 'Recover Password'}
            </CardTitle>
            <span className="inline-flex items-center gap-1 px-2 py-0.5 rounded-full text-[9px] font-bold bg-teal-50 dark:bg-teal-950/30 text-teal-700 dark:text-teal-400 border border-teal-200/40 dark:border-teal-900/30 w-fit select-none">
              <Sparkles className="w-3 h-3 text-teal-500 animate-pulse" />
              Credentials Portal
            </span>
          </div>
          <CardDescription className="text-xs text-muted-foreground leading-relaxed font-semibold">
            {otpSent 
              ? 'Enter the 6-digit OTP code and choose your new password.' 
              : 'Enter your email to receive a 6-digit verification OTP.'}
          </CardDescription>
        </CardHeader>

        <form onSubmit={otpSent ? handleResetPassword : handleSendOtp}>
          <CardContent className="space-y-4 px-6 pb-6 pt-1">
            <AnimatePresence mode="wait">
              {errorMsg && (
                <motion.div 
                  initial={{ opacity: 0, scale: 0.95 }}
                  animate={{ opacity: 1, scale: 1 }}
                  exit={{ opacity: 0 }}
                  className="flex items-start gap-2 p-3.5 rounded border border-red-200/50 bg-red-50/40 text-red-800 dark:border-red-950/20 dark:bg-red-950/10 dark:text-red-400 text-xs font-semibold leading-relaxed"
                >
                  <AlertCircle className="w-4 h-4 shrink-0 mt-0.5 text-red-600 dark:text-red-400" />
                  <span>{errorMsg}</span>
                </motion.div>
              )}

              {message && (
                <motion.div 
                  initial={{ opacity: 0, scale: 0.95 }}
                  animate={{ opacity: 1, scale: 1 }}
                  exit={{ opacity: 0 }}
                  className="flex items-start gap-2 p-3.5 rounded border border-emerald-200/50 bg-emerald-50/40 text-emerald-800 dark:border-emerald-950/20 dark:bg-emerald-950/10 dark:text-emerald-400 text-xs font-semibold leading-relaxed"
                >
                  <CheckCircle className="w-4 h-4 shrink-0 mt-0.5 text-emerald-600 dark:text-emerald-400" />
                  <span>{message}</span>
                </motion.div>
              )}
            </AnimatePresence>

            {!otpSent ? (
              <div className="space-y-1.5">
                <Label htmlFor="email" className="text-xs font-bold text-slate-700 dark:text-slate-300">Email Address</Label>
                <div className="relative">
                  <Mail className="absolute left-3 top-3 h-4 w-4 text-slate-400 pointer-events-none" />
                  <Input
                    id="email"
                    type="email"
                    placeholder="patient@example.com"
                    value={email}
                    onChange={(e) => setEmail(e.target.value)}
                    className="pl-9 text-xs h-10 border-border focus-visible:ring-1 focus-visible:ring-teal-500 rounded-lg"
                    disabled={loading}
                    required
                  />
                </div>
              </div>
            ) : (
              <div className="space-y-4">
                {/* Read-only email context */}
                <div className="text-xs font-semibold text-muted-foreground flex justify-between items-center bg-muted/40 p-2.5 rounded border border-border/40">
                  <span>Resetting for: <strong className="text-foreground">{email}</strong></span>
                  <button type="button" onClick={handleGoBack} className="text-[10px] text-teal-600 dark:text-teal-400 hover:underline font-black cursor-pointer bg-transparent border-0 p-0">
                    Change
                  </button>
                </div>

                {/* 6-Digit OTP slots */}
                <div className="space-y-2 flex flex-col items-center py-2">
                  <Label className="text-xs font-bold text-slate-700 dark:text-slate-300 self-start">Verification OTP</Label>
                  <InputOTP 
                    maxLength={6} 
                    value={otp} 
                    onChange={setOtp}
                    disabled={loading}
                  >
                    <InputOTPGroup className="gap-2">
                      <InputOTPSlot index={0} className="size-11 text-base font-extrabold border border-border bg-input/10 dark:bg-input/20 rounded-md" />
                      <InputOTPSlot index={1} className="size-11 text-base font-extrabold border border-border bg-input/10 dark:bg-input/20 rounded-md" />
                      <InputOTPSlot index={2} className="size-11 text-base font-extrabold border border-border bg-input/10 dark:bg-input/20 rounded-md" />
                      <InputOTPSlot index={3} className="size-11 text-base font-extrabold border border-border bg-input/10 dark:bg-input/20 rounded-md" />
                      <InputOTPSlot index={4} className="size-11 text-base font-extrabold border border-border bg-input/10 dark:bg-input/20 rounded-md" />
                      <InputOTPSlot index={5} className="size-11 text-base font-extrabold border border-border bg-input/10 dark:bg-input/20 rounded-md" />
                    </InputOTPGroup>
                  </InputOTP>
                </div>

                {/* New Password */}
                <div className="space-y-1.5">
                  <Label htmlFor="password" className="text-xs font-bold text-slate-700 dark:text-slate-300">New Password</Label>
                  <div className="relative">
                    <Key className="absolute left-3 top-3 h-4 w-4 text-slate-400 pointer-events-none" />
                    <Input
                      id="password"
                      type="password"
                      placeholder="••••••••"
                      value={password}
                      onChange={(e) => setPassword(e.target.value)}
                      className="pl-9 text-xs h-10 border-border focus-visible:ring-1 focus-visible:ring-teal-500 rounded-lg"
                      disabled={loading}
                      required
                    />
                  </div>
                </div>

                {/* Confirm Password */}
                <div className="space-y-1.5">
                  <Label htmlFor="confirmPassword" className="text-xs font-bold text-slate-700 dark:text-slate-300">Confirm New Password</Label>
                  <div className="relative">
                    <Key className="absolute left-3 top-3 h-4 w-4 text-slate-400 pointer-events-none" />
                    <Input
                      id="confirmPassword"
                      type="password"
                      placeholder="••••••••"
                      value={confirmPassword}
                      onChange={(e) => setConfirmPassword(e.target.value)}
                      className="pl-9 text-xs h-10 border-border focus-visible:ring-1 focus-visible:ring-teal-500 rounded-lg"
                      disabled={loading}
                      required
                    />
                  </div>
                </div>

                {/* Developer OTP Tip */}
                <div className="flex items-start gap-2 p-3 bg-teal-50/30 dark:bg-teal-950/10 border border-teal-200/30 dark:border-teal-900/20 text-teal-850 dark:text-teal-300 text-[10px] rounded-lg font-medium leading-relaxed select-none">
                  <Info className="w-4 h-4 text-teal-600 dark:text-teal-400 shrink-0 mt-0.5" />
                  <span>
                    <strong>Developer tip:</strong> Look at your backend console logs to copy the 6-digit confirmation code!
                  </span>
                </div>
              </div>
            )}
          </CardContent>

          <CardFooter className="flex flex-col gap-4 px-6 pb-7">
            <Button 
              type="submit" 
              className="w-full bg-teal-600 hover:bg-teal-700 text-white font-bold text-xs h-10 rounded-lg transition-all duration-200 shadow-sm hover:shadow-md" 
              disabled={loading}
            >
              {loading ? (
                <span className="flex items-center gap-1.5 justify-center">
                  <Loader2 className="w-3.5 h-3.5 animate-spin" />
                  {otpSent ? 'Resetting Password...' : 'Sending OTP...'}
                </span>
              ) : (
                otpSent ? 'Reset Password' : 'Send Recovery OTP'
              )}
            </Button>
            <div className="text-center text-[11px] text-muted-foreground font-semibold">
              Remembered?{' '}
              <Link to={ROUTES.LOGIN} className="text-teal-600 hover:text-teal-500 font-black">
                Sign In
              </Link>
            </div>
          </CardFooter>
        </form>
      </Card>
    </motion.div>
  );
}
