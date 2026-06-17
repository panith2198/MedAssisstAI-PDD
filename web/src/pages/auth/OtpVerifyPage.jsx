import React, { useState, useEffect } from 'react';
import { useLocation, useNavigate, Link } from 'react-router-dom';
import { authApi } from '../../api/authApi';
import { ROUTES } from '../../config/routes';
import { Button } from '../../components/ui/button';
import { Card, CardHeader, CardTitle, CardDescription, CardContent, CardFooter } from '../../components/ui/card';
import { InputOTP, InputOTPGroup, InputOTPSlot } from '../../components/ui/input-otp';
import { AlertCircle, CheckCircle, Key, Loader2, Info, ArrowLeft } from 'lucide-react';
import { motion, AnimatePresence } from 'framer-motion';

export default function OtpVerifyPage() {
  const location = useLocation();
  const navigate = useNavigate();
  const initialEmail = location.state?.email || '';

  const [token, setToken] = useState('');
  const [loading, setLoading] = useState(false);
  const [message, setMessage] = useState('');
  const [errorMsg, setErrorMsg] = useState('');
  const [countdown, setCountdown] = useState(59);

  // Simple countdown timer for resending OTP visual
  useEffect(() => {
    if (countdown <= 0) return;
    const timer = setTimeout(() => setCountdown(countdown - 1), 1000);
    return () => clearTimeout(timer);
  }, [countdown]);

  const handleSubmit = async (e) => {
    if (e) e.preventDefault();
    setErrorMsg('');
    setMessage('');
    if (token.length < 6) {
      setErrorMsg('Please input the full 6-digit verification code.');
      return;
    }
    setLoading(true);
    try {
      await authApi.verifyEmail(token);
      setMessage('Email successfully verified! Redirecting to login...');
      setTimeout(() => {
        navigate(ROUTES.LOGIN);
      }, 2000);
    } catch (err) {
      setErrorMsg(err.response?.data?.detail || 'Invalid or expired OTP token.');
    } finally {
      setLoading(false);
    }
  };

  // Automatically submit once all 6 slots are filled
  useEffect(() => {
    if (token.length === 6) {
      handleSubmit();
    }
  }, [token]);

  return (
    <motion.div
      initial={{ opacity: 0, y: 15 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ duration: 0.35 }}
    >
      <Card className="border-border bg-card text-card-foreground shadow-2xl rounded-2xl overflow-hidden relative max-w-md w-full mx-auto">
        <div className="absolute top-0 left-0 right-0 h-1 bg-gradient-to-r from-teal-500 to-indigo-500" />
        
        <div className="pt-6 pl-6">
          <Link to={ROUTES.REGISTER} className="inline-flex items-center gap-1 text-[10px] font-bold text-muted-foreground hover:text-foreground transition-colors uppercase tracking-wider">
            <ArrowLeft className="w-3.5 h-3.5" /> Back to Register
          </Link>
        </div>

        <CardHeader className="space-y-3 pt-4 px-6 text-center">
          {/* Pulsing visual key circle */}
          <div className="mx-auto flex h-14 w-14 items-center justify-center rounded-full bg-teal-50 dark:bg-teal-950/35 border border-teal-200/50 dark:border-teal-900/30 relative">
            <Key className="w-6 h-6 text-teal-600 dark:text-teal-400" />
            <span className="absolute inset-0 rounded-full border border-teal-400 animate-ping opacity-25" />
          </div>
          
          <div className="space-y-1.5">
            <CardTitle className="text-xl font-black tracking-tight text-foreground">OTP Verification</CardTitle>
            <CardDescription className="text-xs text-slate-500 dark:text-slate-400 leading-relaxed font-semibold">
              {initialEmail ? (
                <>We've generated a 6-digit confirmation code for <br /><span className="text-foreground font-extrabold">{initialEmail}</span></>
              ) : (
                "Enter the email verification code sent to your registered account."
              )}
            </CardDescription>
          </div>
        </CardHeader>
        
        <form onSubmit={handleSubmit}>
          <CardContent className="space-y-6 px-6 pb-6 pt-1 flex flex-col items-center">
            
            <AnimatePresence mode="wait">
              {errorMsg && (
                <motion.div 
                  initial={{ opacity: 0, scale: 0.95 }}
                  animate={{ opacity: 1, scale: 1 }}
                  exit={{ opacity: 0 }}
                  className="flex items-start gap-2 p-3.5 rounded border border-red-200/50 bg-red-50/40 text-red-800 dark:border-red-950/20 dark:bg-red-950/10 dark:text-red-400 text-xs font-semibold leading-relaxed w-full"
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
                  className="flex items-start gap-2 p-3.5 rounded border border-emerald-200/50 bg-emerald-50/40 text-emerald-800 dark:border-emerald-950/20 dark:bg-emerald-950/10 dark:text-emerald-400 text-xs font-semibold leading-relaxed w-full"
                >
                  <CheckCircle className="w-4 h-4 shrink-0 mt-0.5 text-emerald-600 dark:text-emerald-400" />
                  <span>{message}</span>
                </motion.div>
              )}
            </AnimatePresence>

            {/* Input OTP Slots */}
            <div className="space-y-2 flex flex-col items-center">
              <InputOTP 
                maxLength={6} 
                value={token} 
                onChange={setToken}
                disabled={loading}
              >
                <InputOTPGroup className="gap-2">
                  <InputOTPSlot index={0} className="size-11 md:size-12 text-base font-extrabold border border-border bg-input/10 dark:bg-input/20 rounded-md" />
                  <InputOTPSlot index={1} className="size-11 md:size-12 text-base font-extrabold border border-border bg-input/10 dark:bg-input/20 rounded-md" />
                  <InputOTPSlot index={2} className="size-11 md:size-12 text-base font-extrabold border border-border bg-input/10 dark:bg-input/20 rounded-md" />
                  <InputOTPSlot index={3} className="size-11 md:size-12 text-base font-extrabold border border-border bg-input/10 dark:bg-input/20 rounded-md" />
                  <InputOTPSlot index={4} className="size-11 md:size-12 text-base font-extrabold border border-border bg-input/10 dark:bg-input/20 rounded-md" />
                  <InputOTPSlot index={5} className="size-11 md:size-12 text-base font-extrabold border border-border bg-input/10 dark:bg-input/20 rounded-md" />
                </InputOTPGroup>
              </InputOTP>
            </div>

            {/* Local dev helper alert */}
            <div className="flex items-start gap-2 p-3 bg-teal-50/30 dark:bg-teal-950/10 border border-teal-200/30 dark:border-teal-900/20 text-teal-850 dark:text-teal-300 text-[10.5px] rounded-lg font-medium leading-relaxed w-full select-none">
              <Info className="w-4.5 h-4.5 text-teal-605 dark:text-teal-405 shrink-0 mt-0.5" />
              <span>
                <strong>Developer tip:</strong> Since this is a local instance, the 6-digit confirmation code is printed inside your backend console start logs!
              </span>
            </div>

          </CardContent>
          
          <CardFooter className="flex flex-col gap-4 px-6 pb-7">
            <Button 
              type="submit" 
              className="w-full bg-teal-600 hover:bg-teal-700 text-white font-bold text-xs h-10 rounded-lg shadow-sm hover:shadow-md transition-all duration-200" 
              disabled={loading || token.length < 6}
            >
              {loading ? (
                <span className="flex items-center gap-1.5 justify-center">
                  <Loader2 className="w-3.5 h-3.5 animate-spin" />
                  Verifying OTP...
                </span>
              ) : (
                'Confirm & Verify'
              )}
            </Button>
            
            <div className="flex flex-col items-center gap-2 text-center text-[11px] text-slate-500 dark:text-slate-400 font-semibold w-full">
              <div>
                Didn't receive the email?{' '}
                {countdown > 0 ? (
                  <span className="text-slate-400">Resend in {countdown}s</span>
                ) : (
                  <button 
                    type="button" 
                    onClick={() => setCountdown(59)}
                    className="text-teal-600 hover:text-teal-700 font-black underline cursor-pointer bg-transparent border-0 p-0"
                  >
                    Resend Code
                  </button>
                )}
              </div>
              
              <div className="mt-1">
                Already verified?{' '}
                <Link to={ROUTES.LOGIN} className="text-teal-600 hover:text-teal-500 font-black">
                  Sign In
                </Link>
              </div>
            </div>
          </CardFooter>
        </form>
      </Card>
    </motion.div>
  );
}
