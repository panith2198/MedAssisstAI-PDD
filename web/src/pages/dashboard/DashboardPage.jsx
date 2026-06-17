import React, { useState, useEffect } from 'react';
import PageHeader from '../../components/shared/PageHeader';
import HealthScoreGauge from '../../components/shared/HealthScoreGauge';
import MedDisclaimer from '../../components/shared/MedDisclaimer';
import BiomarkerTrendChart from '../../components/charts/BiomarkerTrendChart';
import UrgencyDistributionChart from '../../components/charts/UrgencyDistributionChart';
import BloodSugarTrendChart from '../../components/charts/BloodSugarTrendChart';
import BpTrendChart from '../../components/charts/BpTrendChart';
import DietTrendChart from '../../components/charts/DietTrendChart';
import { useHistory } from '../../hooks/useHistory';
import { useAuthStore } from '../../store/authStore';
import { useSymptoms } from '../../hooks/useSymptoms';
import { Card, CardHeader, CardTitle, CardContent } from '../../components/ui/card';
import { Input } from '../../components/ui/input';
import { Button } from '../../components/ui/button';
import { Label } from '../../components/ui/label';
import { Select, SelectTrigger, SelectValue, SelectContent, SelectItem } from '../../components/ui/select';

import { 
  Heart, Flame, Coffee, Activity, CheckSquare, 
  Square, Calendar, ChevronRight, Apple, AlertTriangle,
  Scale, Droplet
} from 'lucide-react';
import { Link } from 'react-router-dom';
import { ROUTES } from '../../config/routes';

export default function DashboardPage() {
  const user = useAuthStore((state) => state.user);
  const { useHistoryQuery } = useSymptoms();
  const { data: symptomData } = useHistoryQuery({ page: 1, page_size: 50 });
  const symptomScans = symptomData?.items || [];

  const {
    medications,
    toggleMedication,
    dietLogs,
    createDietLog,
    dietSuggestions,
    isLoadingSuggestions,
    healthMetrics,
    createHealthMetric,
  } = useHistory();

  // Diet form state
  const [mealType, setMealType] = useState('Water');
  const [foodName, setFoodName] = useState('');
  const [calories, setCalories] = useState('');
  const [waterMl, setWaterMl] = useState('');
  const [submittingDiet, setSubmittingDiet] = useState(false);

  // Health metric state
  const [metricName, setMetricName] = useState('Weight');
  const [metricValue, setMetricValue] = useState('');
  const [submittingMetric, setSubmittingMetric] = useState(false);
  const [timeframe, setTimeframe] = useState('Month');

  // Disclaimer state
  const [showDisclaimer, setShowDisclaimer] = useState(() => localStorage.getItem('hideDisclaimer') !== 'true');

  const dismissDisclaimer = () => {
    setShowDisclaimer(false);
    localStorage.setItem('hideDisclaimer', 'true');
  };

  const handleLogDiet = async (e) => {
    e.preventDefault();
    if (mealType !== 'Water' && !foodName) return;
    setSubmittingDiet(true);
    try {
      await createDietLog({
        meal_type: mealType,
        food_name: mealType === 'Water' ? 'Water Intake' : foodName,
        calories: mealType === 'Water' ? 0 : Number(calories || 0),
        water_ml: Number(waterMl || 0),
      });
      setFoodName('');
      setCalories('');
      setWaterMl('');
    } catch (error) {
      console.error(error);
    }
    setSubmittingDiet(false);
  };

  const handleLogMetric = async (e) => {
    e.preventDefault();
    if (!metricValue) return;
    setSubmittingMetric(true);
    try {
      await createHealthMetric({
        metric_name: metricName,
        metric_value: Number(metricValue),
      });
      setMetricValue('');
    } catch (error) {
      console.error(error);
    }
    setSubmittingMetric(false);
  };

  // Compute metrics totals for today
  const caloriesToday = dietLogs.reduce((acc, log) => acc + log.calories, 0);
  const waterToday = dietLogs.reduce((acc, log) => acc + log.water_ml, 0);

  // Timeframe-filtering function utilizing timezone-safe local date bounds
  const filterByTimeframe = (data, dateKey = 'rawDate') => {
    if (timeframe === 'All') return data;
    const now = new Date();
    now.setHours(0, 0, 0, 0); // Start of today in local time
    
    let diffDays = 0;
    if (timeframe === 'Week') diffDays = 7;
    if (timeframe === 'Month') diffDays = 30;
    if (timeframe === 'Year') diffDays = 365;
    
    const cutoff = new Date(now);
    cutoff.setDate(now.getDate() - diffDays);
    
    return data.filter(item => {
      const itemDateStr = item[dateKey] || '';
      if (!itemDateStr) return false;
      const parts = itemDateStr.split('-');
      if (parts.length === 3) {
        const year = parseInt(parts[0], 10);
        const month = parseInt(parts[1], 10) - 1;
        const day = parseInt(parts[2], 10);
        const itemDate = new Date(year, month, day);
        return itemDate >= cutoff;
      }
      const itemDate = new Date(itemDateStr);
      itemDate.setHours(0, 0, 0, 0);
      return itemDate >= cutoff;
    });
  };

  // Format and sort weight metrics for the trend chart (grouped by date to display the latest daily log)
  const weightGroups = {};
  healthMetrics.forEach(m => {
    if (m.metric_name === 'Weight') {
      const dateStr = m.log_date || m.created_at?.slice(0, 10) || '';
      if (!dateStr) return;
      weightGroups[dateStr] = {
        date: dateStr.slice(5),
        value: m.metric_value,
        rawDate: dateStr
      };
    }
  });
  const rawWeightMetrics = Object.values(weightGroups)
    .sort((a, b) => a.rawDate.localeCompare(b.rawDate));
  const formattedWeightMetrics = filterByTimeframe(rawWeightMetrics);

  // Format and sort blood sugar metrics (grouped by date to display the latest daily log)
  const sugarGroups = {};
  healthMetrics.forEach(m => {
    if (m.metric_name === 'Blood Sugar') {
      const dateStr = m.log_date || m.created_at?.slice(0, 10) || '';
      if (!dateStr) return;
      sugarGroups[dateStr] = {
        date: dateStr.slice(5),
        value: m.metric_value,
        rawDate: dateStr
      };
    }
  });
  const rawBloodSugarMetrics = Object.values(sugarGroups)
    .sort((a, b) => a.rawDate.localeCompare(b.rawDate));
  const formattedBloodSugarMetrics = filterByTimeframe(rawBloodSugarMetrics);

  // Format and sort blood pressure metrics (grouped by date)
  const bpGroups = {};
  healthMetrics.forEach(m => {
    if (m.metric_name === 'BP_Systolic' || m.metric_name === 'BP_Diastolic') {
      const dateStr = m.log_date || m.created_at?.slice(0, 10) || '';
      if (!dateStr) return;
      if (!bpGroups[dateStr]) {
        bpGroups[dateStr] = { rawDate: dateStr, date: dateStr.slice(5) };
      }
      if (m.metric_name === 'BP_Systolic') {
        bpGroups[dateStr].systolic = m.metric_value;
      } else {
        bpGroups[dateStr].diastolic = m.metric_value;
      }
    }
  });
  const rawBpMetrics = Object.values(bpGroups)
    .sort((a, b) => a.rawDate.localeCompare(b.rawDate));
  const formattedBpMetrics = filterByTimeframe(rawBpMetrics);

  // Format and sort daily diet totals (grouped by date)
  const dietGroups = {};
  dietLogs.forEach(log => {
    const dateStr = log.log_date || log.created_at?.slice(0, 10) || '';
    if (!dateStr) return;
    if (!dietGroups[dateStr]) {
      dietGroups[dateStr] = { rawDate: dateStr, date: dateStr.slice(5), calories: 0, water: 0 };
    }
    dietGroups[dateStr].calories += (log.calories || 0);
    dietGroups[dateStr].water += (log.water_ml || 0);
  });
  const rawDietMetrics = Object.values(dietGroups)
    .sort((a, b) => a.rawDate.localeCompare(b.rawDate));
  const formattedDietMetrics = filterByTimeframe(rawDietMetrics);

  // Filter symptom scans by timeframe using timezone-safe logic
  const filteredSymptomScans = symptomScans.filter(scan => {
    const scanDateStr = scan.created_at?.slice(0, 10) || '';
    if (!scanDateStr) return true;
    if (timeframe === 'All') return true;
    
    const now = new Date();
    now.setHours(0, 0, 0, 0);
    
    let diffDays = 0;
    if (timeframe === 'Week') diffDays = 7;
    if (timeframe === 'Month') diffDays = 30;
    if (timeframe === 'Year') diffDays = 365;
    
    const cutoff = new Date(now);
    cutoff.setDate(now.getDate() - diffDays);
    
    const parts = scanDateStr.split('-');
    if (parts.length === 3) {
      const year = parseInt(parts[0], 10);
      const month = parseInt(parts[1], 10) - 1;
      const day = parseInt(parts[2], 10);
      const itemDate = new Date(year, month, day);
      return itemDate >= cutoff;
    }
    const itemDate = new Date(scanDateStr);
    itemDate.setHours(0, 0, 0, 0);
    return itemDate >= cutoff;
  });

  // Group symptom scans by urgency
  const lowCount = filteredSymptomScans.filter(c => c.urgency?.toLowerCase() === 'low').length;
  const mediumCount = filteredSymptomScans.filter(c => c.urgency?.toLowerCase() === 'medium').length;
  const highCount = filteredSymptomScans.filter(c => c.urgency?.toLowerCase() === 'high').length;
  const emergencyCount = filteredSymptomScans.filter(c => c.urgency?.toLowerCase() === 'emergency').length;

  const urgencyChartData = [
    { name: 'Low Urgency', value: lowCount, color: '#10b981' },
    { name: 'Medium Urgency', value: mediumCount, color: '#f59e0b' },
    { name: 'High Urgency', value: highCount, color: '#f97316' },
    { name: 'Emergency', value: emergencyCount, color: '#ef4444' }
  ].filter(item => item.value > 0);

  // Compute dynamic health wellness index score
  const calculateHealthScore = () => {
    let score = 95;

    // Deduct 8 points per chronic condition
    const chronicConditions = user?.health_profile?.chronic_conditions || [];
    if (Array.isArray(chronicConditions)) {
      score -= chronicConditions.length * 8;
    }

    // Deduct 4 points per allergy
    const allergies = user?.health_profile?.allergies || [];
    if (Array.isArray(allergies)) {
      score -= allergies.length * 4;
    }

    // Deduct 10 points if BMI is out of bounds (18.5 - 25.0)
    const heightCm = user?.health_profile?.height_cm;
    const latestWeightLog = formattedWeightMetrics.length > 0 ? formattedWeightMetrics[formattedWeightMetrics.length - 1].value : null;
    const weightKg = latestWeightLog || user?.health_profile?.weight_kg;

    if (heightCm && weightKg) {
      const heightM = heightCm / 100;
      const bmi = weightKg / (heightM * heightM);
      if (bmi < 18.5 || bmi > 25.0) {
        score -= 10;
      }
    }

    // Deduct points for urgency history (5 per high, 10 per emergency)
    score -= (highCount * 5 + emergencyCount * 10);

    // Clamp score between 10 and 100
    return Math.max(10, Math.min(100, score));
  };

  const computedHealthScore = calculateHealthScore();

  // Extract latest vitals for quick summary stats
  const latestWeight = rawWeightMetrics.length > 0 ? rawWeightMetrics[rawWeightMetrics.length - 1].value : null;
  const latestBloodSugar = rawBloodSugarMetrics.length > 0 ? rawBloodSugarMetrics[rawBloodSugarMetrics.length - 1].value : null;
  const latestBp = rawBpMetrics.length > 0 ? rawBpMetrics[rawBpMetrics.length - 1] : null;

  const getBpClassification = (systolic, diastolic) => {
    if (!systolic || !diastolic) return 'Optimal';
    if (systolic < 120 && diastolic < 80) return 'Optimal';
    if (systolic < 130 && diastolic < 80) return 'Elevated';
    if (systolic < 140 || diastolic < 90) return 'Stage 1 High';
    return 'Stage 2 High';
  };

  const getBpStatusColor = (status) => {
    if (status === 'Optimal') return 'text-emerald-600 dark:text-emerald-400';
    if (status === 'Elevated') return 'text-amber-500 dark:text-amber-400';
    return 'text-rose-500 dark:text-rose-400';
  };

  const getSugarClassification = (value) => {
    if (!value) return 'Normal fasting';
    if (value < 100) return 'Normal fasting';
    if (value < 126) return 'Prediabetes';
    return 'High';
  };

  const getSugarStatusColor = (status) => {
    if (status === 'Normal fasting') return 'text-emerald-600 dark:text-emerald-400';
    if (status === 'Prediabetes') return 'text-amber-500 dark:text-amber-400';
    return 'text-rose-500 dark:text-rose-400';
  };

  return (
    <div className="space-y-6 animate-in fade-in duration-300 select-none">
      <PageHeader
        title="Clinical Health Dashboard"
        description="Monitor chronic indicators, schedule compliance logs, and view dynamic diagnostics."
        actions={
          !showDisclaimer && (
            <Button
              variant="outline"
              size="sm"
              onClick={() => {
                setShowDisclaimer(true);
                localStorage.removeItem('hideDisclaimer');
              }}
              className="text-[10px] h-7 px-2.5 rounded-lg border-amber-500/20 text-amber-600 dark:text-amber-400 hover:bg-amber-500/10 cursor-pointer font-bold uppercase tracking-wider"
            >
              <AlertTriangle className="w-3.5 h-3.5 mr-1" /> View Disclaimer
            </Button>
          )
        }
      />

      {showDisclaimer && (
        <div className="relative group/disclaimer animate-in fade-in slide-in-from-top-4 duration-300">
          <MedDisclaimer />
          <button
            onClick={dismissDisclaimer}
            className="absolute top-4 right-4 p-1 rounded-md text-amber-600/60 hover:text-amber-800 hover:bg-amber-100/40 dark:text-amber-400/60 dark:hover:text-amber-300 dark:hover:bg-amber-950/30 transition-all cursor-pointer font-bold"
            title="Dismiss Advisory"
          >
            <span className="text-xs">×</span>
          </button>
        </div>
      )}

      {/* Vitals Quick Summary Row */}
      <div className="grid grid-cols-2 lg:grid-cols-4 gap-4 animate-in fade-in duration-300">
        {/* Blood Pressure Card */}
        <Card className="border border-border/50 bg-card/65 dark:bg-card/45 backdrop-blur-md rounded-2xl p-4 shadow-sm hover:shadow-md hover:-translate-y-[2px] transition-all duration-300">
          <div className="flex items-center justify-between">
            <span className="text-[10px] font-extrabold text-slate-400 dark:text-slate-500 uppercase tracking-widest">Blood Pressure</span>
            <div className="p-1.5 rounded-lg bg-rose-500/10 text-rose-500 dark:text-rose-400">
              <Heart className="w-3.5 h-3.5" />
            </div>
          </div>
          <div className="mt-2.5">
            <h3 className="text-base font-black tracking-tight text-foreground">
              {latestBp && latestBp.systolic && latestBp.diastolic 
                ? `${latestBp.systolic}/${latestBp.diastolic}` 
                : '—'} <span className="text-[10px] text-muted-foreground font-normal">mmHg</span>
            </h3>
            <p className={`text-[10px] font-bold mt-1.5 flex items-center gap-1 ${getBpStatusColor(getBpClassification(latestBp?.systolic, latestBp?.diastolic))}`}>
              <span className="w-1.5 h-1.5 rounded-full bg-current" />
              {getBpClassification(latestBp?.systolic, latestBp?.diastolic)}
            </p>
          </div>
        </Card>

        {/* Blood Sugar Card */}
        <Card className="border border-border/50 bg-card/65 dark:bg-card/45 backdrop-blur-md rounded-2xl p-4 shadow-sm hover:shadow-md hover:-translate-y-[2px] transition-all duration-300">
          <div className="flex items-center justify-between">
            <span className="text-[10px] font-extrabold text-slate-400 dark:text-slate-500 uppercase tracking-widest">Blood Sugar</span>
            <div className="p-1.5 rounded-lg bg-blue-500/10 text-blue-500 dark:text-blue-400">
              <Activity className="w-3.5 h-3.5" />
            </div>
          </div>
          <div className="mt-2.5">
            <h3 className="text-base font-black tracking-tight text-foreground">
              {latestBloodSugar ? latestBloodSugar : '—'} <span className="text-[10px] text-muted-foreground font-normal">mg/dL</span>
            </h3>
            <p className={`text-[10px] font-bold mt-1.5 flex items-center gap-1 ${getSugarStatusColor(getSugarClassification(latestBloodSugar))}`}>
              <span className="w-1.5 h-1.5 rounded-full bg-current" />
              {getSugarClassification(latestBloodSugar)}
            </p>
          </div>
        </Card>

        {/* Body Weight Card */}
        <Card className="border border-border/50 bg-card/65 dark:bg-card/45 backdrop-blur-md rounded-2xl p-4 shadow-sm hover:shadow-md hover:-translate-y-[2px] transition-all duration-300">
          <div className="flex items-center justify-between">
            <span className="text-[10px] font-extrabold text-slate-400 dark:text-slate-500 uppercase tracking-widest">Body Weight</span>
            <div className="p-1.5 rounded-lg bg-teal-500/10 text-teal-550 dark:text-teal-400">
              <Scale className="w-3.5 h-3.5" />
            </div>
          </div>
          <div className="mt-2.5">
            <h3 className="text-base font-black tracking-tight text-foreground">
              {latestWeight ? latestWeight : '—'} <span className="text-[10px] text-muted-foreground font-normal">kg</span>
            </h3>
            <p className="text-[10px] font-bold text-slate-400 dark:text-slate-500 mt-1.5 flex items-center gap-1">
              <span className="w-1.5 h-1.5 rounded-full bg-current" />
              Latest vital log
            </p>
          </div>
        </Card>

        {/* Hydration / Water Card */}
        <Card className="border border-border/50 bg-card/65 dark:bg-card/45 backdrop-blur-md rounded-2xl p-4 shadow-sm hover:shadow-md hover:-translate-y-[2px] transition-all duration-300">
          <div className="flex items-center justify-between">
            <span className="text-[10px] font-extrabold text-slate-400 dark:text-slate-500 uppercase tracking-widest">Hydration Daily</span>
            <div className="p-1.5 rounded-lg bg-sky-500/10 text-sky-500 dark:text-sky-400">
              <Droplet className="w-3.5 h-3.5" />
            </div>
          </div>
          <div className="mt-2.5">
            <h3 className="text-base font-black tracking-tight text-foreground">
              {waterToday} <span className="text-[10px] text-muted-foreground font-normal">/ 2000 ml</span>
            </h3>
            
            {/* Simple progress bar */}
            <div className="mt-2.5 w-full bg-slate-100 dark:bg-slate-800 rounded-full h-1.5 overflow-hidden">
              <div 
                className="bg-sky-500 h-1.5 rounded-full transition-all duration-500" 
                style={{ width: `${Math.min(100, (waterToday / 2000) * 100)}%` }}
              />
            </div>
          </div>
        </Card>
      </div>

      {/* Row 1: Gauge, Reminders, and Diet Suggestions */}
      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
        {/* Core Stats / Index card */}
        <Card className="border border-border/60 bg-card/65 dark:bg-card/45 backdrop-blur-md shadow-sm hover:shadow-md hover:-translate-y-[2px] transition-all duration-300 flex flex-col justify-between rounded-2xl">
          <CardHeader className="pb-3">
            <CardTitle className="text-[10px] font-extrabold text-slate-450 dark:text-slate-500 uppercase tracking-widest">Health Wellness Index</CardTitle>
          </CardHeader>
          <CardContent className="flex flex-col items-center py-4">
            <HealthScoreGauge score={computedHealthScore} />
            <p className="text-[11px] text-slate-500 dark:text-slate-400 text-center mt-4 max-w-xs leading-normal font-medium">
              Based on normal biomarker bounds extracted from your lab documents and recent symptom history logs.
            </p>
          </CardContent>
        </Card>

        {/* Medication Compliance Reminder Card */}
        <Card className="border border-border/60 bg-card/65 dark:bg-card/45 backdrop-blur-md shadow-sm hover:shadow-md hover:-translate-y-[2px] transition-all duration-300 flex flex-col justify-between rounded-2xl">
          <CardHeader className="flex flex-row items-center justify-between pb-3">
            <CardTitle className="text-[10px] font-extrabold text-slate-500 dark:text-slate-400 uppercase tracking-widest flex items-center gap-1.5">
              <Calendar className="w-4 h-4 text-teal-600 dark:text-teal-400" /> Today's Reminders
            </CardTitle>
            <Link to={ROUTES.MEDICATIONS} className="text-[10px] text-teal-600 dark:text-teal-400 hover:underline font-bold">Manage</Link>
          </CardHeader>
          <CardContent className="space-y-3 max-h-[180px] overflow-y-auto pr-1">
            {medications.length === 0 ? (
              <div className="text-center py-8 text-xs text-slate-400 font-medium">No scheduled medication checklists found.</div>
            ) : (
              medications.map((med) => (
                <div
                  key={med.uuid}
                  onClick={() => toggleMedication(med.uuid)}
                  className="flex items-center justify-between p-3 border border-border/40 dark:border-border/10 rounded-xl cursor-pointer hover:bg-teal-500/5 dark:hover:bg-teal-500/10 hover:border-teal-500/20 transition-all duration-200"
                >
                  <div className="min-w-0">
                    <p className={`text-xs font-bold truncate ${!med.is_active ? 'line-through text-slate-400 dark:text-slate-500' : 'text-slate-800 dark:text-slate-200'}`}>
                      {med.medication_name}
                    </p>
                    <p className="text-[10px] text-slate-400 dark:text-slate-500 mt-0.5 font-medium">
                      {med.dosage} • {med.frequency} • {med.reminder_time}
                    </p>
                  </div>
                  <div>
                    {!med.is_active ? (
                      <CheckSquare className="w-4.5 h-4.5 text-emerald-500 shrink-0" />
                    ) : (
                      <Square className="w-4.5 h-4.5 text-slate-300 dark:text-slate-500 shrink-0" />
                    )}
                  </div>
                </div>
              ))
            )}
          </CardContent>
        </Card>

        {/* Nutrition Suggestions Card */}
        <Card className="border border-border/60 bg-card/65 dark:bg-card/45 backdrop-blur-md shadow-sm hover:shadow-md hover:-translate-y-[2px] transition-all duration-300 flex flex-col justify-between rounded-2xl md:col-span-2 lg:col-span-1">
          <CardHeader className="pb-2">
            <CardTitle className="text-[10px] font-extrabold text-slate-500 dark:text-slate-400 uppercase tracking-widest flex items-center gap-1.5">
              <Apple className="w-4 h-4 text-emerald-600 dark:text-emerald-400" /> Clinical Diet Insights
            </CardTitle>
          </CardHeader>
          <CardContent className="space-y-3.5 pr-1 pb-4 flex-1 flex flex-col justify-between">
            {isLoadingSuggestions ? (
              <div className="text-center py-6 text-xs text-slate-400 font-medium">Compiling dynamic menu...</div>
            ) : (
              <div className="space-y-3.5 flex-1 flex flex-col justify-between">
                <div className="space-y-3.5">
                  <div>
                    <h4 className="text-[9px] font-extrabold text-emerald-600 dark:text-emerald-400 uppercase tracking-widest">Recommended Foods</h4>
                    <div className="flex flex-wrap gap-1.5 mt-2">
                      {dietSuggestions.recommended_foods?.slice(0, 4).map((food, idx) => (
                        <span key={idx} className="text-[10px] font-bold bg-emerald-500/10 dark:bg-emerald-500/15 border border-emerald-500/20 dark:border-emerald-500/30 text-emerald-600 dark:text-emerald-400 px-2.5 py-0.5 rounded-lg select-none animate-in fade-in duration-200">
                          {food}
                        </span>
                      ))}
                    </div>
                  </div>
                  <div>
                    <h4 className="text-[9px] font-extrabold text-red-600 dark:text-red-400 uppercase tracking-widest">Foods to Avoid</h4>
                    <div className="flex flex-wrap gap-1.5 mt-2">
                      {dietSuggestions.avoid_foods?.slice(0, 4).map((food, idx) => (
                        <span key={idx} className="text-[10px] font-bold bg-red-500/10 dark:bg-red-500/15 border border-red-500/20 dark:border-red-500/30 text-red-600 dark:text-red-400 px-2.5 py-0.5 rounded-lg select-none animate-in fade-in duration-200">
                          {food}
                        </span>
                      ))}
                    </div>
                  </div>
                </div>
                <div className="pt-2.5 border-t border-border/60 mt-3">
                  <p className="text-[10.5px] font-semibold text-slate-500 dark:text-slate-400 italic leading-relaxed">
                    "{dietSuggestions.advice}"
                  </p>
                </div>
              </div>
            )}
          </CardContent>
        </Card>
      </div>

      {/* Row 2: Logging and Trackers */}
      <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
        {/* Diet Tracker Card */}
        <Card className="border border-border/60 bg-card/65 dark:bg-card/45 backdrop-blur-md shadow-sm hover:shadow-md hover:-translate-y-[2px] transition-all duration-300 rounded-2xl">
          <CardHeader className="pb-3 border-b border-border/40">
            <CardTitle className="text-[10px] font-extrabold text-slate-500 dark:text-slate-400 uppercase tracking-widest flex items-center justify-between">
              <span>Diet Tracker</span>
              <span className="text-[10px] font-bold text-teal-600 dark:text-teal-400 font-mono">
                Today: {caloriesToday} kcal / {waterToday} ml
              </span>
            </CardTitle>
          </CardHeader>
          <form onSubmit={handleLogDiet}>
            <CardContent className="space-y-3.5 pt-4">
              <div className="grid grid-cols-2 gap-3">
                <div className="space-y-1">
                  <Label className="text-[9.5px] font-extrabold text-slate-500 dark:text-slate-400 uppercase tracking-wider">Meal Type</Label>
                  <Select onValueChange={(val) => setMealType(val)} value={mealType}>
                    <SelectTrigger className="w-full text-xs h-8.5 rounded-lg font-medium">
                      <SelectValue placeholder="Select" />
                    </SelectTrigger>
                    <SelectContent className="bg-popover text-popover-foreground border border-border">
                      <SelectItem value="Breakfast" className="text-xs py-1.5 cursor-pointer">Breakfast</SelectItem>
                      <SelectItem value="Lunch" className="text-xs py-1.5 cursor-pointer">Lunch</SelectItem>
                      <SelectItem value="Dinner" className="text-xs py-1.5 cursor-pointer">Dinner</SelectItem>
                      <SelectItem value="Snack" className="text-xs py-1.5 cursor-pointer">Snack</SelectItem>
                      <SelectItem value="Water" className="text-xs py-1.5 cursor-pointer">Water Only</SelectItem>
                    </SelectContent>
                  </Select>
                </div>
                <div className="space-y-1">
                  <Label className="text-[9.5px] font-extrabold text-slate-500 dark:text-slate-400 uppercase tracking-wider">Water (ml)</Label>
                  <Input
                    type="number"
                    placeholder="e.g. 250"
                    value={waterMl}
                    onChange={(e) => setWaterMl(e.target.value)}
                    className="text-xs h-8.5 rounded-lg border-border bg-card font-medium"
                  />
                </div>
              </div>

              {mealType !== 'Water' && (
                <div className="grid grid-cols-2 gap-3 animate-in fade-in slide-in-from-top-1.5 duration-200">
                  <div className="space-y-1">
                    <Label className="text-[9.5px] font-extrabold text-slate-500 dark:text-slate-400 uppercase tracking-wider">Food Name</Label>
                    <Input
                      type="text"
                      placeholder="e.g. Oatmeal"
                      value={foodName}
                      onChange={(e) => setFoodName(e.target.value)}
                      className="text-xs h-8.5 rounded-lg border-border bg-card font-medium"
                    />
                  </div>
                  <div className="space-y-1">
                    <Label className="text-[9.5px] font-extrabold text-slate-500 dark:text-slate-400 uppercase tracking-wider">Calories (kcal)</Label>
                    <Input
                      type="number"
                      placeholder="e.g. 350"
                      value={calories}
                      onChange={(e) => setCalories(e.target.value)}
                      className="text-xs h-8.5 rounded-lg border-border bg-card font-medium"
                    />
                  </div>
                </div>
              )}

              <Button
                type="submit"
                className="w-full bg-teal-600 hover:bg-teal-700 dark:bg-teal-500 dark:hover:bg-teal-400 text-white dark:text-slate-950 text-xs h-8.5 font-extrabold uppercase tracking-wider rounded-lg transition-all cursor-pointer shadow-sm hover:shadow-md border border-teal-600 dark:border-teal-500 active:scale-[0.99]"
                disabled={submittingDiet}
              >
                {submittingDiet ? 'Saving Log...' : 'Log Nutrition'}
              </Button>
            </CardContent>
          </form>
        </Card>

        {/* Health Metric Logger Card */}
        <Card className="border border-border/60 bg-card/65 dark:bg-card/45 backdrop-blur-md shadow-sm hover:shadow-md hover:-translate-y-[2px] transition-all duration-300 rounded-2xl flex flex-col justify-between">
          <CardHeader className="pb-3 border-b border-border/40">
            <CardTitle className="text-[10px] font-extrabold text-slate-500 dark:text-slate-400 uppercase tracking-widest">
              Log Vitals
            </CardTitle>
          </CardHeader>
          <form onSubmit={handleLogMetric} className="flex-grow flex flex-col justify-between">
            <CardContent className="space-y-3.5 pt-4 flex-grow flex flex-col justify-between">
              <div className="grid grid-cols-2 gap-3">
                <div className="space-y-1">
                  <Label className="text-[9.5px] font-extrabold text-slate-500 dark:text-slate-400 uppercase tracking-wider">Indicator</Label>
                  <Select onValueChange={(val) => setMetricName(val)} value={metricName}>
                    <SelectTrigger className="w-full text-xs h-8.5 rounded-lg font-medium">
                      <SelectValue placeholder="Select" />
                    </SelectTrigger>
                    <SelectContent className="bg-popover text-popover-foreground border border-border">
                      <SelectItem value="Weight" className="text-xs py-1.5 cursor-pointer">Weight (kg)</SelectItem>
                      <SelectItem value="Blood Sugar" className="text-xs py-1.5 cursor-pointer">Blood Sugar (mg/dL)</SelectItem>
                      <SelectItem value="BP_Systolic" className="text-xs py-1.5 cursor-pointer">BP - Systolic (mmHg)</SelectItem>
                      <SelectItem value="BP_Diastolic" className="text-xs py-1.5 cursor-pointer">BP - Diastolic (mmHg)</SelectItem>
                    </SelectContent>
                  </Select>
                </div>
                <div className="space-y-1">
                  <Label className="text-[9.5px] font-extrabold text-slate-500 dark:text-slate-400 uppercase tracking-wider">Value</Label>
                  <Input
                    type="number"
                    placeholder="e.g. 70"
                    value={metricValue}
                    onChange={(e) => setMetricValue(e.target.value)}
                    className="text-xs h-8.5 rounded-lg border-border bg-card font-medium"
                  />
                </div>
              </div>

              <Button
                type="submit"
                className="w-full bg-teal-600 hover:bg-teal-700 dark:bg-teal-500 dark:hover:bg-teal-400 text-white dark:text-slate-950 text-xs h-8.5 font-extrabold uppercase tracking-wider rounded-lg transition-all cursor-pointer shadow-sm hover:shadow-md border border-teal-600 dark:border-teal-500 mt-4 active:scale-[0.99]"
                disabled={submittingMetric}
              >
                {submittingMetric ? 'Saving Vitals...' : 'Log Vitals'}
              </Button>
            </CardContent>
          </form>
        </Card>
      </div>

      {/* Row 3: Visualizations Panel */}
      <div className="space-y-4 pt-4 border-t border-border/40">
        <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3 pb-2">
          <h2 className="text-[10px] font-extrabold text-slate-500 dark:text-slate-400 uppercase tracking-widest">Visualizations & Analytics</h2>
          
          <div className="flex items-center gap-2">
            <span className="text-[10px] font-extrabold text-slate-500 dark:text-slate-400 uppercase tracking-wider">Timeframe:</span>
            <Select onValueChange={(val) => setTimeframe(val)} value={timeframe}>
              <SelectTrigger className="w-32 text-xs h-7 rounded-lg bg-card text-card-foreground border border-border font-medium">
                <SelectValue placeholder="Select" />
              </SelectTrigger>
              <SelectContent className="bg-popover text-popover-foreground border border-border">
                <SelectItem value="Week" className="text-xs py-1.5 cursor-pointer">Last 7 Days</SelectItem>
                <SelectItem value="Month" className="text-xs py-1.5 cursor-pointer">Last 30 Days</SelectItem>
                <SelectItem value="Year" className="text-xs py-1.5 cursor-pointer">Last Year</SelectItem>
                <SelectItem value="All" className="text-xs py-1.5 cursor-pointer">All Time</SelectItem>
              </SelectContent>
            </Select>
          </div>
        </div>

        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6 w-full animate-in fade-in duration-300">
          <BiomarkerTrendChart data={formattedWeightMetrics} />
          <BloodSugarTrendChart data={formattedBloodSugarMetrics} />
          <BpTrendChart data={formattedBpMetrics} />
          <DietTrendChart data={formattedDietMetrics} />
          <UrgencyDistributionChart data={urgencyChartData} />
        </div>
      </div>
    </div>
  );
}
