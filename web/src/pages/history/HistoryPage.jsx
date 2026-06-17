import React, { useState } from 'react';
import { useSymptoms } from '../../hooks/useSymptoms';
import { useLabReports } from '../../hooks/useLabReports';
import { Card, CardHeader, CardTitle, CardContent } from '../../components/ui/card';
import { Button } from '../../components/ui/button';
import { Input } from '../../components/ui/input';
import { Select, SelectTrigger, SelectValue, SelectContent, SelectItem } from '../../components/ui/select';
import { Popover, PopoverContent, PopoverTrigger } from '../../components/ui/popover';
import { Calendar } from '../../components/ui/calendar';
import { format } from 'date-fns';
import { cn } from '../../lib/utils';
import {
  Pagination,
  PaginationContent,
  PaginationItem,
  PaginationLink,
  PaginationNext,
  PaginationPrevious,
} from '../../components/ui/pagination';
import { 
  ShieldAlert, FileSpreadsheet, ChevronRight, Loader2, ArrowLeft, RotateCcw, 
  Search, Clock, Calendar as CalendarIcon, Info, Trash2
} from 'lucide-react';
import { Link } from 'react-router-dom';
import { ROUTES } from '../../config/routes';
import ConfirmDialog from '../../components/shared/ConfirmDialog';

export default function HistoryPage() {
  const { useHistoryQuery, deleteSymptom, isDeletingSymptom } = useSymptoms();
  const { reports, isLoadingReports, deleteReport, isDeleting: isDeletingReport } = useLabReports();
  const { data: symptomData, isLoading: isLoadingSymptoms } = useHistoryQuery({ page: 1, page_size: 100 });


  // Filters state
  const [searchTerm, setSearchTerm] = useState('');
  const [logType, setLogType] = useState('All');
  const [timeframe, setTimeframe] = useState('All');
  const [selectedDate, setSelectedDate] = useState('');
  const [calendarOpen, setCalendarOpen] = useState(false);
  const [currentPage, setCurrentPage] = useState(1);
  const [showSuggestions, setShowSuggestions] = useState(false);
  const itemsPerPage = 8;
  const [itemToDelete, setItemToDelete] = useState(null);

  const handleDeleteConfirm = async () => {
    if (!itemToDelete) return;
    try {
      if (itemToDelete.type === 'symptom') {
        await deleteSymptom(itemToDelete.id);
      } else {
        await deleteReport(itemToDelete.id);
      }
      setItemToDelete(null);
    } catch (e) {
      console.error("Failed to delete log item:", e);
    }
  };


  // Safe local parser for YYYY-MM-DD strings to avoid browser-specific timezone/parsing bugs
  const parseDateString = (dateStr) => {
    if (!dateStr) return undefined;
    const [year, month, day] = dateStr.split('-').map(Number);
    return new Date(year, month - 1, day);
  };

  const handleResetFilters = () => {
    setSearchTerm('');
    setLogType('All');
    setTimeframe('All');
    setSelectedDate('');
    setCurrentPage(1);
  };

  const symptomScans = symptomData?.items || [];

  const combinedTimeline = [
    ...symptomScans.map(s => {
      const dateVal = s.created_at ? new Date(s.created_at) : new Date();
      return {
        id: s.check_id,
        type: 'symptom',
        title: s.symptoms_identified?.[0]?.name || 'Symptom Consultation',
        desc: s.text,
        badge: s.urgency || 'Low',
        date: dateVal,
        rawDate: s.created_at?.slice(0, 10) || '',
        link: ROUTES.SYMPTOMS_RESULT.replace(':checkId', s.check_id)
      };
    }),
    ...reports.map(r => {
      const dateVal = new Date(r.created_at);
      return {
        id: r.id,
        type: 'lab',
        title: r.file_name,
        desc: r.summary || `Lab file processed successfully. Status: ${r.status}`,
        badge: r.status,
        date: dateVal,
        rawDate: r.created_at?.slice(0, 10) || '',
        link: ROUTES.LAB_RESULT.replace(':reportId', r.uuid)
      };
    })
  ].sort((a, b) => b.date - a.date);

  // Suggestions computed dynamically from combinedTimeline matching titles
  const suggestions = searchTerm.trim()
    ? Array.from(new Set(
        combinedTimeline
          .map(item => item.title)
          .filter(title => title.toLowerCase().includes(searchTerm.toLowerCase()))
      )).slice(0, 5)
    : [];

  // Filter logic
  const filteredTimeline = combinedTimeline.filter(item => {
    // 1. Log Type filter
    if (logType !== 'All' && item.type !== logType) return false;

    // 2. Search search term
    if (searchTerm) {
      const query = searchTerm.toLowerCase();
      const titleMatch = item.title?.toLowerCase().includes(query);
      const descMatch = item.desc?.toLowerCase().includes(query);
      const badgeMatch = item.badge?.toLowerCase().includes(query);
      if (!titleMatch && !descMatch && !badgeMatch) return false;
    }

    // 3. Timeframe
    if (timeframe !== 'All') {
      const now = new Date();
      let diffDays = 0;
      if (timeframe === 'Week') diffDays = 7;
      if (timeframe === 'Month') diffDays = 30;
      if (timeframe === 'Year') diffDays = 365;

      const cutoff = new Date();
      cutoff.setDate(now.getDate() - diffDays);
      if (item.date < cutoff) return false;
    }

    // 4. Specific Date
    if (selectedDate && item.rawDate !== selectedDate) {
      return false;
    }

    return true;
  });

  // Pagination bounds
  const totalPages = Math.ceil(filteredTimeline.length / itemsPerPage);
  const startIndex = (currentPage - 1) * itemsPerPage;
  const paginatedItems = filteredTimeline.slice(startIndex, startIndex + itemsPerPage);

  const getTimelineIcon = (type) => {
    if (type === 'symptom') {
      return (
        <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-orange-50 dark:bg-orange-950/20 text-orange-600 dark:text-orange-400 shrink-0 border border-orange-100 dark:border-orange-900/30 shadow-sm">
          <ShieldAlert className="w-5 h-5" />
        </div>
      );
    }
    return (
      <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-teal-50 dark:bg-teal-950/20 text-teal-600 dark:text-teal-400 shrink-0 border border-teal-100 dark:border-teal-900/30 shadow-sm">
        <FileSpreadsheet className="w-5 h-5" />
      </div>
    );
  };

  const getBorderLeft = (type) => {
    if (type === 'symptom') {
      return 'border-l-4 border-orange-500';
    }
    return 'border-l-4 border-teal-600';
  };

  const getBadgeStyle = (type, badgeVal) => {
    const val = (badgeVal || '').toLowerCase();
    if (type === 'symptom') {
      if (val === 'low') {
        return 'bg-emerald-500/10 dark:bg-emerald-500/15 border border-emerald-500/20 dark:border-emerald-500/30 text-emerald-600 dark:text-emerald-400';
      }
      if (val === 'medium') {
        return 'bg-amber-500/10 dark:bg-amber-500/15 border border-amber-500/20 dark:border-amber-500/30 text-amber-600 dark:text-amber-400';
      }
      if (val === 'high') {
        return 'bg-orange-500/10 dark:bg-orange-500/15 border border-orange-500/20 dark:border-orange-500/30 text-orange-600 dark:text-orange-400';
      }
      if (val === 'emergency') {
        return 'bg-rose-500/10 dark:bg-rose-500/15 border border-rose-500/20 dark:border-rose-500/30 text-rose-600 dark:text-rose-400';
      }
      return 'bg-slate-500/10 dark:bg-slate-500/15 border border-slate-500/20 dark:border-slate-500/30 text-slate-600 dark:text-slate-400';
    } else {
      if (val === 'done' || val === 'completed') {
        return 'bg-emerald-500/10 dark:bg-emerald-500/15 border border-emerald-500/20 dark:border-emerald-500/30 text-emerald-600 dark:text-emerald-400';
      }
      if (val === 'processing') {
        return 'bg-blue-500/10 dark:bg-blue-500/15 border border-blue-500/20 dark:border-blue-500/30 text-blue-600 dark:text-blue-400';
      }
      if (val === 'error' || val === 'failed') {
        return 'bg-rose-500/10 dark:bg-rose-500/15 border border-rose-500/20 dark:border-rose-500/30 text-rose-600 dark:text-rose-400';
      }
      return 'bg-slate-500/10 dark:bg-slate-500/15 border border-slate-500/20 dark:border-slate-500/30 text-slate-600 dark:text-slate-400';
    }
  };

  return (
    <div className="space-y-6 pb-12">
      {/* Page Header */}
      <div className="space-y-3">
        <div className="flex items-center gap-1.5 text-xs text-slate-450 dark:text-slate-500 font-semibold select-none">
          <Link to={ROUTES.DASHBOARD} className="hover:text-teal-600 dark:hover:text-teal-400 transition-colors">Dashboard</Link>
          <span className="text-[10px] text-slate-300 dark:text-slate-700">&gt;</span>
          <span className="text-slate-700 dark:text-slate-300 font-black">History</span>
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
              Consultation & Lab History
            </h1>
          </div>
        </div>
        
        <div className="border-b border-slate-100 dark:border-slate-850/60 pb-3" />
      </div>

      {/* Advanced Filter Panel */}
      <Card className="border-slate-200/60 dark:border-slate-800/80 bg-card/50 backdrop-blur-sm shadow-sm rounded-2xl p-4">
        <div className="flex flex-wrap items-end gap-4">
          {/* Search bar */}
          <div className="flex-1 min-w-[200px] space-y-1.5">
            <label className="text-[10px] font-extrabold text-slate-455 dark:text-slate-500 uppercase tracking-wider">Search logs</label>
            <div className="relative">
              <Search className="absolute left-2.5 top-2.5 h-4 w-4 text-slate-400" />
              <Input
                type="text"
                placeholder="Search by title, description..."
                value={searchTerm}
                onChange={(e) => { 
                  setSearchTerm(e.target.value); 
                  setCurrentPage(1); 
                  setShowSuggestions(true);
                }}
                onFocus={() => setShowSuggestions(true)}
                onBlur={() => {
                  // Delay hiding suggestions to allow clicks to complete
                  setTimeout(() => setShowSuggestions(false), 200);
                }}
                className="pl-9 text-xs h-9 rounded-lg border-border bg-card font-medium placeholder:text-slate-400 w-full"
              />
              {showSuggestions && suggestions.length > 0 && (
                <div className="absolute z-50 mt-1 w-full bg-popover text-popover-foreground border border-border rounded-lg shadow-lg max-h-60 overflow-y-auto font-medium py-1 animate-in fade-in duration-100">
                  {suggestions.map((suggestion, index) => (
                    <div
                      key={index}
                      onMouseDown={() => {
                        setSearchTerm(suggestion);
                        setShowSuggestions(false);
                        setCurrentPage(1);
                      }}
                      className="px-3.5 py-2 text-xs hover:bg-muted cursor-pointer transition-colors border-b border-border/40 last:border-b-0 flex items-center justify-between"
                    >
                      <span className="truncate mr-2">{suggestion}</span>
                      <span className="text-[9px] uppercase px-1.5 py-0.5 rounded bg-muted text-slate-400 dark:text-slate-500 font-bold font-mono shrink-0">
                        Match
                      </span>
                    </div>
                  ))}
                </div>
              )}
            </div>
          </div>

          <div className="w-full sm:w-[150px] space-y-1.5">
            <label className="text-[10px] font-extrabold text-slate-455 dark:text-slate-500 uppercase tracking-wider">Log Type</label>
            <Select onValueChange={(val) => { setLogType(val); setCurrentPage(1); }} value={logType}>
              <SelectTrigger className="w-full text-xs h-9 rounded-lg bg-card text-card-foreground border border-border">
                <SelectValue placeholder="All Types" />
              </SelectTrigger>
              <SelectContent className="bg-popover text-popover-foreground border border-border font-medium">
                <SelectItem value="All" className="text-xs cursor-pointer">All Types</SelectItem>
                <SelectItem value="symptom" className="text-xs cursor-pointer">Symptom Scans</SelectItem>
                <SelectItem value="lab" className="text-xs cursor-pointer">Lab Reports</SelectItem>
              </SelectContent>
            </Select>
          </div>

          {/* Timeframe */}
          <div className="w-full sm:w-[150px] space-y-1.5">
            <label className="text-[10px] font-extrabold text-slate-455 dark:text-slate-500 uppercase tracking-wider">Quick range</label>
            <Select onValueChange={(val) => { setTimeframe(val); setCurrentPage(1); }} value={timeframe}>
              <SelectTrigger className="w-full text-xs h-9 rounded-lg bg-card text-card-foreground border border-border font-medium">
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
          <div className="w-full sm:w-[180px] space-y-1.5">
            <label className="text-[10px] font-extrabold text-slate-455 dark:text-slate-500 uppercase tracking-wider">Specific Date</label>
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

          {/* Reset button */}
          {(searchTerm || logType !== 'All' || timeframe !== 'All' || selectedDate) && (
            <Button 
              variant="outline" 
              onClick={handleResetFilters}
              className="h-9 px-3.5 border-border rounded-lg text-slate-500 dark:text-slate-400 hover:bg-teal-50/50 dark:hover:bg-teal-950/30 hover:text-teal-600 dark:hover:text-teal-400 hover:border-teal-500/20 transition-colors shrink-0 text-xs font-semibold gap-1.5 cursor-pointer"
            >
              <RotateCcw className="w-3.5 h-3.5" /> Clear
            </Button>
          )}
        </div>
      </Card>

      {/* History Log List */}
      <Card className="border-slate-200/60 dark:border-slate-800/80 bg-card shadow-sm rounded-2xl overflow-hidden">
        <CardHeader className="pb-4 pt-5 px-6 border-b border-slate-100 dark:border-slate-800/60 bg-muted/20">
          <div className="flex items-center justify-between">
            <CardTitle className="text-xs font-extrabold text-slate-455 dark:text-slate-500 uppercase tracking-wider flex items-center gap-1.5">
              <CalendarIcon className="w-4 h-4 text-teal-600 dark:text-teal-400" /> Patient Log History
            </CardTitle>
            <span className="text-[10px] font-extrabold text-teal-600 dark:text-teal-400 bg-teal-500/10 dark:bg-teal-500/15 border border-teal-500/20 dark:border-teal-500/30 px-2.5 py-1 rounded-md select-none tracking-wider uppercase">
              {filteredTimeline.length} Entries
            </span>
          </div>
        </CardHeader>
        <CardContent className="divide-y divide-slate-100 dark:divide-slate-850 p-0 flex flex-col justify-between min-h-[300px]">
          <div>
            {isLoadingReports || isLoadingSymptoms ? (
              <div className="flex items-center justify-center py-20 text-slate-400 bg-muted/5">
                <Loader2 className="w-6 h-6 animate-spin text-teal-600 mr-2" />
                <span className="text-xs font-semibold">Retrieving history logs...</span>
              </div>
            ) : paginatedItems.length === 0 ? (
              <div className="flex flex-col items-center justify-center py-16 px-4 text-center bg-muted/5">
                <div className="flex h-12 w-12 items-center justify-center rounded-2xl bg-teal-50 dark:bg-teal-950/20 text-teal-600 dark:text-teal-400 border border-teal-150/50 dark:border-teal-900/30 mb-4 animate-pulse">
                  <Info className="w-6 h-6" />
                </div>
                <h3 className="text-sm font-bold text-slate-850 dark:text-slate-200">No History Logs Found</h3>
                <p className="text-[11px] text-slate-500 dark:text-slate-400 mt-1.5 max-w-xs leading-normal font-semibold">
                  No diagnostic scans or uploaded lab files match your current filters.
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
              paginatedItems.map((item, idx) => (
                <Link
                  key={item.id || idx}
                  to={item.link}
                  className={`flex items-center justify-between p-4 pl-5 hover:bg-muted/20 transition-all duration-205 cursor-pointer ${getBorderLeft(item.type)}`}
                >
                  <div className="flex items-center gap-4 min-w-0">
                    <div className="shrink-0">
                      {getTimelineIcon(item.type)}
                    </div>
                    <div className="min-w-0">
                      <p className="text-xs font-black text-slate-850 dark:text-slate-205 truncate flex items-center gap-2.5">
                        {item.title}
                        <span className={`text-[9px] uppercase px-2 py-0.5 rounded-md font-extrabold select-none tracking-wider ${getBadgeStyle(item.type, item.badge)}`}>
                          {item.badge}
                        </span>
                      </p>
                      <p className="text-[11px] text-slate-550 dark:text-slate-400 truncate mt-1 max-w-lg font-medium">
                        {item.desc}
                      </p>
                      <p className="text-[9px] text-slate-400 dark:text-slate-500 mt-1.5 flex items-center gap-1 font-medium">
                        <Clock className="w-3 h-3 text-slate-350" />
                        Logged on {item.date.toLocaleDateString()} at {item.date.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}
                      </p>
                    </div>
                  </div>
                  <div className="flex items-center gap-1.5 shrink-0">
                    <Button
                      variant="ghost"
                      size="icon"
                      onClick={(e) => {
                        e.preventDefault();
                        e.stopPropagation();
                        setItemToDelete(item);
                      }}
                      className="h-8 w-8 text-slate-400 hover:text-red-500 hover:bg-red-50 dark:hover:bg-red-950/20 transition-colors cursor-pointer rounded-lg"
                      title="Delete record"
                    >
                      <Trash2 className="w-3.5 h-3.5" />
                    </Button>
                    <ChevronRight className="w-4 h-4 text-slate-400" />
                  </div>
                </Link>

              ))
            )}
          </div>

          {/* Pagination controls */}
          {totalPages > 1 && (
            <div className="py-4 border-t border-slate-100 dark:border-slate-850 flex items-center justify-center bg-muted/5">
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

      <ConfirmDialog
        open={itemToDelete !== null}
        onOpenChange={(open) => !open && setItemToDelete(null)}
        title={itemToDelete?.type === 'symptom' ? 'Delete Symptom Record' : 'Delete Lab Report'}
        description={`Are you sure you want to delete "${itemToDelete?.title || 'this entry'}"? This action cannot be undone.`}
        onConfirm={handleDeleteConfirm}
        isPending={itemToDelete?.type === 'symptom' ? isDeletingSymptom : isDeletingReport}
      />
    </div>
  );
}

