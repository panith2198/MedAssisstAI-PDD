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
import DietTrendChart from '../../components/charts/DietTrendChart';
import {
  Pagination,
  PaginationContent,
  PaginationItem,
  PaginationLink,
  PaginationNext,
  PaginationPrevious,
} from '../../components/ui/pagination';
import { 
  Coffee, Utensils, Droplet, Apple, Calendar as CalendarIcon, Flame,
  Clock, ArrowLeft, RotateCcw
} from 'lucide-react';
import { Link } from 'react-router-dom';
import { ROUTES } from '../../config/routes';

export default function DietLogsPage() {
  const { dietLogs, isLoadingDiet } = useHistory();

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
  const itemsPerPage = 6;

  // Reset helper
  const handleResetFilters = () => {
    setTimeframe('All');
    setSelectedDate('');
    setSelectedMonth('All');
    setSelectedYear('All');
    setCurrentPage(1);
  };

  // Sort logs: newest first
  const sortedLogs = [...dietLogs].sort((a, b) => {
    return new Date(b.log_date || b.created_at) - new Date(a.log_date || a.created_at);
  });

  // Filter logic
  const filteredLogs = sortedLogs.filter(log => {
    const logDateStr = log.log_date || log.created_at?.slice(0, 10) || '';
    if (!logDateStr) return false;
    
    const logDate = new Date(logDateStr);
    const logYear = logDate.getFullYear().toString();
    const logMonth = (logDate.getMonth() + 1).toString(); // '1' to '12'
    
    // 1. Timeframe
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
    
    // 2. Specific Date
    if (selectedDate && logDateStr !== selectedDate) {
      return false;
    }
    
    // 3. Specific Month
    if (selectedMonth !== 'All' && logMonth !== selectedMonth) {
      return false;
    }
    
    // 4. Specific Year
    if (selectedYear !== 'All' && logYear !== selectedYear) {
      return false;
    }
    
    return true;
  });

  // Calculate filtered stats
  const totalCalories = filteredLogs.reduce((acc, log) => acc + (log.calories || 0), 0);
  const totalWater = filteredLogs.reduce((acc, log) => acc + (log.water_ml || 0), 0);
  
  const uniqueDays = new Set(filteredLogs.map(l => l.log_date)).size || 1;
  const avgCalories = Math.round(totalCalories / uniqueDays);
  const avgWater = Math.round(totalWater / uniqueDays);

  // Group filtered data for trend chart
  const chartGroups = {};
  filteredLogs.forEach(log => {
    const dateKey = log.log_date || '';
    if (!chartGroups[dateKey]) {
      chartGroups[dateKey] = { rawDate: dateKey, date: dateKey ? dateKey.slice(5) : '', calories: 0, water: 0 };
    }
    chartGroups[dateKey].calories += (log.calories || 0);
    chartGroups[dateKey].water += (log.water_ml || 0);
  });
  const filteredChartData = Object.values(chartGroups)
    .sort((a, b) => a.rawDate.localeCompare(b.rawDate));

  // Pagination bounds
  const totalPages = Math.ceil(filteredLogs.length / itemsPerPage);
  const startIndex = (currentPage - 1) * itemsPerPage;
  const paginatedLogs = filteredLogs.slice(startIndex, startIndex + itemsPerPage);

  const getMealIcon = (type) => {
    switch (type) {
      case 'Breakfast':
        return <Coffee className="w-4.5 h-4.5" />;
      case 'Lunch':
      case 'Dinner':
        return <Utensils className="w-4.5 h-4.5" />;
      case 'Water':
        return <Droplet className="w-4.5 h-4.5" />;
      default:
        return <Apple className="w-4.5 h-4.5" />;
    }
  };

  const getMealIconWrapperStyle = (type) => {
    switch (type) {
      case 'Breakfast':
        return 'bg-amber-50 border-amber-100/60 dark:bg-amber-950/20 dark:border-amber-900/30 text-amber-500 dark:text-amber-400';
      case 'Lunch':
      case 'Dinner':
        return 'bg-teal-50 border-teal-100/60 dark:bg-teal-950/20 dark:border-teal-900/30 text-teal-600 dark:text-teal-400';
      case 'Water':
        return 'bg-sky-50 border-sky-100/60 dark:bg-sky-950/20 dark:border-sky-900/30 text-sky-500 dark:text-sky-400';
      default:
        return 'bg-emerald-50 border-emerald-100/60 dark:bg-emerald-950/20 dark:border-emerald-900/30 text-emerald-500 dark:text-emerald-400';
    }
  };

  const getMealBorder = (type) => {
    switch (type) {
      case 'Breakfast':
        return 'border-l-4 border-amber-500';
      case 'Lunch':
      case 'Dinner':
        return 'border-l-4 border-teal-600';
      case 'Water':
        return 'border-l-4 border-sky-500';
      default:
        return 'border-l-4 border-emerald-500';
    }
  };

  const getMealBadgeStyle = (type) => {
    switch (type) {
      case 'Breakfast':
        return 'bg-amber-500/10 dark:bg-amber-500/15 border border-amber-500/20 dark:border-amber-500/30 text-amber-600 dark:text-amber-400';
      case 'Lunch':
      case 'Dinner':
        return 'bg-teal-500/10 dark:bg-teal-500/15 border border-teal-500/20 dark:border-teal-500/30 text-teal-600 dark:text-teal-400';
      case 'Water':
        return 'bg-sky-500/10 dark:bg-sky-500/15 border border-sky-500/20 dark:border-sky-500/30 text-sky-600 dark:text-sky-400';
      default:
        return 'bg-emerald-500/10 dark:bg-emerald-500/15 border border-emerald-500/20 dark:border-emerald-500/30 text-emerald-600 dark:text-emerald-400';
    }
  };

  return (
    <div className="space-y-6 pb-12">
      {/* Page Header */}
      <div className="space-y-3">
        <div className="flex items-center gap-1.5 text-xs text-slate-450 dark:text-slate-500 font-semibold select-none">
          <Link to={ROUTES.DASHBOARD} className="hover:text-teal-600 dark:hover:text-teal-400 transition-colors">Dashboard</Link>
          <span className="text-[10px] text-slate-300 dark:text-slate-700">&gt;</span>
          <span className="text-slate-700 dark:text-slate-300 font-black">Diet Logs</span>
        </div>

        <div className="flex items-center justify-between">
          <div className="flex items-center gap-3">
            <Link 
              to={ROUTES.DASHBOARD} 
              className="flex h-9 w-9 items-center justify-center rounded-lg border border-teal-150/40 dark:border-teal-900/30 bg-teal-50/20 dark:bg-teal-950/20 hover:bg-teal-600 hover:text-white dark:hover:bg-teal-600 dark:hover:text-white text-teal-600 dark:text-teal-400 transition-all duration-200 shrink-0 shadow-sm"
            >
              <ArrowLeft className="w-4 h-4" />
            </Link>
            <h1 className="text-xl md:text-2xl font-black tracking-tight text-slate-900 dark:text-white leading-none">
              Diet & Hydration Logs
            </h1>
          </div>
        </div>
        
        <div className="border-b border-slate-100 dark:border-slate-850/60 pb-3" />
      </div>

      {/* Advanced Filter Panel */}
      <Card className="border-slate-200/60 dark:border-slate-800/80 bg-card/50 backdrop-blur-sm shadow-sm rounded-2xl p-4">
        <div className="flex flex-wrap items-end gap-4">
          {/* Timeframe */}
          <div className="flex-1 min-w-[150px] space-y-1.5">
            <label className="text-[10px] font-extrabold text-slate-450 dark:text-slate-500 uppercase tracking-wider">Quick range</label>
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
            <label className="text-[10px] font-extrabold text-slate-450 dark:text-slate-500 uppercase tracking-wider">Specific Date</label>
            <Popover open={calendarOpen} onOpenChange={setCalendarOpen}>
              <PopoverTrigger asChild>
                <Button
                  variant="outline"
                  className={cn(
                    "w-full h-9 px-3 text-left font-normal border-border rounded-lg text-xs justify-start relative bg-card hover:bg-teal-50/50 dark:hover:bg-teal-950/30 hover:text-teal-600 dark:hover:text-teal-400 hover:border-teal-500/20 transition-colors",
                    !selectedDate && "text-slate-500 dark:text-slate-400"
                  )}
                >
                  <CalendarIcon className="mr-2 h-4 w-4 text-slate-400" />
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
            <label className="text-[10px] font-extrabold text-slate-450 dark:text-slate-500 uppercase tracking-wider">Month</label>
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
            <label className="text-[10px] font-extrabold text-slate-450 dark:text-slate-500 uppercase tracking-wider">Year</label>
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
            className="h-9 px-3.5 border-border rounded-lg text-slate-500 dark:text-slate-400 hover:bg-teal-50/50 dark:hover:bg-teal-950/30 hover:text-teal-600 dark:hover:text-teal-400 hover:border-teal-500/20 transition-colors shrink-0 text-xs font-semibold gap-1.5 cursor-pointer"
          >
            <RotateCcw className="w-3.5 h-3.5" /> Clear
          </Button>
        </div>
      </Card>

      {/* Summary Cards */}
      <div className="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-4 gap-4">
        <Card className="border-slate-200/60 dark:border-slate-800/80 bg-gradient-to-br from-card to-muted/30 shadow-sm rounded-2xl min-h-[115px] flex flex-col justify-between hover:-translate-y-1 hover:shadow-md transition-all duration-300 hover:border-teal-500/20">
          <CardHeader className="pb-2 pt-4 px-4 flex flex-row items-center justify-between space-y-0">
            <CardTitle className="text-[10px] font-extrabold text-slate-400 dark:text-slate-550 uppercase tracking-wider">
              Total Calories
            </CardTitle>
            <div className="flex h-7 w-7 items-center justify-center rounded-lg bg-orange-50 dark:bg-orange-950/30 text-orange-500 border border-orange-100 dark:border-orange-900/20 shrink-0">
              <Flame className="w-3.5 h-3.5" />
            </div>
          </CardHeader>
          <CardContent className="pb-4 px-4">
            <p className="text-2xl font-black text-slate-805 dark:text-white leading-none">
              {totalCalories} <span className="text-xs font-semibold text-slate-400 dark:text-slate-500">kcal</span>
            </p>
            <p className="text-[9px] text-slate-400 dark:text-slate-500 mt-1 font-medium">Logged in filtered range</p>
          </CardContent>
        </Card>

        <Card className="border-slate-200/60 dark:border-slate-800/80 bg-gradient-to-br from-card to-muted/30 shadow-sm rounded-2xl min-h-[115px] flex flex-col justify-between hover:-translate-y-1 hover:shadow-md transition-all duration-300 hover:border-teal-500/20">
          <CardHeader className="pb-2 pt-4 px-4 flex flex-row items-center justify-between space-y-0">
            <CardTitle className="text-[10px] font-extrabold text-slate-400 dark:text-slate-555 uppercase tracking-wider">
              Total Hydration
            </CardTitle>
            <div className="flex h-7 w-7 items-center justify-center rounded-lg bg-sky-50 dark:bg-sky-950/30 text-sky-500 border border-sky-100 dark:border-sky-900/20 shrink-0">
              <Droplet className="w-3.5 h-3.5" />
            </div>
          </CardHeader>
          <CardContent className="pb-4 px-4">
            <p className="text-2xl font-black text-slate-805 dark:text-white leading-none">
              {totalWater} <span className="text-xs font-semibold text-slate-400 dark:text-slate-500">ml</span>
            </p>
            <p className="text-[9px] text-slate-400 dark:text-slate-500 mt-1 font-medium">Water intake total</p>
          </CardContent>
        </Card>

        <Card className="border-slate-200/60 dark:border-slate-800/80 bg-gradient-to-br from-card to-muted/30 shadow-sm rounded-2xl min-h-[115px] flex flex-col justify-between hover:-translate-y-1 hover:shadow-md transition-all duration-300 hover:border-teal-500/20">
          <CardHeader className="pb-2 pt-4 px-4 flex flex-row items-center justify-between space-y-0">
            <CardTitle className="text-[10px] font-extrabold text-slate-400 dark:text-slate-555 uppercase tracking-wider">
              Avg Calories
            </CardTitle>
            <div className="flex h-7 w-7 items-center justify-center rounded-lg bg-amber-50 dark:bg-amber-950/30 text-amber-500 border border-amber-100 dark:border-amber-900/20 shrink-0">
              <Flame className="w-3.5 h-3.5" />
            </div>
          </CardHeader>
          <CardContent className="pb-4 px-4">
            <p className="text-2xl font-black text-slate-805 dark:text-white leading-none">
              {avgCalories} <span className="text-xs font-semibold text-slate-400 dark:text-slate-500">kcal/day</span>
            </p>
            <p className="text-[9px] text-slate-400 dark:text-slate-500 mt-1 font-medium">Daily average in range</p>
          </CardContent>
        </Card>

        <Card className="border-slate-200/60 dark:border-slate-800/80 bg-gradient-to-br from-card to-muted/30 shadow-sm rounded-2xl min-h-[115px] flex flex-col justify-between hover:-translate-y-1 hover:shadow-md transition-all duration-300 hover:border-teal-500/20">
          <CardHeader className="pb-2 pt-4 px-4 flex flex-row items-center justify-between space-y-0">
            <CardTitle className="text-[10px] font-extrabold text-slate-400 dark:text-slate-555 uppercase tracking-wider">
              Avg Hydration
            </CardTitle>
            <div className="flex h-7 w-7 items-center justify-center rounded-lg bg-teal-50 dark:bg-teal-950/30 text-teal-500 border border-teal-100 dark:border-teal-900/20 shrink-0">
              <Droplet className="w-3.5 h-3.5" />
            </div>
          </CardHeader>
          <CardContent className="pb-4 px-4">
            <p className="text-2xl font-black text-slate-805 dark:text-white leading-none">
              {avgWater} <span className="text-xs font-semibold text-slate-400 dark:text-slate-500">ml/day</span>
            </p>
            <p className="text-[9px] text-slate-400 dark:text-slate-500 mt-1 font-medium">Daily intake average</p>
          </CardContent>
        </Card>
      </div>

      {/* Diet Visualizations Card */}
      {filteredChartData.length > 0 && (
        <Card className="border-slate-200/60 dark:border-slate-800/80 bg-card shadow-sm rounded-2xl overflow-hidden p-4">
          <DietTrendChart data={filteredChartData} />
        </Card>
      )}

      {/* History Log List */}
      <Card className="border-slate-200/60 dark:border-slate-800/80 bg-card shadow-sm rounded-2xl overflow-hidden">
        <CardHeader className="pb-4 pt-5 px-6 border-b border-slate-100 dark:border-slate-800/60 bg-muted/20">
          <div className="flex items-center justify-between">
            <CardTitle className="text-xs font-extrabold text-slate-455 dark:text-slate-500 uppercase tracking-wider flex items-center gap-1.5">
              <CalendarIcon className="w-4 h-4 text-teal-600 dark:text-teal-400" /> Nutrition Log Index
            </CardTitle>
            <span className="text-[10px] font-extrabold text-teal-600 dark:text-teal-400 bg-teal-500/10 dark:bg-teal-500/15 border border-teal-500/20 dark:border-teal-500/30 px-2.5 py-1 rounded-md select-none tracking-wider uppercase">
              {filteredLogs.length} Entries
            </span>
          </div>
        </CardHeader>
        <CardContent className="divide-y divide-slate-100 dark:divide-slate-850 p-0 flex flex-col justify-between min-h-[300px]">
          <div>
            {isLoadingDiet ? (
              <div className="flex items-center justify-center py-20 text-slate-400 bg-muted/5">
                <span className="text-xs font-semibold">Retrieving nutrition logs...</span>
              </div>
            ) : paginatedLogs.length === 0 ? (
              <div className="flex flex-col items-center justify-center py-16 px-4 text-center bg-muted/5">
                <div className="flex h-12 w-12 items-center justify-center rounded-2xl bg-teal-50 dark:bg-teal-950/20 text-teal-600 dark:text-teal-400 border border-teal-150/50 dark:border-teal-900/30 mb-4 animate-pulse">
                  <Apple className="w-6 h-6" />
                </div>
                <h3 className="text-sm font-bold text-slate-850 dark:text-slate-200">No Nutrition Logs Found</h3>
                <p className="text-[11px] text-slate-500 dark:text-slate-400 mt-1.5 max-w-xs leading-normal font-medium font-semibold">
                  No food or hydration entries match your current filters. Clear filters to see all.
                </p>
                <Button 
                  onClick={handleResetFilters}
                  size="sm" 
                  className="mt-4 bg-teal-600 hover:bg-teal-700 dark:bg-teal-500 dark:hover:bg-teal-400 text-white dark:text-slate-950 font-bold text-xs h-8 px-4 rounded-lg transition-all duration-205 shadow-sm hover:shadow-md border border-teal-600 dark:border-teal-500 cursor-pointer"
                >
                  Reset Filters
                </Button>
              </div>
            ) : (
              paginatedLogs.map((log, idx) => (
                <div
                  key={log.uuid || idx}
                  className={`flex items-center justify-between p-4 pl-5 hover:bg-muted/20 transition-all duration-205 ${getMealBorder(log.meal_type)}`}
                >
                  <div className="flex items-center gap-4 min-w-0">
                    <div className={`flex h-10 w-10 items-center justify-center rounded-xl border shrink-0 shadow-sm transition-all ${getMealIconWrapperStyle(log.meal_type)}`}>
                      {getMealIcon(log.meal_type)}
                    </div>
                    <div className="min-w-0">
                      <p className="text-xs font-black text-slate-850 dark:text-slate-200 truncate flex items-center gap-2.5">
                        {log.food_name || 'Water Intake'}
                        <span className={`text-[9px] uppercase px-2 py-0.5 rounded-md font-extrabold select-none tracking-wider ${getMealBadgeStyle(log.meal_type)}`}>
                          {log.meal_type}
                        </span>
                      </p>
                      <p className="text-[10px] text-slate-400 dark:text-slate-550 mt-1 flex items-center gap-1.5 font-medium">
                        <Clock className="w-3.5 h-3.5 text-slate-350" /> Logged on {log.log_date || 'Today'}
                      </p>
                    </div>
                  </div>

                  <div className="text-right shrink-0">
                    {log.calories > 0 && (
                      <p className="text-xs font-black text-slate-805 dark:text-white">+{log.calories} <span className="text-[10px] text-slate-400 dark:text-slate-555">kcal</span></p>
                    )}
                    {log.water_ml > 0 && (
                      <p className="text-xs font-black text-sky-600 dark:text-sky-400">+{log.water_ml} <span className="text-[10px] text-sky-500 dark:text-sky-500/80">ml Water</span></p>
                    )}
                  </div>
                </div>
              ))
            )}
          </div>

          {/* Pagination controls */}
          {totalPages > 1 && (
            <div className="py-4 border-t border-slate-100 dark:border-slate-850 flex items-center justify-center">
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
