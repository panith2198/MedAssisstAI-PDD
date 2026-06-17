import React, { useState } from 'react';
import PageHeader from '../../components/shared/PageHeader';
import { useHistory } from '../../hooks/useHistory';
import { Card, CardHeader, CardTitle, CardContent } from '../../components/ui/card';
import { Button } from '../../components/ui/button';
import { Input } from '../../components/ui/input';
import { Select, SelectTrigger, SelectValue, SelectContent, SelectItem } from '../../components/ui/select';
import { Popover, PopoverContent, PopoverTrigger } from '../../components/ui/popover';
import { Calendar } from '../../components/ui/calendar';
import { format } from 'date-fns';
import { cn } from '../../lib/utils';
import BiomarkerTrendChart from '../../components/charts/BiomarkerTrendChart';
import BloodSugarTrendChart from '../../components/charts/BloodSugarTrendChart';
import BpTrendChart from '../../components/charts/BpTrendChart';
import {
  Pagination,
  PaginationContent,
  PaginationItem,
  PaginationLink,
  PaginationNext,
  PaginationPrevious,
} from '../../components/ui/pagination';
import { 
  Heart, Calendar as CalendarIcon, Activity, Clock, ArrowLeft,
  ChevronRight, Sparkles, RotateCcw
} from 'lucide-react';
import { Link } from 'react-router-dom';
import { ROUTES } from '../../config/routes';

export default function MetricLogsPage() {
  const { healthMetrics, isLoadingMetrics } = useHistory();
  const [filterType, setFilterType] = useState('All');

  // Filters state
  const [timeframe, setTimeframe] = useState('All');
  const [selectedDate, setSelectedDate] = useState('');
  const [selectedMonth, setSelectedMonth] = useState('All');
  const [selectedYear, setSelectedYear] = useState('All');
  const [calendarOpen, setCalendarOpen] = useState(false);

  // Safe local parser for YYYY-MM-DD strings to avoid browser-specific timezone/parsing bugs
  const parseDateString = (dateStr) => {
    if (!dateStr) return undefined;
    const [year, month, day] = dateStr.split('-').map(Number);
    return new Date(year, month - 1, day);
  };
  const [currentPage, setCurrentPage] = useState(1);
  const itemsPerPage = 8;

  // Reset filters
  const handleResetFilters = () => {
    setTimeframe('All');
    setSelectedDate('');
    setSelectedMonth('All');
    setSelectedYear('All');
    setCurrentPage(1);
  };

  // Sort: newest first
  const sortedMetrics = [...healthMetrics].sort((a, b) => {
    return new Date(b.log_date || b.created_at) - new Date(a.log_date || a.created_at);
  });

  // Filter logs based on selection
  const filteredMetrics = sortedMetrics.filter(m => {
    // 1. Tab category filter
    if (filterType === 'Weight' && m.metric_name !== 'Weight') return false;
    if (filterType === 'Blood Sugar' && m.metric_name !== 'Blood Sugar') return false;
    if (filterType === 'Blood Pressure' && !m.metric_name.startsWith('BP_')) return false;

    const logDateStr = m.log_date || m.created_at?.slice(0, 10) || '';
    if (!logDateStr) return false;
    
    const logDate = new Date(logDateStr);
    const logYear = logDate.getFullYear().toString();
    const logMonth = (logDate.getMonth() + 1).toString();
    
    // 2. Timeframe
    if (timeframe !== 'All') {
      const now = new Date();
      let diffDays = 0;
      if (timeframe === 'Week') diffDays = 7;
      if (timeframe === 'Month') diffDays = 30;
      if (timeframe === 'Year') diffDays = 365;
      
      const cutoff = new Date();
      cutoff.setDate(now.getDate() - diffDays);
      if (logDate < cutoff) return false;
    }
    
    // 3. Specific Date
    if (selectedDate && logDateStr !== selectedDate) {
      return false;
    }
    
    // 4. Specific Month
    if (selectedMonth !== 'All' && logMonth !== selectedMonth) {
      return false;
    }
    
    // 5. Specific Year
    if (selectedYear !== 'All' && logYear !== selectedYear) {
      return false;
    }
    
    return true;
  });

  // Extract latest metrics (absolute latest from complete records)
  const getLatestMetricValue = (name) => {
    const list = healthMetrics.filter(m => m.metric_name === name);
    if (list.length === 0) return null;
    const sorted = [...list].sort((a, b) => new Date(b.log_date) - new Date(a.log_date));
    return sorted[0].metric_value;
  };

  const latestWeight = getLatestMetricValue('Weight');
  const latestBloodSugar = getLatestMetricValue('Blood Sugar');
  const latestSystolic = getLatestMetricValue('BP_Systolic');
  const latestDiastolic = getLatestMetricValue('BP_Diastolic');

  // Format filtered metrics for each chart type (grouped by date to display the latest daily log)
  const weightGroups = {};
  filteredMetrics.forEach(m => {
    if (m.metric_name === 'Weight') {
      const dateStr = m.log_date || '';
      if (!dateStr) return;
      weightGroups[dateStr] = {
        date: dateStr.slice(5),
        value: m.metric_value,
        rawDate: dateStr
      };
    }
  });
  const weightChartData = Object.values(weightGroups)
    .sort((a, b) => a.rawDate.localeCompare(b.rawDate));

  const sugarGroups = {};
  filteredMetrics.forEach(m => {
    if (m.metric_name === 'Blood Sugar') {
      const dateStr = m.log_date || '';
      if (!dateStr) return;
      sugarGroups[dateStr] = {
        date: dateStr.slice(5),
        value: m.metric_value,
        rawDate: dateStr
      };
    }
  });
  const bloodSugarChartData = Object.values(sugarGroups)
    .sort((a, b) => a.rawDate.localeCompare(b.rawDate));

  const bpGroups = {};
  filteredMetrics.forEach(m => {
    if (m.metric_name === 'BP_Systolic' || m.metric_name === 'BP_Diastolic') {
      const dateKey = m.log_date || '';
      if (!bpGroups[dateKey]) {
        bpGroups[dateKey] = { rawDate: dateKey, date: dateKey ? dateKey.slice(5) : '' };
      }
      if (m.metric_name === 'BP_Systolic') {
        bpGroups[dateKey].systolic = m.metric_value;
      } else {
        bpGroups[dateKey].diastolic = m.metric_value;
      }
    }
  });
  const bpChartData = Object.values(bpGroups)
    .sort((a, b) => a.rawDate.localeCompare(b.rawDate));

  // Pagination slicing
  const totalPages = Math.ceil(filteredMetrics.length / itemsPerPage);
  const startIndex = (currentPage - 1) * itemsPerPage;
  const paginatedMetrics = filteredMetrics.slice(startIndex, startIndex + itemsPerPage);

  const getMetricIcon = (name) => {
    if (name.startsWith('BP_')) {
      return <Heart className="w-4.5 h-4.5" />;
    }
    if (name === 'Blood Sugar') {
      return <Activity className="w-4.5 h-4.5" />;
    }
    return <Sparkles className="w-4.5 h-4.5" />;
  };

  const getMetricIconWrapperStyle = (name) => {
    if (name.startsWith('BP_')) {
      return 'bg-rose-50 border-rose-100/60 dark:bg-rose-950/20 dark:border-rose-900/30 text-rose-500 dark:text-rose-455';
    }
    if (name === 'Blood Sugar') {
      return 'bg-indigo-50 border-indigo-100/60 dark:bg-indigo-950/20 dark:border-indigo-900/30 text-indigo-500 dark:text-indigo-400';
    }
    return 'bg-teal-50 border-teal-100/60 dark:bg-teal-950/20 dark:border-teal-900/30 text-teal-600 dark:text-teal-400';
  };

  const getMetricUnit = (name) => {
    if (name === 'Weight') return 'kg';
    if (name === 'Blood Sugar') return 'mg/dL';
    if (name.startsWith('BP_')) return 'mmHg';
    return '';
  };

  const getCleanMetricName = (name) => {
    if (name === 'BP_Systolic') return 'Blood Pressure (Systolic)';
    if (name === 'BP_Diastolic') return 'Blood Pressure (Diastolic)';
    return name;
  };

  const getMetricBorder = (name) => {
    if (name.startsWith('BP_')) return 'border-l-4 border-rose-500';
    if (name === 'Blood Sugar') return 'border-l-4 border-indigo-500';
    return 'border-l-4 border-teal-600';
  };

  const getMetricBadgeStyle = (name) => {
    if (name.startsWith('BP_')) {
      return 'bg-rose-500/10 dark:bg-rose-500/15 border border-rose-500/20 dark:border-rose-500/30 text-rose-600 dark:text-rose-400';
    }
    if (name === 'Blood Sugar') {
      return 'bg-indigo-500/10 dark:bg-indigo-500/15 border border-indigo-500/20 dark:border-indigo-500/30 text-indigo-600 dark:text-indigo-400';
    }
    return 'bg-teal-500/10 dark:bg-teal-500/15 border border-teal-500/20 dark:border-teal-500/30 text-teal-600 dark:text-teal-400';
  };

  const getMetricBadgeLabel = (name) => {
    if (name.startsWith('BP_')) return 'BP';
    if (name === 'Blood Sugar') return 'Glucose';
    return name;
  };

  return (
    <div className="space-y-6 pb-12">
      {/* Page Header */}
      <div className="space-y-3">
        <div className="flex items-center gap-1.5 text-xs text-zinc-450 dark:text-zinc-500 font-semibold select-none">
          <Link to={ROUTES.DASHBOARD} className="hover:text-teal-600 dark:hover:text-teal-400 transition-colors">Dashboard</Link>
          <span className="text-[10px] text-zinc-300 dark:text-zinc-700">&gt;</span>
          <span className="text-zinc-700 dark:text-zinc-300 font-black">Health Metrics</span>
        </div>

        <div className="flex items-center gap-3">
          <Link 
            to={ROUTES.DASHBOARD} 
            className="flex h-9 w-9 items-center justify-center rounded-lg border border-teal-150/40 dark:border-teal-900/30 bg-teal-50/20 dark:bg-teal-950/20 hover:bg-teal-600 hover:text-white dark:hover:bg-teal-600 dark:hover:text-white text-teal-600 dark:text-teal-400 transition-all duration-200 shrink-0 shadow-sm"
          >
            <ArrowLeft className="w-4 h-4" />
          </Link>
          <h1 className="text-xl md:text-2xl font-black tracking-tight text-zinc-900 dark:text-white leading-none">
            Physiological Indicators & Metrics
          </h1>
        </div>
        
        <div className="border-b border-zinc-100 dark:border-zinc-850/60 pb-3" />
      </div>

      {/* Advanced Filter Panel */}
      <Card className="border-zinc-200/60 dark:border-zinc-800/80 bg-card/50 backdrop-blur-sm shadow-sm rounded-2xl p-4">
        <div className="flex flex-wrap items-end gap-4">
          {/* Timeframe */}
          <div className="flex-1 min-w-[150px] space-y-1.5">
            <label className="text-[10px] font-extrabold text-zinc-450 dark:text-zinc-500 uppercase tracking-wider">Quick range</label>
            <Select onValueChange={(val) => { setTimeframe(val); setCurrentPage(1); }} value={timeframe}>
              <SelectTrigger className="w-full text-xs h-9 rounded-lg bg-card text-card-foreground border border-border">
                <SelectValue placeholder="Select timeframe" />
              </SelectTrigger>
              <SelectContent className="bg-popover text-popover-foreground border border-border">
                <SelectItem value="All" className="text-xs cursor-pointer">All Time</SelectItem>
                <SelectItem value="Week" className="text-xs cursor-pointer">Last 7 Days</SelectItem>
                <SelectItem value="Month" className="text-xs cursor-pointer">Last 30 Days</SelectItem>
                <SelectItem value="Year" className="text-xs cursor-pointer">Last Year</SelectItem>
              </SelectContent>
            </Select>
          </div>

          {/* Specific Date */}
          <div className="flex-1 min-w-[150px] space-y-1.5">
            <label className="text-[10px] font-extrabold text-zinc-450 dark:text-zinc-500 uppercase tracking-wider">Specific Date</label>
            <Popover open={calendarOpen} onOpenChange={setCalendarOpen}>
              <PopoverTrigger asChild>
                <Button
                  variant="outline"
                  className={cn(
                    "w-full h-9 px-3 text-left font-normal border-border rounded-lg text-xs justify-start relative bg-card hover:bg-teal-50/50 dark:hover:bg-teal-950/30 hover:text-teal-600 dark:hover:text-teal-400 hover:border-teal-500/20 transition-colors",
                    !selectedDate && "text-zinc-500 dark:text-zinc-400"
                  )}
                >
                  <CalendarIcon className="mr-2 h-4 w-4 text-zinc-400" />
                  {selectedDate ? (
                    format(parseDateString(selectedDate), "PPP")
                  ) : (
                    <span>Pick a date</span>
                  )}
                </Button>
              </PopoverTrigger>
              <PopoverContent className="w-auto p-0 bg-popover text-popover-foreground border border-border rounded-lg shadow-md" align="start">
                <Calendar
                  mode="single"
                  selected={selectedDate ? parseDateString(selectedDate) : undefined}
                  onSelect={(date) => {
                    if (date) {
                      const offset = date.getTimezoneOffset();
                      const adjusted = new Date(date.getTime() - offset * 60 * 1000);
                      const formatted = adjusted.toISOString().split('T')[0];
                      setSelectedDate(formatted);
                      setCurrentPage(1);
                      setCalendarOpen(false);
                    } else {
                      setSelectedDate('');
                      setCurrentPage(1);
                      setCalendarOpen(false);
                    }
                  }}
                  disabled={(date) => date > new Date()}
                  initialFocus
                />
              </PopoverContent>
            </Popover>
          </div>

          {/* Month */}
          <div className="flex-1 min-w-[155px] space-y-1.5">
            <label className="text-[10px] font-extrabold text-zinc-450 dark:text-zinc-500 uppercase tracking-wider">Month</label>
            <Select onValueChange={(val) => { setSelectedMonth(val); setCurrentPage(1); }} value={selectedMonth}>
              <SelectTrigger className="w-full text-xs h-9 rounded-lg bg-card text-card-foreground border border-border">
                <SelectValue placeholder="All Months" />
              </SelectTrigger>
              <SelectContent className="bg-popover text-popover-foreground border border-border">
                <SelectItem value="All" className="text-xs cursor-pointer">All Months</SelectItem>
                {['January', 'February', 'March', 'April', 'May', 'June', 'July', 'August', 'September', 'October', 'November', 'December'].map((m, idx) => (
                  <SelectItem key={m} value={(idx + 1).toString()} className="text-xs cursor-pointer">{m}</SelectItem>
                ))}
              </SelectContent>
            </Select>
          </div>

          {/* Year */}
          <div className="flex-1 min-w-[120px] space-y-1.5">
            <label className="text-[10px] font-extrabold text-zinc-450 dark:text-zinc-500 uppercase tracking-wider">Year</label>
            <Select onValueChange={(val) => { setSelectedYear(val); setCurrentPage(1); }} value={selectedYear}>
              <SelectTrigger className="w-full text-xs h-9 rounded-lg bg-card text-card-foreground border border-border">
                <SelectValue placeholder="All Years" />
              </SelectTrigger>
              <SelectContent className="bg-popover text-popover-foreground border border-border">
                <SelectItem value="All" className="text-xs cursor-pointer">All Years</SelectItem>
                <SelectItem value="2026" className="text-xs cursor-pointer">2026</SelectItem>
                <SelectItem value="2025" className="text-xs cursor-pointer">2025</SelectItem>
                <SelectItem value="2024" className="text-xs cursor-pointer">2024</SelectItem>
              </SelectContent>
            </Select>
          </div>

          {/* Reset button */}
          <Button 
            variant="outline" 
            onClick={handleResetFilters}
            className="h-9 px-3.5 border-border rounded-lg text-zinc-500 dark:text-zinc-400 hover:bg-teal-50/50 dark:hover:bg-teal-950/30 hover:text-teal-600 dark:hover:text-teal-400 hover:border-teal-500/20 transition-colors shrink-0 text-xs font-semibold gap-1.5 cursor-pointer"
          >
            <RotateCcw className="w-3.5 h-3.5" /> Clear
          </Button>
        </div>
      </Card>

      {/* Summary Cards */}
      <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
        <Card className="border-zinc-200/60 dark:border-zinc-800/80 bg-gradient-to-br from-card to-muted/30 shadow-sm rounded-2xl min-h-[115px] flex flex-col justify-between hover:-tranzinc-y-1 hover:shadow-md transition-all duration-300 hover:border-teal-500/20">
          <CardHeader className="pb-2 pt-4 px-4 flex flex-row items-center justify-between space-y-0">
            <CardTitle className="text-[10px] font-extrabold text-zinc-400 dark:text-zinc-550 uppercase tracking-wider">
              Latest Weight Log
            </CardTitle>
            <div className="flex h-7 w-7 items-center justify-center rounded-lg bg-teal-50 dark:bg-teal-950/30 text-teal-600 border border-teal-100/20 dark:border-teal-900/20 shrink-0">
              <Sparkles className="w-3.5 h-3.5" />
            </div>
          </CardHeader>
          <CardContent className="pb-4 px-4">
            {latestWeight ? (
              <p className="text-2xl font-black text-zinc-805 dark:text-white leading-none">{latestWeight} <span className="text-xs font-semibold text-zinc-400 dark:text-zinc-500">kg</span></p>
            ) : (
              <p className="text-sm font-semibold text-zinc-400 dark:text-zinc-500">No Weight logged</p>
            )}
            <p className="text-[9px] text-zinc-400 dark:text-zinc-500 mt-1.5 font-medium">Updated from patient clinical records</p>
          </CardContent>
        </Card>

        <Card className="border-zinc-200/60 dark:border-zinc-800/80 bg-gradient-to-br from-card to-muted/30 shadow-sm rounded-2xl min-h-[115px] flex flex-col justify-between hover:-tranzinc-y-1 hover:shadow-md transition-all duration-300 hover:border-teal-500/20">
          <CardHeader className="pb-2 pt-4 px-4 flex flex-row items-center justify-between space-y-0">
            <CardTitle className="text-[10px] font-extrabold text-zinc-400 dark:text-zinc-555 uppercase tracking-wider">
              Latest Blood Sugar
            </CardTitle>
            <div className="flex h-7 w-7 items-center justify-center rounded-lg bg-indigo-50 dark:bg-indigo-950/30 text-indigo-500 border border-indigo-100/20 dark:border-indigo-900/20 shrink-0">
              <Activity className="w-3.5 h-3.5" />
            </div>
          </CardHeader>
          <CardContent className="pb-4 px-4">
            {latestBloodSugar ? (
              <p className="text-2xl font-black text-zinc-805 dark:text-white leading-none">{latestBloodSugar} <span className="text-xs font-semibold text-zinc-400 dark:text-zinc-500">mg/dL</span></p>
            ) : (
              <p className="text-sm font-semibold text-zinc-400 dark:text-zinc-500">No Blood Sugar logged</p>
            )}
            <p className="text-[9px] text-zinc-400 dark:text-zinc-500 mt-1.5 font-medium">Fasting/postprandial indicators</p>
          </CardContent>
        </Card>

        <Card className="border-zinc-200/60 dark:border-zinc-800/80 bg-gradient-to-br from-card to-muted/30 shadow-sm rounded-2xl min-h-[115px] flex flex-col justify-between hover:-tranzinc-y-1 hover:shadow-md transition-all duration-300 hover:border-teal-500/20">
          <CardHeader className="pb-2 pt-4 px-4 flex flex-row items-center justify-between space-y-0">
            <CardTitle className="text-[10px] font-extrabold text-zinc-400 dark:text-zinc-555 uppercase tracking-wider">
              Latest Blood Pressure
            </CardTitle>
            <div className="flex h-7 w-7 items-center justify-center rounded-lg bg-rose-50 dark:bg-rose-950/30 text-rose-500 border border-rose-100/20 dark:border-rose-900/20 shrink-0">
              <Heart className="w-3.5 h-3.5" />
            </div>
          </CardHeader>
          <CardContent className="pb-4 px-4">
            {latestSystolic && latestDiastolic ? (
              <p className="text-2xl font-black text-zinc-850 dark:text-white leading-none">{latestSystolic}/{latestDiastolic} <span className="text-xs font-semibold text-zinc-400 dark:text-zinc-500">mmHg</span></p>
            ) : (
              <p className="text-sm font-semibold text-zinc-400 dark:text-zinc-500">No BP logs found</p>
            )}
            <p className="text-[9px] text-zinc-400 dark:text-zinc-500 mt-1.5 font-medium">Systolic / Diastolic range</p>
          </CardContent>
        </Card>
      </div>

      {/* Interactive Tabs */}
      <div className="overflow-x-auto max-w-full w-fit rounded-lg scrollbar-none border border-zinc-200/60 dark:border-zinc-800/80 bg-zinc-100/50 dark:bg-zinc-900/40 p-1 select-none shadow-sm">
        <div className="flex gap-1 whitespace-nowrap">
          {['All', 'Weight', 'Blood Sugar', 'Blood Pressure'].map((tab) => (
            <button
              key={tab}
              onClick={() => { setFilterType(tab); setCurrentPage(1); }}
              className={`px-3 py-1.5 text-xs font-bold rounded-lg transition-all duration-155 cursor-pointer ${
                filterType === tab 
                  ? 'bg-teal-600 text-white shadow-sm' 
                  : 'text-zinc-500 hover:text-teal-600 hover:bg-teal-50/50 dark:text-zinc-400 dark:hover:text-teal-400 dark:hover:bg-teal-950/20'
              }`}
            >
              {tab}
            </button>
          ))}
        </div>
      </div>

      {/* Biomarker Diagnostic Charts Rendering based on Tabs */}
      <div className="space-y-6">
        {filterType === 'All' && (
          <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
            {weightChartData.length > 0 && <BiomarkerTrendChart data={weightChartData} />}
            {bloodSugarChartData.length > 0 && <BloodSugarTrendChart data={bloodSugarChartData} />}
          </div>
        )}
        {filterType === 'Weight' && weightChartData.length > 0 && (
          <Card className="p-4 border-zinc-200/60 dark:border-zinc-800/80 bg-card shadow-sm rounded-2xl">
            <BiomarkerTrendChart data={weightChartData} />
          </Card>
        )}
        {filterType === 'Blood Sugar' && bloodSugarChartData.length > 0 && (
          <Card className="p-4 border-zinc-200/60 dark:border-zinc-800/80 bg-card shadow-sm rounded-2xl">
            <BloodSugarTrendChart data={bloodSugarChartData} />
          </Card>
        )}
        {filterType === 'Blood Pressure' && bpChartData.length > 0 && (
          <Card className="p-4 border-zinc-200/60 dark:border-zinc-800/80 bg-card shadow-sm rounded-2xl">
            <BpTrendChart data={bpChartData} />
          </Card>
        )}
      </div>

      {/* History Log List */}
      <Card className="border-zinc-200/60 dark:border-zinc-800/80 bg-card shadow-sm rounded-2xl overflow-hidden">
        <CardHeader className="pb-4 pt-5 px-6 border-b border-zinc-100 dark:border-zinc-800/60 bg-muted/20">
          <div className="flex items-center justify-between">
            <CardTitle className="text-xs font-extrabold text-zinc-450 dark:text-zinc-500 uppercase tracking-wider flex items-center gap-1.5">
              <CalendarIcon className="w-4 h-4 text-teal-600 dark:text-teal-400" /> Biomarker Log Entries
            </CardTitle>
            <span className="text-[10px] font-extrabold text-teal-600 dark:text-teal-400 bg-teal-500/10 dark:bg-teal-500/15 border border-teal-500/20 dark:border-teal-500/30 px-2.5 py-1 rounded-md select-none tracking-wider uppercase">
              {filteredMetrics.length} Logged
            </span>
          </div>
        </CardHeader>
        <CardContent className="divide-y divide-zinc-100 dark:divide-zinc-850 p-0 flex flex-col justify-between min-h-[300px]">
          <div>
            {isLoadingMetrics ? (
              <div className="flex items-center justify-center py-20 text-zinc-400 bg-muted/5">
                <span className="text-xs font-semibold">Retrieving health metrics...</span>
              </div>
            ) : paginatedMetrics.length === 0 ? (
              <div className="flex flex-col items-center justify-center py-16 px-4 text-center bg-muted/5">
                <div className="flex h-12 w-12 items-center justify-center rounded-2xl bg-teal-50 dark:bg-teal-950/20 text-teal-600 dark:text-teal-400 border border-teal-150/50 dark:border-teal-900/30 mb-4 animate-pulse">
                  <Activity className="w-6 h-6" />
                </div>
                <h3 className="text-sm font-bold text-zinc-850 dark:text-zinc-200">No Biomarkers Found</h3>
                <p className="text-[11px] text-zinc-500 dark:text-zinc-400 mt-1.5 max-w-xs leading-normal font-semibold">
                  No health logs match your current filters. Clear filters to see all entries.
                </p>
                <Button 
                  onClick={handleResetFilters}
                  size="sm" 
                  className="mt-4 bg-teal-600 hover:bg-teal-700 dark:bg-teal-500 dark:hover:bg-teal-400 text-white dark:text-zinc-950 font-bold text-xs h-8 px-4 rounded-lg transition-all duration-205 shadow-sm hover:shadow-md border border-teal-600 dark:border-teal-500 cursor-pointer"
                >
                  Reset Filters
                </Button>
              </div>
            ) : (
              paginatedMetrics.map((log, idx) => (
                <div
                  key={log.uuid || idx}
                  className={`flex items-center justify-between p-4 pl-5 hover:bg-muted/20 transition-all duration-200 ${getMetricBorder(log.metric_name)}`}
                >
                  <div className="flex items-center gap-4 min-w-0">
                    <div className={`flex h-10 w-10 items-center justify-center rounded-xl border shrink-0 shadow-sm transition-all ${getMetricIconWrapperStyle(log.metric_name)}`}>
                      {getMetricIcon(log.metric_name)}
                    </div>
                    <div className="min-w-0">
                      <p className="text-xs font-black text-zinc-805 dark:text-zinc-200 truncate flex items-center gap-2.5">
                        {getCleanMetricName(log.metric_name)}
                        <span className={`text-[9px] uppercase px-2 py-0.5 rounded-md font-extrabold select-none tracking-wider ${getMetricBadgeStyle(log.metric_name)}`}>
                          {getMetricBadgeLabel(log.metric_name)}
                        </span>
                      </p>
                      <p className="text-[10px] text-zinc-400 dark:text-zinc-550 mt-1 flex items-center gap-1.5 font-medium">
                        <Clock className="w-3.5 h-3.5 text-zinc-355" /> Logged on {log.log_date || 'Today'}
                      </p>
                    </div>
                  </div>

                  <div className="text-right shrink-0">
                    <p className="text-xs font-black text-zinc-805 dark:text-zinc-200">
                      {log.metric_value} <span className="text-[10px] font-semibold text-zinc-450">{getMetricUnit(log.metric_name)}</span>
                    </p>
                  </div>
                </div>
              ))
            )}
          </div>

          {/* Pagination controls */}
          {totalPages > 1 && (
            <div className="py-4 border-t border-zinc-100 dark:border-zinc-855 flex items-center justify-center">
              <Pagination>
                <PaginationContent>
                  <PaginationItem>
                    <PaginationPrevious 
                      onClick={() => setCurrentPage(prev => Math.max(1, prev - 1))}
                      className={`cursor-pointer ${currentPage === 1 ? 'pointer-events-none opacity-50' : ''}`}
                    />
                  </PaginationItem>
                  
                  {Array.from({ length: totalPages }, (_, i) => i + 1).map((page) => (
                    <PaginationItem key={page}>
                      <PaginationLink
                        isActive={currentPage === page}
                        onClick={() => setCurrentPage(page)}
                        className="cursor-pointer"
                      >
                        {page}
                      </PaginationLink>
                    </PaginationItem>
                  ))}
                  
                  <PaginationItem>
                    <PaginationNext 
                      onClick={() => setCurrentPage(prev => Math.min(totalPages, prev + 1))}
                      className={`cursor-pointer ${currentPage === totalPages ? 'pointer-events-none opacity-50' : ''}`}
                    />
                  </PaginationItem>
                </PaginationContent>
              </Pagination>
            </div>
          )}
        </CardContent>
      </Card>
    </div>
  );
}
