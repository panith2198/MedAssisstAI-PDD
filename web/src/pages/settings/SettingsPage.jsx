import React, { useState, useEffect } from 'react';
import PageHeader from '../../components/shared/PageHeader';
import { Card, CardHeader, CardTitle, CardDescription, CardContent } from '../../components/ui/card';
import { Switch } from '../../components/ui/switch';
import { Label } from '../../components/ui/label';
import { Button } from '../../components/ui/button';
import { Select, SelectTrigger, SelectValue, SelectContent, SelectItem } from '../../components/ui/select';
import { useProfile } from '../../hooks/useProfile';
import { Settings, ShieldAlert, Bell, Eye, Trash2, Globe } from 'lucide-react';

export default function SettingsPage() {
  const { profile, updateProfile, isUpdatingProfile } = useProfile();
  
  const [theme, setTheme] = useState(() => localStorage.getItem('theme') || 'light');
  const [notifications, setNotifications] = useState(true);
  const [analytics, setAnalytics] = useState(true);
  const [selectedLang, setSelectedLang] = useState('en');

  // Synchronize state with profile data
  useEffect(() => {
    if (profile?.preferred_lang) {
      setSelectedLang(profile.preferred_lang);
    }
  }, [profile?.preferred_lang]);

  const handleLanguageChange = async (val) => {
    setSelectedLang(val);
    try {
      await updateProfile({ preferred_lang: val });
    } catch (err) {}
  };

  const toggleTheme = (checked) => {
    const nextTheme = checked ? 'dark' : 'light';
    setTheme(nextTheme);
    localStorage.setItem('theme', nextTheme);
    if (nextTheme === 'dark') {
      document.documentElement.classList.add('dark');
    } else {
      document.documentElement.classList.remove('dark');
    }
  };

  return (
    <div className="space-y-6 pb-12 animate-in fade-in duration-300 select-none">
      <PageHeader
        title="Settings & Privacy"
        description="Configure application appearance and manage data retention policies."
      />

      <div className="space-y-6">
        {/* Visual Settings */}
        <Card className="border-border bg-card text-card-foreground shadow-sm">
          <CardHeader>
            <CardTitle className="text-xs font-extrabold text-slate-455 uppercase tracking-wider flex items-center gap-1.5">
              <Settings className="w-4 h-4 text-teal-600" /> Interface Appearance
            </CardTitle>
          </CardHeader>
          <CardContent className="space-y-4">
            <div className="flex items-center justify-between">
              <div className="space-y-0.5">
                <Label htmlFor="darkMode" className="text-xs font-bold text-slate-700 dark:text-slate-300">Dark Mode Interface</Label>
                <p className="text-[10px] text-slate-400 dark:text-slate-500">Enable high-contrast glassmorphism colors for low-light rooms.</p>
              </div>
              <Switch
                id="darkMode"
                checked={theme === 'dark'}
                onCheckedChange={toggleTheme}
              />
            </div>
          </CardContent>
        </Card>

        {/* AI Language Selection */}
        <Card className="border border-border/60 bg-card/65 dark:bg-card/45 backdrop-blur-md shadow-sm hover:shadow-md transition-all duration-300 rounded-2xl">
          <CardHeader>
            <CardTitle className="text-xs font-extrabold text-slate-500 dark:text-slate-400 uppercase tracking-widest flex items-center gap-1.5">
              <Globe className="w-4 h-4 text-teal-600 dark:text-teal-400" /> AI Language Translation
            </CardTitle>
            <CardDescription className="text-[10px] text-slate-500 mt-1">
              Configure the default response language for the AI diagnostics and assistant chat.
            </CardDescription>
          </CardHeader>
          <CardContent className="space-y-4">
            <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 py-1.5">
              <div className="space-y-0.5 flex-1">
                <Label htmlFor="aiLanguage" className="text-xs font-bold text-slate-700 dark:text-slate-300">Default AI Language</Label>
                <p className="text-[10px] text-slate-400 dark:text-slate-500 leading-normal max-w-md">
                  Select the language the AI clinical assistant will use to evaluate symptoms, analyze lab reports, and respond in chat.
                </p>
              </div>
              <div className="w-full sm:w-48 shrink-0">
                <Select onValueChange={handleLanguageChange} value={selectedLang} disabled={isUpdatingProfile}>
                  <SelectTrigger className="w-full text-xs h-9 rounded-lg border-border bg-card font-medium">
                    <SelectValue placeholder="Select Language" />
                  </SelectTrigger>
                  <SelectContent className="bg-popover text-popover-foreground border border-border">
                    <SelectItem value="en" className="text-xs py-1.5 cursor-pointer">English (Default)</SelectItem>
                    <SelectItem value="te" className="text-xs py-1.5 cursor-pointer">Telugu (తెలుగు)</SelectItem>
                    <SelectItem value="hi" className="text-xs py-1.5 cursor-pointer">Hindi (हिन्दी)</SelectItem>
                    <SelectItem value="es" className="text-xs py-1.5 cursor-pointer">Spanish (Español)</SelectItem>
                    <SelectItem value="ar" className="text-xs py-1.5 cursor-pointer">Arabic (العربية)</SelectItem>
                    <SelectItem value="fr" className="text-xs py-1.5 cursor-pointer">French (Français)</SelectItem>
                    <SelectItem value="de" className="text-xs py-1.5 cursor-pointer">German (Deutsch)</SelectItem>
                  </SelectContent>
                </Select>
              </div>
            </div>
          </CardContent>
        </Card>

        {/* Notification Settings */}
        <Card className="border-border bg-card text-card-foreground shadow-sm">
          <CardHeader>
            <CardTitle className="text-xs font-extrabold text-slate-455 uppercase tracking-wider flex items-center gap-1.5">
              <Bell className="w-4 h-4 text-teal-600" /> Notifications Feed
            </CardTitle>
          </CardHeader>
          <CardContent className="space-y-4">
            <div className="flex items-center justify-between">
              <div className="space-y-0.5">
                <Label htmlFor="notifFeed" className="text-xs font-bold text-slate-700 dark:text-slate-300">Compliance Reminders Email Alert</Label>
                <p className="text-[10px] text-slate-400 dark:text-slate-500">Get daily reminders for scheduled medication items.</p>
              </div>
              <Switch
                id="notifFeed"
                checked={notifications}
                onCheckedChange={setNotifications}
              />
            </div>
          </CardContent>
        </Card>

        {/* Data Security and Purge settings */}
        <Card className="border-red-100 dark:border-red-950/20 bg-white dark:bg-slate-900 shadow-sm">
          <CardHeader>
            <CardTitle className="text-xs font-extrabold text-red-600 dark:text-red-400 uppercase tracking-wider flex items-center gap-1.5">
              <ShieldAlert className="w-4 h-4 text-red-600" /> Danger Zone
            </CardTitle>
            <CardDescription className="text-[10px] text-slate-500">
              Irreversible actions related to your diagnostic history data.
            </CardDescription>
          </CardHeader>
          <CardContent className="space-y-4">
            <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 py-2">
              <div className="space-y-0.5 flex-1">
                <Label className="text-xs font-bold text-slate-705 dark:text-slate-300">Purge Patient History Logs</Label>
                <p className="text-[10px] text-slate-400 dark:text-slate-500 leading-normal max-w-md">
                  This will permanently delete all clinical symptom evaluations, parsed biomarkers tables, and chatbot conversations.
                </p>
              </div>
              <Button variant="destructive" size="sm" className="text-xs shrink-0 flex items-center gap-1 h-9">
                <Trash2 className="w-3.5 h-3.5" /> Purge Database Logs
              </Button>
            </div>
          </CardContent>
        </Card>
      </div>
    </div>
  );
}
