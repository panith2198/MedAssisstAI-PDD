import React, { useState, useEffect } from 'react';
import { useProfile } from '../../hooks/useProfile';
import { Card, CardHeader, CardTitle, CardDescription, CardContent } from '../../components/ui/card';
import { Input } from '../../components/ui/input';
import { Label } from '../../components/ui/label';
import { Button } from '../../components/ui/button';
import { Select, SelectTrigger, SelectValue, SelectContent, SelectItem } from '../../components/ui/select';
import { Popover, PopoverContent, PopoverTrigger } from '../../components/ui/popover';
import { Calendar } from '../../components/ui/calendar';
import { format } from 'date-fns';
import { cn } from '../../lib/utils';

import { Link } from 'react-router-dom';
import { ROUTES } from '../../config/routes';
import { 
  User, Activity, Calendar as CalendarIcon, Plus, X, Loader2, ArrowLeft 
} from 'lucide-react';

export default function ProfilePage() {
  const { profile, updateProfile, updateHealthProfile, isLoadingProfile } = useProfile();

  // General profile form states
  const [firstName, setFirstName] = useState('');
  const [lastName, setLastName] = useState('');
  const [gender, setGender] = useState('other');
  const [dob, setDob] = useState('');
  const [updatingProfile, setUpdatingProfile] = useState(false);
  const [dobCalendarOpen, setDobCalendarOpen] = useState(false);

  // Safe local parser for YYYY-MM-DD strings to avoid browser-specific timezone/parsing bugs
  const parseDateString = (dateStr) => {
    if (!dateStr) return undefined;
    const [year, month, day] = dateStr.split('-').map(Number);
    return new Date(year, month - 1, day);
  };

  // Health Profile states
  const [height, setHeight] = useState('');
  const [weight, setWeight] = useState('');
  const [bloodGroup, setBloodGroup] = useState('Unknown');
  const [allergyInput, setAllergyInput] = useState('');
  const [allergies, setAllergies] = useState([]);
  const [conditionInput, setConditionInput] = useState('');
  const [conditions, setConditions] = useState([]);
  const [currentMedInput, setCurrentMedInput] = useState('');
  const [currentMedications, setCurrentMedications] = useState([]);
  const [familyConditionInput, setFamilyConditionInput] = useState('');
  const [familyConditions, setFamilyConditions] = useState([]);
  const [updatingHealth, setUpdatingHealth] = useState(false);

  // Sync state with profile data
  useEffect(() => {
    if (profile) {
      const fullName = profile.full_name || '';
      const parts = fullName.trim().split(/\s+/);
      const fName = parts[0] || '';
      const lName = parts.slice(1).join(' ') || '';
      setFirstName(fName);
      setLastName(lName);

      const mappedGender = 
        profile.gender === 'M' ? 'male' : 
        profile.gender === 'F' ? 'female' : 
        profile.gender === 'O' ? 'other' : 'other';
      setGender(mappedGender);

      setDob(profile.date_of_birth || '');
      
      const health = profile.health_profile || {};
      setHeight(health.height_cm || '');
      setWeight(health.weight_kg || '');
      setBloodGroup(health.blood_group || 'Unknown');
      setAllergies(health.allergies || []);
      setConditions(health.chronic_conditions || []);
      setCurrentMedications(health.current_medications || []);
      setFamilyConditions(health.family_history?.conditions || []);
    }
  }, [profile]);

  const handleUpdateProfile = async (e) => {
    e.preventDefault();
    setUpdatingProfile(true);
    try {
      await updateProfile({
        full_name: `${firstName.trim()} ${lastName.trim()}`,
        gender: gender === 'male' ? 'M' : gender === 'female' ? 'F' : 'O',
        date_of_birth: dob || null,
      });
    } catch (err) {}
    setUpdatingProfile(false);
  };

  const handleUpdateHealth = async (e) => {
    e.preventDefault();
    setUpdatingHealth(true);
    try {
      await updateHealthProfile({
        height_cm: height !== '' ? Number(height) : null,
        weight_kg: weight !== '' ? Number(weight) : null,
        blood_group: bloodGroup !== 'Unknown' ? bloodGroup : null,
        allergies,
        chronic_conditions: conditions,
        current_medications: currentMedications,
        family_history: { conditions: familyConditions }
      });
    } catch (err) {}
    setUpdatingHealth(false);
  };

  const addAllergy = () => {
    if (allergyInput.trim() && !allergies.includes(allergyInput.trim())) {
      setAllergies([...allergies, allergyInput.trim()]);
      setAllergyInput('');
    }
  };

  const removeAllergy = (tag) => {
    setAllergies(allergies.filter(a => a !== tag));
  };

  const addCondition = () => {
    if (conditionInput.trim() && !conditions.includes(conditionInput.trim())) {
      setConditions([...conditions, conditionInput.trim()]);
      setConditionInput('');
    }
  };

  const removeCondition = (tag) => {
    setConditions(conditions.filter(c => c !== tag));
  };

  const addCurrentMed = () => {
    if (currentMedInput.trim() && !currentMedications.includes(currentMedInput.trim())) {
      setCurrentMedications([...currentMedications, currentMedInput.trim()]);
      setCurrentMedInput('');
    }
  };

  const removeCurrentMed = (tag) => {
    setCurrentMedications(currentMedications.filter(m => m !== tag));
  };

  const addFamilyCondition = () => {
    if (familyConditionInput.trim() && !familyConditions.includes(familyConditionInput.trim())) {
      setFamilyConditions([...familyConditions, familyConditionInput.trim()]);
      setFamilyConditionInput('');
    }
  };

  const removeFamilyCondition = (tag) => {
    setFamilyConditions(familyConditions.filter(c => c !== tag));
  };

  if (isLoadingProfile) {
    return (
      <div className="flex items-center justify-center py-20 text-slate-400">
        <Loader2 className="w-8 h-8 animate-spin text-teal-600 mr-2" />
        <span className="text-xs font-semibold">Synchronizing profile settings...</span>
      </div>
    );
  }

  return (
    <div className="space-y-6 pb-12 animate-in fade-in duration-300 select-none">
      {/* Page Header */}
      <div className="space-y-3">
        <div className="flex items-center gap-1.5 text-xs text-slate-450 dark:text-slate-500 font-semibold select-none">
          <Link to={ROUTES.DASHBOARD} className="hover:text-teal-600 dark:hover:text-teal-400 transition-colors">Dashboard</Link>
          <span className="text-[10px] text-slate-300 dark:text-slate-700">&gt;</span>
          <span className="text-slate-700 dark:text-slate-300 font-black">Personal Profile</span>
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
                Personal Medical Profile
              </h1>
              <p className="text-[11px] text-slate-500 dark:text-slate-400 mt-1.5 font-medium">
                Set medical conditions, specify food allergies, and schedule reminder notifications.
              </p>
            </div>
          </div>
        </div>
        
        <div className="border-b border-slate-100 dark:border-slate-850/60 pb-3" />
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6 items-start">
          {/* General settings card */}
          <Card className="border border-border/60 bg-card/65 dark:bg-card/45 backdrop-blur-md shadow-sm hover:shadow-md hover:-translate-y-[2px] transition-all duration-300 rounded-2xl">
            <CardHeader className="pb-3 border-b border-border/40">
              <CardTitle className="text-[10px] font-extrabold text-slate-500 dark:text-slate-400 uppercase tracking-widest flex items-center gap-1.5">
                <User className="w-4 h-4 text-teal-600 dark:text-teal-400" /> Account Settings
              </CardTitle>
            </CardHeader>
            <form onSubmit={handleUpdateProfile}>
              <CardContent className="space-y-3.5 pt-4">
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                  <div className="space-y-1">
                    <Label className="text-[9.5px] font-extrabold text-slate-500 dark:text-slate-400 uppercase tracking-wider">First Name</Label>
                    <Input 
                      value={firstName} 
                      onChange={e => setFirstName(e.target.value)} 
                      className="text-xs h-9 rounded-lg border-border bg-card font-medium focus-visible:ring-1 focus-visible:ring-teal-500" 
                    />
                  </div>
                  <div className="space-y-1">
                    <Label className="text-[9.5px] font-extrabold text-slate-500 dark:text-slate-400 uppercase tracking-wider">Last Name</Label>
                    <Input 
                      value={lastName} 
                      onChange={e => setLastName(e.target.value)} 
                      className="text-xs h-9 rounded-lg border-border bg-card font-medium focus-visible:ring-1 focus-visible:ring-teal-500" 
                    />
                  </div>
                </div>

                <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                  <div className="space-y-1">
                    <Label className="text-[9.5px] font-extrabold text-slate-500 dark:text-slate-400 uppercase tracking-wider">Gender</Label>
                    <Select onValueChange={setGender} value={gender}>
                      <SelectTrigger className="w-full text-xs h-9 rounded-lg border-border bg-card font-medium">
                        <SelectValue placeholder="Select" />
                      </SelectTrigger>
                      <SelectContent className="bg-popover text-popover-foreground border border-border">
                        <SelectItem value="male" className="text-xs py-1.5 cursor-pointer">Male</SelectItem>
                        <SelectItem value="female" className="text-xs py-1.5 cursor-pointer">Female</SelectItem>
                        <SelectItem value="other" className="text-xs py-1.5 cursor-pointer">Other</SelectItem>
                      </SelectContent>
                    </Select>
                  </div>
                  <div className="space-y-1">
                    <Label className="text-[9.5px] font-extrabold text-slate-500 dark:text-slate-400 uppercase tracking-wider">Date of Birth</Label>
                    <Popover open={dobCalendarOpen} onOpenChange={setDobCalendarOpen}>
                      <PopoverTrigger asChild>
                        <Button
                          type="button"
                          variant="outline"
                          className={cn(
                            "w-full h-9 pl-9 pr-3 text-left font-normal border-border rounded-lg text-xs justify-start relative focus:ring-1 focus:ring-teal-500 focus:outline-none bg-card hover:bg-teal-50/50 dark:hover:bg-teal-950/30 hover:text-teal-600 dark:hover:text-teal-400 hover:border-teal-500/20 transition-colors",
                            !dob && "text-muted-foreground"
                          )}
                          disabled={updatingProfile}
                        >
                          <CalendarIcon className="absolute left-3 top-2.5 h-4 w-4 text-slate-400 pointer-events-none" />
                          {dob ? (
                            format(parseDateString(dob), "PPP")
                          ) : (
                            <span>Pick a date</span>
                          )}
                        </Button>
                      </PopoverTrigger>
                      <PopoverContent className="w-auto p-0 bg-popover text-popover-foreground border border-border rounded-lg shadow-md" align="start">
                        <Calendar
                          mode="single"
                          selected={dob ? parseDateString(dob) : undefined}
                          onSelect={(date) => {
                            if (date) {
                              const offset = date.getTimezoneOffset();
                              const adjusted = new Date(date.getTime() - offset * 60 * 1000);
                              const formatted = adjusted.toISOString().split('T')[0];
                              setDob(formatted);
                              setDobCalendarOpen(false);
                            } else {
                              setDob('');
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
              <div className="p-4 pt-0 mt-4">
                <Button 
                  type="submit" 
                  className="w-full bg-teal-600 hover:bg-teal-700 dark:bg-teal-500 dark:hover:bg-teal-400 text-white dark:text-slate-950 text-xs h-9 font-extrabold uppercase tracking-wider rounded-lg transition-all cursor-pointer shadow-sm hover:shadow-md border border-teal-600 dark:border-teal-500 active:scale-[0.99]" 
                  disabled={updatingProfile}
                >
                  {updatingProfile ? 'Saving Settings...' : 'Update Settings'}
                </Button>
              </div>
            </form>
          </Card>

          {/* Clinical Health Indicators (Allergies & Chronic Conditions) */}
          <Card className="border border-border/60 bg-card/65 dark:bg-card/45 backdrop-blur-md shadow-sm hover:shadow-md hover:-translate-y-[2px] transition-all duration-300 rounded-2xl">
            <CardHeader className="pb-3 border-b border-border/40">
              <CardTitle className="text-[10px] font-extrabold text-slate-500 dark:text-slate-400 uppercase tracking-widest flex items-center gap-1.5">
                <Activity className="w-4 h-4 text-teal-600 dark:text-teal-400" /> Clinical Profile
              </CardTitle>
            </CardHeader>
            <form onSubmit={handleUpdateHealth}>
              <CardContent className="space-y-4 pt-4">
                <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
                  <div className="space-y-1">
                    <Label className="text-[9.5px] font-extrabold text-slate-500 dark:text-slate-400 uppercase tracking-wider">Height (cm)</Label>
                    <Input 
                      type="number" 
                      value={height} 
                      onChange={e => setHeight(e.target.value)} 
                      className="text-xs h-9 rounded-lg border-border bg-card font-medium focus-visible:ring-1 focus-visible:ring-teal-500" 
                    />
                  </div>
                  <div className="space-y-1">
                    <Label className="text-[9.5px] font-extrabold text-slate-500 dark:text-slate-400 uppercase tracking-wider">Weight (kg)</Label>
                    <Input 
                      type="number" 
                      step="any" 
                      value={weight} 
                      onChange={e => setWeight(e.target.value)} 
                      className="text-xs h-9 rounded-lg border-border bg-card font-medium focus-visible:ring-1 focus-visible:ring-teal-500" 
                    />
                  </div>
                  <div className="space-y-1">
                    <Label className="text-[9.5px] font-extrabold text-slate-500 dark:text-slate-400 uppercase tracking-wider">Blood Group</Label>
                    <Select onValueChange={setBloodGroup} value={bloodGroup}>
                      <SelectTrigger className="w-full text-xs h-9 rounded-lg border-border bg-card font-medium">
                        <SelectValue placeholder="Select" />
                      </SelectTrigger>
                      <SelectContent className="bg-popover text-popover-foreground border border-border">
                        <SelectItem value="A+" className="text-xs py-1.5 cursor-pointer">A+</SelectItem>
                        <SelectItem value="A-" className="text-xs py-1.5 cursor-pointer">A-</SelectItem>
                        <SelectItem value="B+" className="text-xs py-1.5 cursor-pointer">B+</SelectItem>
                        <SelectItem value="B-" className="text-xs py-1.5 cursor-pointer">B-</SelectItem>
                        <SelectItem value="O+" className="text-xs py-1.5 cursor-pointer">O+</SelectItem>
                        <SelectItem value="O-" className="text-xs py-1.5 cursor-pointer">O-</SelectItem>
                        <SelectItem value="AB+" className="text-xs py-1.5 cursor-pointer">AB+</SelectItem>
                        <SelectItem value="AB-" className="text-xs py-1.5 cursor-pointer">AB-</SelectItem>
                        <SelectItem value="Unknown" className="text-xs py-1.5 cursor-pointer">Unknown</SelectItem>
                      </SelectContent>
                    </Select>
                  </div>
                </div>

                {/* Allergies tag field */}
                <div className="space-y-1.5">
                  <Label className="text-[9.5px] font-extrabold text-slate-500 dark:text-slate-400 uppercase tracking-wider">Food & Drug Allergies</Label>
                  <div className="flex gap-2">
                    <Input
                      placeholder="e.g. Peanut, Penicillin"
                      value={allergyInput}
                      onChange={e => setAllergyInput(e.target.value)}
                      className="text-xs h-9 rounded-lg border-border bg-card font-medium focus-visible:ring-1 focus-visible:ring-teal-500"
                    />
                    <Button 
                      type="button" 
                      onClick={addAllergy} 
                      size="sm" 
                      className="h-9 px-3.5 bg-teal-600 hover:bg-teal-700 dark:bg-teal-500 dark:hover:bg-teal-400 text-white dark:text-slate-950 rounded-lg transition-all cursor-pointer border border-teal-600 dark:border-teal-500 active:scale-95 shadow-sm"
                    >
                      <Plus className="w-4 h-4" />
                    </Button>
                  </div>
                  <div className="flex flex-wrap gap-1.5 mt-2">
                    {allergies.map((tag) => (
                      <span key={tag} className="inline-flex items-center gap-1 px-2.5 py-1 rounded-lg text-[10px] font-bold bg-red-500/10 dark:bg-red-500/15 border border-red-500/20 dark:border-red-500/30 text-red-600 dark:text-red-400 select-none">
                        {tag}
                        <button type="button" onClick={() => removeAllergy(tag)} className="text-red-500 hover:text-red-700 dark:text-red-400 dark:hover:text-red-200 transition-colors ml-1 cursor-pointer">
                          <X className="w-3 h-3" />
                        </button>
                      </span>
                    ))}
                  </div>
                </div>

                {/* Chronic Conditions tag field */}
                <div className="space-y-1.5">
                  <Label className="text-[9.5px] font-extrabold text-slate-500 dark:text-slate-400 uppercase tracking-wider">Chronic Conditions</Label>
                  <div className="flex gap-2">
                    <Input
                      placeholder="e.g. Diabetes, Asthma"
                      value={conditionInput}
                      onChange={e => setConditionInput(e.target.value)}
                      className="text-xs h-9 rounded-lg border-border bg-card font-medium focus-visible:ring-1 focus-visible:ring-teal-500"
                    />
                    <Button 
                      type="button" 
                      onClick={addCondition} 
                      size="sm" 
                      className="h-9 px-3.5 bg-teal-600 hover:bg-teal-700 dark:bg-teal-500 dark:hover:bg-teal-400 text-white dark:text-slate-950 rounded-lg transition-all cursor-pointer border border-teal-600 dark:border-teal-500 active:scale-95 shadow-sm"
                    >
                      <Plus className="w-4 h-4" />
                    </Button>
                  </div>
                  <div className="flex flex-wrap gap-1.5 mt-2">
                    {conditions.map((tag) => (
                      <span key={tag} className="inline-flex items-center gap-1 px-2.5 py-1 rounded-lg text-[10px] font-bold bg-indigo-500/10 dark:bg-indigo-500/15 border border-indigo-500/20 dark:border-indigo-500/30 text-indigo-600 dark:text-indigo-400 select-none">
                        {tag}
                        <button type="button" onClick={() => removeCondition(tag)} className="text-indigo-500 hover:text-indigo-750 dark:text-indigo-400 dark:hover:text-indigo-200 transition-colors ml-1 cursor-pointer">
                          <X className="w-3 h-3" />
                        </button>
                      </span>
                    ))}
                  </div>
                </div>

                {/* Current Medications tag field */}
                <div className="space-y-1.5">
                  <Label className="text-[9.5px] font-extrabold text-slate-500 dark:text-slate-400 uppercase tracking-wider">Active Medications</Label>
                  <div className="flex gap-2">
                    <Input
                      placeholder="e.g. Metformin, Lisinopril"
                      value={currentMedInput}
                      onChange={e => setCurrentMedInput(e.target.value)}
                      className="text-xs h-9 rounded-lg border-border bg-card font-medium focus-visible:ring-1 focus-visible:ring-teal-500"
                    />
                    <Button 
                      type="button" 
                      onClick={addCurrentMed} 
                      size="sm" 
                      className="h-9 px-3.5 bg-teal-600 hover:bg-teal-700 dark:bg-teal-500 dark:hover:bg-teal-400 text-white dark:text-slate-950 rounded-lg transition-all cursor-pointer border border-teal-600 dark:border-teal-500 active:scale-95 shadow-sm"
                    >
                      <Plus className="w-4 h-4" />
                    </Button>
                  </div>
                  <div className="flex flex-wrap gap-1.5 mt-2">
                    {currentMedications.map((tag) => (
                      <span key={tag} className="inline-flex items-center gap-1 px-2.5 py-1 rounded-lg text-[10px] font-bold bg-emerald-500/10 dark:bg-emerald-500/15 border border-emerald-500/20 dark:border-emerald-500/30 text-emerald-600 dark:text-emerald-400 select-none">
                        {tag}
                        <button type="button" onClick={() => removeCurrentMed(tag)} className="text-emerald-500 hover:text-emerald-700 dark:text-emerald-400 dark:hover:text-emerald-200 transition-colors ml-1 cursor-pointer">
                          <X className="w-3 h-3" />
                        </button>
                      </span>
                    ))}
                  </div>
                </div>

                {/* Family History tag field */}
                <div className="space-y-1.5">
                  <Label className="text-[9.5px] font-extrabold text-slate-500 dark:text-slate-400 uppercase tracking-wider">Family Medical History</Label>
                  <div className="flex gap-2">
                    <Input
                      placeholder="e.g. Father: Diabetes, Mother: Hypertension"
                      value={familyConditionInput}
                      onChange={e => setFamilyConditionInput(e.target.value)}
                      className="text-xs h-9 rounded-lg border-border bg-card font-medium focus-visible:ring-1 focus-visible:ring-teal-500"
                    />
                    <Button 
                      type="button" 
                      onClick={addFamilyCondition} 
                      size="sm" 
                      className="h-9 px-3.5 bg-teal-600 hover:bg-teal-700 dark:bg-teal-500 dark:hover:bg-teal-400 text-white dark:text-slate-950 rounded-lg transition-all cursor-pointer border border-teal-600 dark:border-teal-500 active:scale-95 shadow-sm"
                    >
                      <Plus className="w-4 h-4" />
                    </Button>
                  </div>
                  <div className="flex flex-wrap gap-1.5 mt-2">
                    {familyConditions.map((tag) => (
                      <span key={tag} className="inline-flex items-center gap-1 px-2.5 py-1 rounded-lg text-[10px] font-bold bg-amber-500/10 dark:bg-amber-500/15 border border-amber-500/20 dark:border-amber-500/30 text-amber-600 dark:text-amber-400 select-none">
                        {tag}
                        <button type="button" onClick={() => removeFamilyCondition(tag)} className="text-amber-500 hover:text-amber-700 dark:text-amber-400 dark:hover:text-amber-200 transition-colors ml-1 cursor-pointer">
                          <X className="w-3 h-3" />
                        </button>
                      </span>
                    ))}
                  </div>
                </div>
              </CardContent>
              <div className="p-4 pt-0 mt-4">
                <Button 
                  type="submit" 
                  className="w-full bg-teal-600 hover:bg-teal-700 dark:bg-teal-500 dark:hover:bg-teal-400 text-white dark:text-slate-950 text-xs h-9 font-extrabold uppercase tracking-wider rounded-lg transition-all cursor-pointer shadow-sm hover:shadow-md border border-teal-600 dark:border-teal-500 active:scale-[0.99]" 
                  disabled={updatingHealth}
                >
                  {updatingHealth ? 'Saving Profile...' : 'Update Clinical Profile'}
                </Button>
              </div>
            </form>
          </Card>
      </div>
    </div>
  );
}
