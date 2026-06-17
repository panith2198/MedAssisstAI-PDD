import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../../hooks/useAuth';
import { ROUTES } from '../../config/routes';
import { Input } from '../../components/ui/input';
import { Label } from '../../components/ui/label';
import { Button } from '../../components/ui/button';
import { Card, CardHeader, CardTitle, CardDescription, CardContent, CardFooter } from '../../components/ui/card';
import { Select, SelectTrigger, SelectValue, SelectContent, SelectItem } from '../../components/ui/select';
import { Popover, PopoverContent, PopoverTrigger } from '../../components/ui/popover';
import { Calendar } from '../../components/ui/calendar';
import { format } from 'date-fns';
import { cn } from '../../lib/utils';
import { AlertCircle, Eye, EyeOff, Lock, Mail, User, Calendar as CalendarIcon, Sparkles, Loader2 } from 'lucide-react';
import { motion } from 'framer-motion';

export default function RegisterPage() {
  const [formData, setFormData] = useState({
    email: '',
    password: '',
    first_name: '',
    last_name: '',
    gender: 'other',
    date_of_birth: '',
  });
  const [showPassword, setShowPassword] = useState(false);
  const [errorMsg, setErrorMsg] = useState('');
  const [calendarOpen, setCalendarOpen] = useState(false);
  const { register, isRegistering } = useAuth();
  const navigate = useNavigate();

  // Safe local parser for YYYY-MM-DD strings to avoid browser-specific timezone/parsing bugs
  const parseDateString = (dateStr) => {
    if (!dateStr) return undefined;
    const [year, month, day] = dateStr.split('-').map(Number);
    return new Date(year, month - 1, day);
  };

  const handleSelectChange = (val) => {
    setFormData(prev => ({ ...prev, gender: val }));
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setErrorMsg('');
    try {
      const payload = {
        email: formData.email,
        password: formData.password,
        full_name: `${formData.first_name.trim()} ${formData.last_name.trim()}`,
        gender: formData.gender === 'male' ? 'M' : formData.gender === 'female' ? 'F' : 'O',
        date_of_birth: formData.date_of_birth || null,
      };
      await register(payload);
      // Redirect to OTP verification page to verify email
      navigate(ROUTES.OTP_VERIFY, { state: { email: formData.email } });
    } catch (err) {
      setErrorMsg(err.response?.data?.detail || 'Registration failed.');
    }
  };

  return (
    <motion.div
      initial={{ opacity: 0, y: 15 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ duration: 0.35 }}
    >
      <Card className="border-border bg-card text-card-foreground shadow-2xl rounded-2xl overflow-hidden relative">
        <div className="absolute top-0 left-0 right-0 h-1 bg-gradient-to-r from-teal-500 to-indigo-500" />
        
        <CardHeader className="space-y-1.5 pt-7 px-6">
          <div className="flex items-center justify-between">
            <CardTitle className="text-xl font-black tracking-tight text-foreground">Create Account</CardTitle>
            <span className="inline-flex items-center gap-1 px-2 py-0.5 rounded-full text-[9px] font-bold bg-teal-50 dark:bg-teal-950/30 text-teal-700 dark:text-teal-400 border border-teal-200/40 dark:border-teal-900/30 w-fit select-none">
              <Sparkles className="w-3 h-3 text-teal-500 animate-pulse" />
              Scaffold Account
            </span>
          </div>
          <CardDescription className="text-xs text-muted-foreground leading-relaxed font-semibold">
            Create a patient profile to digitize laboratory metrics.
          </CardDescription>
        </CardHeader>
        
        <form onSubmit={handleSubmit}>
          <CardContent className="space-y-3 px-6 pb-6 pt-1">
            {errorMsg && (
              <motion.div 
                initial={{ opacity: 0, scale: 0.95 }}
                animate={{ opacity: 1, scale: 1 }}
                className="flex items-start gap-2 p-3.5 rounded border border-red-200/50 bg-red-50/40 text-red-800 dark:border-red-950/20 dark:bg-red-950/10 dark:text-red-400 text-xs font-semibold leading-relaxed"
              >
                <AlertCircle className="w-4 h-4 shrink-0 mt-0.5 text-red-600 dark:text-red-400" />
                <span>{errorMsg}</span>
              </motion.div>
            )}

            <div className="grid grid-cols-2 gap-3">
              <div className="space-y-1.5">
                <Label htmlFor="first_name" className="text-xs font-bold text-slate-700 dark:text-slate-300">First Name</Label>
                <div className="relative">
                  <User className="absolute left-3 top-3 h-4 w-4 text-slate-400 pointer-events-none" />
                  <Input
                    id="first_name"
                    value={formData.first_name}
                    onChange={(e) => setFormData({ ...formData, first_name: e.target.value })}
                    className="pl-9 text-xs h-10 border-border focus-visible:ring-1 focus-visible:ring-teal-500 rounded-lg"
                    disabled={isRegistering}
                    required
                  />
                </div>
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="last_name" className="text-xs font-bold text-slate-700 dark:text-slate-300">Last Name</Label>
                <div className="relative">
                  <User className="absolute left-3 top-3 h-4 w-4 text-slate-400 pointer-events-none" />
                  <Input
                    id="last_name"
                    value={formData.last_name}
                    onChange={(e) => setFormData({ ...formData, last_name: e.target.value })}
                    className="pl-9 text-xs h-10 border-border focus-visible:ring-1 focus-visible:ring-teal-500 rounded-lg"
                    disabled={isRegistering}
                    required
                  />
                </div>
              </div>
            </div>

            <div className="space-y-1.5">
              <Label htmlFor="email" className="text-xs font-bold text-slate-700 dark:text-slate-300">Email Address</Label>
              <div className="relative">
                <Mail className="absolute left-3 top-3 h-4 w-4 text-slate-400 pointer-events-none" />
                <Input
                  id="email"
                  type="email"
                  placeholder="patient@example.com"
                  value={formData.email}
                  onChange={(e) => setFormData({ ...formData, email: e.target.value })}
                  className="pl-9 text-xs h-10 border-border focus-visible:ring-1 focus-visible:ring-teal-500 rounded-lg"
                  disabled={isRegistering}
                  required
                />
              </div>
            </div>

            <div className="space-y-1.5">
              <Label htmlFor="password" className="text-xs font-bold text-slate-700 dark:text-slate-300">Password</Label>
              <div className="relative">
                <Lock className="absolute left-3 top-3 h-4 w-4 text-slate-400 pointer-events-none" />
                <Input
                  id="password"
                  type={showPassword ? 'text' : 'password'}
                  placeholder="Min 8 characters"
                  value={formData.password}
                  onChange={(e) => setFormData({ ...formData, password: e.target.value })}
                  className="pl-9 pr-10 text-xs h-10 border-border focus-visible:ring-1 focus-visible:ring-teal-500 rounded-lg"
                  disabled={isRegistering}
                  required
                />
                <button
                  type="button"
                  onClick={() => setShowPassword(!showPassword)}
                  className="absolute right-3 top-3 text-slate-400 hover:text-slate-600 dark:hover:text-white cursor-pointer"
                  tabIndex="-1"
                >
                  {showPassword ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
                </button>
              </div>
            </div>

            <div className="grid grid-cols-2 gap-3">
              <div className="space-y-1.5">
                <Label htmlFor="gender" className="text-xs font-bold text-slate-700 dark:text-slate-300">Gender</Label>
                <Select onValueChange={handleSelectChange} value={formData.gender}>
                  <SelectTrigger className="w-full h-10 border-border rounded-lg text-xs focus:ring-1 focus:ring-teal-500 focus:outline-none bg-input/20 dark:bg-input/30">
                    <SelectValue placeholder="Select" />
                  </SelectTrigger>
                  <SelectContent position="popper" className="bg-popover text-popover-foreground border border-border rounded">
                    <SelectItem value="male" className="text-xs cursor-pointer py-2">Male</SelectItem>
                    <SelectItem value="female" className="text-xs cursor-pointer py-2">Female</SelectItem>
                    <SelectItem value="other" className="text-xs cursor-pointer py-2">Other</SelectItem>
                  </SelectContent>
                </Select>
              </div>
              <div className="space-y-1.5">
                <Label className="text-xs font-bold text-slate-700 dark:text-slate-300">Date of Birth</Label>
                <Popover open={calendarOpen} onOpenChange={setCalendarOpen}>
                  <PopoverTrigger asChild>
                    <Button
                      variant="outline"
                      className={cn(
                        "w-full h-10 pl-9 pr-3 text-left font-normal border-border rounded-lg text-xs justify-start relative focus:ring-1 focus:ring-teal-500 focus:outline-none bg-input/20 dark:bg-input/30",
                        !formData.date_of_birth && "text-muted-foreground"
                      )}
                      disabled={isRegistering}
                    >
                      <CalendarIcon className="absolute left-3 top-3 h-4 w-4 text-slate-400" />
                      {formData.date_of_birth ? (
                        format(parseDateString(formData.date_of_birth), "PPP")
                      ) : (
                        <span>Pick a date</span>
                      )}
                    </Button>
                  </PopoverTrigger>
                  <PopoverContent className="w-auto p-0 bg-popover text-popover-foreground border border-border rounded" align="end">
                    <Calendar
                      mode="single"
                      selected={formData.date_of_birth ? parseDateString(formData.date_of_birth) : undefined}
                      onSelect={(date) => {
                        if (date) {
                          const offset = date.getTimezoneOffset();
                          const adjusted = new Date(date.getTime() - offset * 60 * 1000);
                          const formatted = adjusted.toISOString().split('T')[0];
                          setFormData(prev => ({ ...prev, date_of_birth: formatted }));
                          setCalendarOpen(false); // Close calendar popover on select
                        } else {
                          setFormData(prev => ({ ...prev, date_of_birth: '' }));
                        }
                      }}
                      disabled={(date) => date > new Date() || date < new Date("1900-01-01")}
                      captionLayout="dropdown"
                      startMonth={new Date(1900, 0)}
                      endMonth={new Date()}
                      initialFocus
                    />
                  </PopoverContent>
                </Popover>
              </div>
            </div>
          </CardContent>
          
          <CardFooter className="flex flex-col gap-4 px-6 pb-7">
            <Button 
              type="submit" 
              className="w-full bg-teal-600 hover:bg-teal-700 text-white font-bold text-xs h-10 rounded-lg transition-all duration-200 shadow-sm hover:shadow-md" 
              disabled={isRegistering}
            >
              {isRegistering ? (
                <span className="flex items-center gap-1.5 justify-center">
                  <Loader2 className="w-3.5 h-3.5 animate-spin" />
                  Registering...
                </span>
              ) : (
                'Create Account'
              )}
            </Button>
            
            <div className="text-center text-[11px] text-muted-foreground font-semibold">
              Already have an account?{' '}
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
