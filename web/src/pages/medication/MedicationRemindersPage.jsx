import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { useHistory } from '../../hooks/useHistory';
import { Card, CardHeader, CardTitle, CardContent } from '../../components/ui/card';
import { Input } from '../../components/ui/input';
import { Label } from '../../components/ui/label';
import { Button } from '../../components/ui/button';
import { Select, SelectTrigger, SelectValue, SelectContent, SelectItem } from '../../components/ui/select';
import { Popover, PopoverContent, PopoverTrigger } from '../../components/ui/popover';
import { Calendar } from '../../components/ui/calendar';
import { format } from 'date-fns';
import { cn } from '../../lib/utils';
import { ROUTES } from '../../config/routes';
import { 
  Calendar as CalendarIcon, Clock, Plus, ArrowLeft, CheckSquare, Square, Pill 
} from 'lucide-react';

export default function MedicationRemindersPage() {
  const { medications, createMedication, toggleMedication, isCreatingMedication } = useHistory();

  // Medication form states
  const [medName, setMedName] = useState('');
  const [dosage, setDosage] = useState('');
  const [frequency, setFrequency] = useState('Daily');
  const [reminderTime, setReminderTime] = useState('');
  const [endDate, setEndDate] = useState('');
  const [calendarOpen, setCalendarOpen] = useState(false);

  // Safe local parser for YYYY-MM-DD strings to avoid browser-specific timezone/parsing bugs
  const parseDateString = (dateStr) => {
    if (!dateStr) return undefined;
    const [year, month, day] = dateStr.split('-').map(Number);
    return new Date(year, month - 1, day);
  };

  const handleAddMed = async (e) => {
    e.preventDefault();
    if (!medName || !dosage || !reminderTime) return;
    try {
      await createMedication({
        medication_name: medName,
        dosage,
        frequency,
        reminder_time: reminderTime,
        end_date: endDate || null,
      });
      setMedName('');
      setDosage('');
      setFrequency('Daily');
      setReminderTime('');
      setEndDate('');
    } catch (err) {}
  };

  return (
    <div className="space-y-6 pb-12 animate-in fade-in duration-300 select-none">
      {/* Page Header */}
      <div className="space-y-3">
        <div className="flex items-center gap-1.5 text-xs text-slate-455 dark:text-slate-500 font-semibold select-none">
          <Link to={ROUTES.DASHBOARD} className="hover:text-teal-600 dark:hover:text-teal-400 transition-colors">Dashboard</Link>
          <span className="text-[10px] text-slate-300 dark:text-slate-700">&gt;</span>
          <span className="text-slate-700 dark:text-slate-300 font-black">Medication Reminders</span>
        </div>

        <div className="flex items-center justify-between">
          <div className="flex items-center gap-3">
            <Link 
              to={ROUTES.DASHBOARD} 
              className="flex h-9 w-9 items-center justify-center rounded-lg border border-teal-150/40 dark:border-teal-900/30 bg-teal-50/20 dark:bg-teal-950/20 hover:bg-teal-600 hover:text-white dark:hover:bg-teal-600 dark:hover:text-white text-teal-600 dark:text-teal-400 transition-all duration-200 shrink-0 shadow-sm"
            >
              <ArrowLeft className="w-4 h-4" />
            </Link>
            <div>
              <h1 className="text-xl md:text-2xl font-black tracking-tight text-slate-900 dark:text-white leading-none">
                Medication Scheduling & Compliance
              </h1>
              <p className="text-[11px] text-slate-500 dark:text-slate-400 mt-1.5 font-medium font-semibold">
                Configure calendar boundaries and toggle daily checklists to record compliance.
              </p>
            </div>
          </div>
        </div>
        
        <div className="border-b border-slate-100 dark:border-slate-850/60 pb-3" />
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Left Column: Form to Schedule */}
        <div className="lg:col-span-1">
          <Card className="border border-border/60 bg-card/65 dark:bg-card/45 backdrop-blur-md shadow-sm hover:shadow-md hover:-translate-y-[2px] transition-all duration-300 rounded-2xl">
            <CardHeader className="pb-3 border-b border-border/40">
              <CardTitle className="text-[10px] font-extrabold text-slate-500 dark:text-slate-400 uppercase tracking-widest flex items-center gap-1.5">
                <Pill className="w-4 h-4 text-teal-600 dark:text-teal-400" /> Schedule Reminder
              </CardTitle>
            </CardHeader>
            <form onSubmit={handleAddMed}>
              <CardContent className="space-y-3.5 pt-4">
                <div className="space-y-1">
                  <Label className="text-[9.5px] font-extrabold text-slate-500 dark:text-slate-400 uppercase tracking-wider">Medication Name</Label>
                  <Input
                    placeholder="e.g. Metformin"
                    value={medName}
                    onChange={e => setMedName(e.target.value)}
                    className="text-xs h-9 rounded-lg border-border bg-card font-medium focus-visible:ring-1 focus-visible:ring-teal-500"
                    disabled={isCreatingMedication}
                    required
                  />
                </div>

                <div className="space-y-1">
                  <Label className="text-[9.5px] font-extrabold text-slate-500 dark:text-slate-400 uppercase tracking-wider">Dosage</Label>
                  <Input
                    placeholder="e.g. 500mg"
                    value={dosage}
                    onChange={e => setDosage(e.target.value)}
                    className="text-xs h-9 rounded-lg border-border bg-card font-medium focus-visible:ring-1 focus-visible:ring-teal-500"
                    disabled={isCreatingMedication}
                    required
                  />
                </div>

                <div className="grid grid-cols-2 gap-3">
                  <div className="space-y-1">
                    <Label className="text-[9.5px] font-extrabold text-slate-500 dark:text-slate-400 uppercase tracking-wider">Frequency</Label>
                    <Select onValueChange={setFrequency} value={frequency}>
                      <SelectTrigger className="w-full text-xs h-9 rounded-lg border-border bg-card font-medium">
                        <SelectValue placeholder="Select" />
                      </SelectTrigger>
                      <SelectContent className="bg-popover text-popover-foreground border border-border">
                        <SelectItem value="Daily" className="text-xs py-1.5 cursor-pointer">Daily</SelectItem>
                        <SelectItem value="Weekly" className="text-xs py-1.5 cursor-pointer">Weekly</SelectItem>
                        <SelectItem value="Morning" className="text-xs py-1.5 cursor-pointer">Morning</SelectItem>
                        <SelectItem value="Evening" className="text-xs py-1.5 cursor-pointer">Evening</SelectItem>
                      </SelectContent>
                    </Select>
                  </div>
                  <div className="space-y-1">
                    <Label className="text-[9.5px] font-extrabold text-slate-500 dark:text-slate-400 uppercase tracking-wider">Time</Label>
                    <Input
                      type="time"
                      value={reminderTime}
                      onChange={e => setReminderTime(e.target.value)}
                      className="text-xs h-9 rounded-lg border-border bg-card font-medium focus-visible:ring-1 focus-visible:ring-teal-500"
                      disabled={isCreatingMedication}
                      required
                    />
                  </div>
                </div>

                <div className="space-y-1">
                  <Label className="text-[9.5px] font-extrabold text-slate-500 dark:text-slate-400 uppercase tracking-wider">Schedule End Date (Optional)</Label>
                  <Popover open={calendarOpen} onOpenChange={setCalendarOpen}>
                    <PopoverTrigger asChild>
                      <Button
                        type="button"
                        variant="outline"
                        className={cn(
                          "w-full h-9 pl-9 pr-3 text-left font-normal border-border rounded-lg text-xs justify-start relative focus:ring-1 focus:ring-teal-500 focus:outline-none bg-card hover:bg-teal-50/50 dark:hover:bg-teal-950/30 hover:text-teal-600 dark:hover:text-teal-400 hover:border-teal-500/20 transition-colors",
                          !endDate && "text-muted-foreground"
                        )}
                        disabled={isCreatingMedication}
                      >
                        <CalendarIcon className="absolute left-3 top-2.5 h-4 w-4 text-slate-400 pointer-events-none" />
                        {endDate ? (
                          format(parseDateString(endDate), "PPP")
                        ) : (
                          <span>Pick a date</span>
                        )}
                      </Button>
                    </PopoverTrigger>
                    <PopoverContent className="w-auto p-0 bg-popover text-popover-foreground border border-border rounded-lg shadow-md" align="start">
                      <Calendar
                        mode="single"
                        selected={endDate ? parseDateString(endDate) : undefined}
                        onSelect={(date) => {
                          if (date) {
                            const offset = date.getTimezoneOffset();
                            const adjusted = new Date(date.getTime() - offset * 60 * 1000);
                            const formatted = adjusted.toISOString().split('T')[0];
                            setEndDate(formatted);
                            setCalendarOpen(false);
                          } else {
                            setEndDate('');
                          }
                        }}
                        disabled={(date) => {
                          const today = new Date();
                          today.setHours(0, 0, 0, 0);
                          return date < today;
                        }}
                        initialFocus
                      />
                    </PopoverContent>
                  </Popover>
                </div>

                <Button 
                  type="submit" 
                  className="w-full bg-teal-600 hover:bg-teal-700 dark:bg-teal-500 dark:hover:bg-teal-400 text-white dark:text-slate-950 text-xs h-9 font-extrabold uppercase tracking-wider rounded-lg transition-all cursor-pointer shadow-sm hover:shadow-md border border-teal-600 dark:border-teal-500 active:scale-[0.99] mt-2" 
                  disabled={isCreatingMedication}
                >
                  {isCreatingMedication ? 'Scheduling...' : 'Create Scheduled Reminder'}
                </Button>
              </CardContent>
            </form>
          </Card>
        </div>

        {/* Right Column: Scheduled Reminders Table */}
        <div className="lg:col-span-2">
          <Card className="border border-border/60 bg-card/65 dark:bg-card/45 backdrop-blur-md shadow-sm hover:shadow-md transition-all duration-300 rounded-2xl overflow-hidden h-full flex flex-col justify-between">
            <CardHeader className="pb-4 pt-5 px-6 border-b border-border/40 bg-muted/20">
              <div className="flex items-center justify-between">
                <CardTitle className="text-xs font-extrabold text-slate-500 dark:text-slate-400 uppercase tracking-wider flex items-center gap-1.5">
                  <CalendarIcon className="w-4 h-4 text-teal-600 dark:text-teal-400" /> Active Medication Checklists
                </CardTitle>
                <span className="text-[10px] font-extrabold text-teal-600 dark:text-teal-400 bg-teal-500/10 dark:bg-teal-500/15 border border-teal-500/20 dark:border-teal-500/30 px-2.5 py-1 rounded-md select-none tracking-wider uppercase">
                  {medications.length} Scheduled
                </span>
              </div>
            </CardHeader>
            <CardContent className="p-0 flex-1 flex flex-col justify-between min-h-[350px]">
              {medications.length === 0 ? (
                <div className="flex flex-col items-center justify-center py-20 px-4 text-center flex-1">
                  <div className="flex h-12 w-12 items-center justify-center rounded-2xl bg-teal-50 dark:bg-teal-950/20 text-teal-600 dark:text-teal-400 border border-teal-150/50 dark:border-teal-900/30 mb-4 animate-pulse">
                    <Pill className="w-6 h-6" />
                  </div>
                  <h3 className="text-sm font-bold text-slate-805 dark:text-slate-200">No Reminders Found</h3>
                  <p className="text-[11px] text-slate-500 dark:text-slate-400 mt-1.5 max-w-xs leading-normal font-semibold">
                    No medications are currently scheduled. Use the scheduler form to register active daily compliance checklist entries.
                  </p>
                </div>
              ) : (
                <div className="overflow-x-auto w-full">
                  <table className="w-full text-left border-collapse">
                    <thead>
                      <tr className="border-b border-border/30 bg-muted/10 text-[9px] uppercase tracking-wider text-slate-400 font-extrabold select-none">
                        <th className="py-3 px-5">Medication & Dosage</th>
                        <th className="py-3 px-5">Frequency</th>
                        <th className="py-3 px-5">Time</th>
                        <th className="py-3 px-5">End Date</th>
                        <th className="py-3 px-5 text-right">Today's Check</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-border/20">
                      {medications.map((med) => (
                        <tr key={med.uuid} className="hover:bg-muted/10 transition-colors">
                          <td className="py-3.5 px-5">
                            <p className={cn("text-xs font-black", !med.is_active && "line-through text-slate-400 dark:text-slate-500")}>
                              {med.medication_name}
                            </p>
                            <p className="text-[9.5px] font-bold text-slate-400 mt-0.5">{med.dosage}</p>
                          </td>
                          <td className="py-3.5 px-5 text-xs font-semibold text-slate-550 dark:text-slate-350">{med.frequency}</td>
                          <td className="py-3.5 px-5 text-xs font-semibold text-slate-550 dark:text-slate-350 flex items-center gap-1 mt-1">
                            <Clock className="w-3.5 h-3.5 text-slate-350 shrink-0" /> {med.reminder_time}
                          </td>
                          <td className="py-3.5 px-5 text-xs font-semibold text-slate-500 dark:text-slate-400">
                            {med.end_date ? format(parseDateString(med.end_date), "PPP") : <span className="text-[10px] italic font-normal text-slate-400">Continuous</span>}
                          </td>
                          <td className="py-3.5 px-5 text-right">
                            <button
                              onClick={() => toggleMedication(med.uuid)}
                              className="inline-flex items-center justify-center p-1 hover:bg-teal-500/5 dark:hover:bg-teal-500/10 rounded-lg cursor-pointer transition-all active:scale-95"
                              title="Toggle compliance for today"
                            >
                              {!med.is_active ? (
                                <CheckSquare className="w-5 h-5 text-emerald-500 shrink-0" />
                              ) : (
                                <Square className="w-5 h-5 text-slate-300 dark:text-slate-650 shrink-0" />
                              )}
                            </button>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </CardContent>
          </Card>
        </div>
      </div>
    </div>
  );
}
