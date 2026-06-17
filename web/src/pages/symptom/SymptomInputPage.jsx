import React, { useState } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import LanguagePicker from '../../components/shared/LanguagePicker';
import MedDisclaimer from '../../components/shared/MedDisclaimer';
import { useSymptoms } from '../../hooks/useSymptoms';
import { Card, CardHeader, CardTitle, CardDescription, CardContent, CardFooter } from '../../components/ui/card';
import { Textarea } from '../../components/ui/textarea';
import { Switch } from '../../components/ui/switch';
import { Label } from '../../components/ui/label';
import { Button } from '../../components/ui/button';
import { AlertCircle, Stethoscope, Loader2, Clock, ArrowLeft } from 'lucide-react';
import { ROUTES } from '../../config/routes';

export default function SymptomInputPage() {
  const [text, setText] = useState('');
  const [language, setLanguage] = useState('auto');
  const [includeHistory, setIncludeHistory] = useState(true);
  const [urgencyCheck, setUrgencyCheck] = useState(true);
  const [errorMsg, setErrorMsg] = useState('');

  const { analyze, isAnalyzing, useHistoryQuery } = useSymptoms();
  const { data: historyData, isLoading: isLoadingHistory } = useHistoryQuery();
  const historyItems = historyData?.items || [];

  const navigate = useNavigate();

  const handleSubmit = async (e) => {
    e.preventDefault();
    setErrorMsg('');
    if (!text.trim()) {
      setErrorMsg('Please describe your symptoms.');
      return;
    }
    try {
      const data = await analyze({
        text,
        language,
        include_history: includeHistory,
        urgency_check: urgencyCheck,
      });
      navigate(ROUTES.SYMPTOMS_RESULT.replace(':checkId', data.check_id));
    } catch (err) {
      setErrorMsg(err.response?.data?.detail || 'Failed to complete symptom check analysis.');
    }
  };

  return (
    <div className="space-y-6 animate-in fade-in duration-300 select-none">
      {/* Page Header */}
      <div className="space-y-3">
        <div className="flex items-center gap-1.5 text-xs text-slate-450 dark:text-slate-500 font-semibold select-none">
          <Link to={ROUTES.DASHBOARD} className="hover:text-teal-600 dark:hover:text-teal-400 transition-colors">Dashboard</Link>
          <span className="text-[10px] text-slate-300 dark:text-slate-700">&gt;</span>
          <span className="text-slate-700 dark:text-slate-300 font-black">Symptom Checker</span>
        </div>

        <div className="flex items-center justify-between">
          <div className="flex items-center gap-3">
            <Link 
              to={ROUTES.DASHBOARD} 
              className="flex h-9 w-9 items-center justify-center rounded-lg border border-teal-150/40 dark:border-teal-900/30 bg-teal-50/20 dark:bg-teal-950/20 hover:bg-teal-600 hover:text-white dark:hover:bg-teal-600 dark:hover:text-white text-teal-600 dark:text-teal-400 transition-all duration-200 shrink-0 shadow-sm"
            >
              <ArrowLeft className="w-4 h-4" />
            </Link>
            <div className="space-y-1">
              <h1 className="text-xl md:text-2xl font-black tracking-tight text-slate-900 dark:text-white leading-none">
                AI Symptom Checker
              </h1>
              <p className="text-[11px] text-slate-500 dark:text-slate-400 font-semibold leading-relaxed">
                Describe your symptoms below to extract indicators, evaluate urgency levels, and review clinical logs.
              </p>
            </div>
          </div>
        </div>
        
        <div className="border-b border-slate-100 dark:border-slate-850/60 pb-3" />
      </div>

      <MedDisclaimer />

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Left Column: Form Card */}
        <div className="lg:col-span-2 space-y-6">
          <Card className="border border-border/60 bg-card/65 dark:bg-card/45 backdrop-blur-md shadow-sm rounded-2xl overflow-hidden">
            <CardHeader className="flex flex-row items-center justify-between pb-4 border-b border-border/40">
              <div className="space-y-1">
                <CardTitle className="text-[10px] font-extrabold text-slate-500 dark:text-slate-400 uppercase tracking-widest flex items-center gap-1.5">
                  <Stethoscope className="w-4 h-4 text-teal-600" /> New Consultation
                </CardTitle>
                <CardDescription className="text-[10px] text-muted-foreground font-semibold leading-relaxed">
                  Type naturally in any supported language.
                </CardDescription>
              </div>
              <LanguagePicker value={language} onChange={setLanguage} />
            </CardHeader>
            <form onSubmit={handleSubmit}>
              <CardContent className="space-y-4 pt-4">
                {errorMsg && (
                  <div className="flex items-center gap-1.5 p-3.5 rounded-lg border border-red-200/50 bg-red-50/40 text-red-805 dark:border-red-950/20 dark:bg-red-950/10 dark:text-red-400 text-xs font-semibold">
                    <AlertCircle className="w-4 h-4 shrink-0" />
                    <span>{errorMsg}</span>
                  </div>
                )}

                <div className="space-y-1.5">
                  <Label htmlFor="symptoms" className="text-[10px] font-extrabold text-slate-500 dark:text-slate-400 uppercase tracking-wider">Describe Symptoms</Label>
                  <Textarea
                    id="symptoms"
                    placeholder="e.g. Severe headache starting yesterday, accompanied by slight nausea and blurry vision in the left eye."
                    value={text}
                    onChange={(e) => setText(e.target.value)}
                    className="min-h-32 text-xs leading-relaxed border-border bg-card font-medium rounded-xl hover:border-teal-500/30 focus-visible:border-teal-500/50 focus-visible:ring-2 focus-visible:ring-teal-500/20 transition-all duration-200"
                    disabled={isAnalyzing}
                    required
                  />
                </div>

                <div className="space-y-4 pt-2 border-t border-border/40">
                  <div className="flex items-center justify-between">
                    <div className="space-y-0.5">
                      <Label htmlFor="includeHistory" className="text-xs font-bold text-foreground">Include Recent History</Label>
                      <p className="text-[10px] text-muted-foreground font-medium">Enables context-aware analysis using previous symptom scans.</p>
                    </div>
                    <Switch
                      id="includeHistory"
                      checked={includeHistory}
                      onCheckedChange={setIncludeHistory}
                      disabled={isAnalyzing}
                    />
                  </div>

                  <div className="flex items-center justify-between">
                    <div className="space-y-0.5">
                      <Label htmlFor="urgencyCheck" className="text-xs font-bold text-foreground">Compute Urgency Level</Label>
                      <p className="text-[10px] text-muted-foreground font-medium">Retrieves recommended timeframes to seek professional consultation.</p>
                    </div>
                    <Switch
                      id="urgencyCheck"
                      checked={urgencyCheck}
                      onCheckedChange={setUrgencyCheck}
                      disabled={isAnalyzing}
                    />
                  </div>
                </div>
              </CardContent>
              <CardFooter className="pt-2 pb-6">
                <Button
                  type="submit"
                  className="w-full bg-teal-600 hover:bg-teal-700 dark:bg-teal-500 dark:hover:bg-teal-400 text-white dark:text-slate-950 font-extrabold text-xs py-4.5 h-auto flex items-center justify-center gap-2 transition-all duration-200 shadow-md hover:shadow-lg border border-teal-600 dark:border-teal-500 rounded-xl uppercase tracking-wider cursor-pointer active:scale-[0.99]"
                  disabled={isAnalyzing}
                >
                  {isAnalyzing ? (
                    <>
                      <Loader2 className="w-4 h-4 animate-spin" />
                      Analyzing Clinical Context...
                    </>
                  ) : (
                    'Run Symptom Analysis'
                  )}
                </Button>
              </CardFooter>
            </form>
          </Card>
        </div>

        {/* Right Column: Assessment History Card */}
        <div className="lg:col-span-1">
          <Card className="border border-border/60 bg-card/65 dark:bg-card/45 backdrop-blur-md shadow-sm rounded-2xl overflow-hidden flex flex-col h-full max-h-[640px]">
            <CardHeader className="pb-3 border-b border-border/40">
              <CardTitle className="text-[10px] font-extrabold text-slate-500 dark:text-slate-400 uppercase tracking-widest flex items-center gap-1.5">
                <Clock className="w-4 h-4 text-teal-600" /> Assessment History
              </CardTitle>
              <CardDescription className="text-[10px] text-muted-foreground font-semibold">
                Quick access to your past diagnostic assessments.
              </CardDescription>
            </CardHeader>
            <CardContent className="flex-grow overflow-y-auto pt-4 space-y-3.5 pr-2 max-h-[500px]">
              {isLoadingHistory ? (
                <div className="flex flex-col items-center justify-center py-20 text-muted-foreground gap-2">
                  <Loader2 className="w-6 h-6 animate-spin text-teal-600" />
                  <p className="text-[10px] font-bold uppercase tracking-wider">Loading history...</p>
                </div>
              ) : historyItems.length === 0 ? (
                <div className="flex flex-col items-center justify-center py-20 text-center gap-3">
                  <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-teal-50 dark:bg-teal-950/20 text-teal-600 border border-teal-100 dark:border-teal-900/40">
                    <Clock className="w-5 h-5" />
                  </div>
                  <div>
                    <h4 className="text-[11px] font-bold text-foreground">No History Available</h4>
                    <p className="text-[10px] text-muted-foreground mt-1 max-w-[180px] leading-relaxed font-semibold">
                      Your diagnostic assessments will be archived here.
                    </p>
                  </div>
                </div>
              ) : (
                historyItems.map((item) => (
                  <Link
                    key={item.check_id}
                    to={ROUTES.SYMPTOMS_RESULT.replace(':checkId', item.check_id)}
                    className="flex flex-col p-3 border border-border/45 dark:border-border rounded-xl hover:bg-teal-500/5 dark:hover:bg-teal-500/10 hover:border-teal-500/20 transition-all duration-200 cursor-pointer gap-2 group bg-white/20 dark:bg-zinc-900/30"
                  >
                    <div className="flex items-center justify-between gap-2">
                      <span className="text-[10px] font-black text-foreground truncate max-w-[120px] group-hover:text-teal-600 dark:group-hover:text-teal-400 transition-colors">
                        {item.symptoms_identified?.[0]?.name || 'Assessment Check'}
                      </span>
                      <span className={`text-[8px] font-black px-1.5 py-0.5 rounded uppercase font-mono border ${
                        item.urgency === 'low' ? 'bg-emerald-500/10 text-emerald-600 dark:text-emerald-400 border-emerald-500/20' :
                        item.urgency === 'medium' ? 'bg-amber-500/10 text-amber-600 dark:text-amber-400 border-amber-500/20' :
                        item.urgency === 'high' ? 'bg-orange-500/10 text-orange-600 dark:text-orange-400 border-orange-500/20' :
                        'bg-red-500/10 text-red-600 dark:text-red-400 border-red-500/20'
                      }`}>
                        {item.urgency}
                      </span>
                    </div>
                    <p className="text-[10px] text-muted-foreground line-clamp-2 leading-relaxed font-semibold">
                      {item.text}
                    </p>
                    {item.symptoms_identified?.length > 1 && (
                      <div className="flex flex-wrap gap-1 mt-0.5">
                        {item.symptoms_identified.slice(1, 3).map((sym, sIdx) => (
                          <span key={sIdx} className="text-[8px] font-extrabold bg-teal-500/5 dark:bg-teal-500/10 text-teal-600 dark:text-teal-400 px-1.5 py-0.2 rounded border border-teal-500/10 dark:border-teal-500/20">
                            {sym.name}
                          </span>
                        ))}
                      </div>
                    )}
                  </Link>
                ))
              )}
            </CardContent>
          </Card>
        </div>
      </div>
    </div>
  );
}
