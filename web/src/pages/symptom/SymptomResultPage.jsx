import React, { useEffect } from 'react';
import { useParams, useNavigate, Link } from 'react-router-dom';
import PageHeader from '../../components/shared/PageHeader';
import UrgencyBadge from '../../components/shared/UrgencyBadge';
import MedDisclaimer from '../../components/shared/MedDisclaimer';
import { useSymptoms } from '../../hooks/useSymptoms';
import { useChat } from '../../hooks/useChat';
import { Card, CardHeader, CardTitle, CardContent } from '../../components/ui/card';
import { Button } from '../../components/ui/button';
import { useSymptomStore } from '../../store/symptomStore';
import { 
  ArrowLeft, MessageSquare, AlertTriangle, ShieldCheck, 
  Activity, BookOpen, Clock, Loader2
} from 'lucide-react';
import { ROUTES } from '../../config/routes';
import RAGSourceChip from '../../components/shared/RAGSourceChip';

export default function SymptomResultPage() {
  const { checkId } = useParams();
  const navigate = useNavigate();
  const currentResult = useSymptomStore((state) => state.currentResult);
  const { useDetailsQuery } = useSymptoms();
  const { createConversation } = useChat();

  const { isLoading, error } = useDetailsQuery(checkId);

  const handleCreateChat = async () => {
    if (!checkId) return;
    try {
      const res = await createConversation({
        context_type: 'symptom',
        reference_id: checkId,
        title: `Symptom Check: ${currentResult?.symptoms_identified?.[0]?.name || 'Unspecified'}`,
      });
      navigate(ROUTES.CHAT);
    } catch (err) {}
  };

  if (isLoading) {
    return (
      <div className="flex flex-col items-center justify-center py-20 text-muted-foreground">
        <Loader2 className="w-10 h-10 animate-spin text-teal-600 dark:text-teal-400 mb-4" />
        <p className="text-xs font-semibold">Retrieving symptom analysis data...</p>
      </div>
    );
  }

  if (error || !currentResult) {
    return (
      <div className="text-center py-20 space-y-4">
        <p className="text-sm text-red-500 font-bold">Failed to load symptom analysis details.</p>
        <Link to={ROUTES.SYMPTOMS_INPUT}>
          <Button size="sm" className="bg-teal-600 hover:bg-teal-700 dark:bg-teal-500 dark:hover:bg-teal-400 text-white dark:text-zinc-950 text-xs h-8.5 font-bold uppercase tracking-wider rounded-lg transition-colors cursor-pointer shadow-sm hover:shadow-md border-transparent">Go Back</Button>
        </Link>
      </div>
    );
  }

  const {
    text,
    urgency,
    urgency_reason,
    symptoms_identified,
    differential_diagnoses,
    advice,
    when_to_seek_care,
    disclaimer,
  } = currentResult;

  return (
    <div className="space-y-6 animate-in fade-in duration-300 select-none">
      {/* Page Header */}
      <div className="space-y-3">
        <div className="flex items-center gap-1.5 text-xs text-zinc-450 dark:text-zinc-500 font-semibold select-none">
          <Link to={ROUTES.DASHBOARD} className="hover:text-teal-600 dark:hover:text-teal-400 transition-colors">Dashboard</Link>
          <span className="text-[10px] text-zinc-300 dark:text-zinc-700">&gt;</span>
          <Link to={ROUTES.SYMPTOMS_INPUT} className="hover:text-teal-600 dark:hover:text-teal-400 transition-colors">Symptom Checker</Link>
          <span className="text-[10px] text-zinc-300 dark:text-zinc-700">&gt;</span>
          <span className="text-zinc-700 dark:text-zinc-300 font-black">Analysis Results</span>
        </div>

        <div className="flex items-center justify-between">
          <div className="flex items-center gap-3">
            <Link 
              to={ROUTES.SYMPTOMS_INPUT} 
              className="flex h-9 w-9 items-center justify-center rounded-lg border border-teal-150/40 dark:border-teal-900/30 bg-teal-50/20 dark:bg-teal-950/20 hover:bg-teal-600 hover:text-white dark:hover:bg-teal-600 dark:hover:text-white text-teal-600 dark:text-teal-400 transition-all duration-200 shrink-0 shadow-sm"
            >
              <ArrowLeft className="w-4 h-4" />
            </Link>
            <h1 className="text-xl md:text-2xl font-black tracking-tight text-zinc-900 dark:text-white leading-none">
              Analysis Results
            </h1>
          </div>
        </div>
        
        <div className="border-b border-zinc-100 dark:border-zinc-850/60 pb-3" />
      </div>

      <MedDisclaimer />

      {/* Main Grid Layout */}
      <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
        {/* Left Column: Urgency & Symptoms Identified */}
        <div className="md:col-span-1 space-y-6">
          {/* Urgency Level Card */}
          <Card className="border border-border/60 bg-card/65 dark:bg-card/45 backdrop-blur-md shadow-sm rounded-2xl overflow-hidden">
            <CardHeader className="pb-3 border-b border-border/40">
              <CardTitle className="text-[10px] font-extrabold text-zinc-500 dark:text-zinc-500 uppercase tracking-widest">Computed Urgency</CardTitle>
            </CardHeader>
            <CardContent className="space-y-4 pt-4">
              <UrgencyBadge level={urgency} />
              
              {urgency_reason && (
                <div className="p-3 bg-teal-500/5 dark:bg-teal-500/10 border border-teal-500/10 dark:border-teal-500/20 rounded-xl">
                  <p className="text-[10px] font-bold text-teal-600 dark:text-teal-400 uppercase tracking-wider flex items-center gap-1 mb-1.5 font-mono">
                    <Clock className="w-3.5 h-3.5" /> Reason / Timeframe
                  </p>
                  <p className="text-xs text-foreground leading-relaxed font-semibold">
                    {urgency_reason}
                  </p>
                </div>
              )}

              <Button 
                onClick={handleCreateChat} 
                variant="outline" 
                size="sm" 
                className="w-full text-xs font-extrabold gap-1.5 h-10 border-border rounded-lg hover:bg-teal-550/10 hover:text-teal-600 dark:hover:bg-teal-500/20 dark:hover:text-teal-400 hover:border-teal-500/20 transition-all uppercase tracking-wider cursor-pointer"
              >
                <MessageSquare className="w-4 h-4 text-teal-600" />
                Ask Follow-Up Chat
              </Button>
            </CardContent>
          </Card>

          {/* Symptoms Identified Card */}
          <Card className="border border-border/60 bg-card/65 dark:bg-card/45 backdrop-blur-md shadow-sm rounded-2xl overflow-hidden">
            <CardHeader className="pb-3 border-b border-border/40">
              <CardTitle className="text-[10px] font-extrabold text-zinc-500 dark:text-zinc-500 uppercase tracking-widest">Symptoms Extracted</CardTitle>
            </CardHeader>
            <CardContent className="space-y-2.5 pt-4">
              {symptoms_identified.length === 0 ? (
                <p className="text-xs text-muted-foreground font-semibold">No distinct biomarkers identified.</p>
              ) : (
                symptoms_identified.map((symptom, idx) => (
                  <div key={idx} className="flex items-center justify-between p-2.5 bg-teal-500/5 dark:bg-teal-500/10 border border-teal-500/10 dark:border-teal-500/20 rounded-xl text-xs font-semibold gap-2">
                    <span className="font-bold text-foreground truncate">{symptom.name}</span>
                    <RAGSourceChip 
                      source={{
                        title: `ICD-10 Reference: ${symptom.name} (${symptom.icd10})`,
                        chunk_id: `icd_${symptom.icd10.replace(/\./g, '_').toLowerCase()}`
                      }} 
                      label={symptom.icd10}
                    />
                  </div>
                ))
              )}
            </CardContent>
          </Card>
        </div>

        {/* Right Column: Differential Diagnoses & Advice */}
        <div className="md:col-span-2 space-y-6">
          {/* Differential Diagnosis Card */}
          <Card className="border border-border/60 bg-card/65 dark:bg-card/45 backdrop-blur-md shadow-sm rounded-2xl overflow-hidden">
            <CardHeader className="pb-3 border-b border-border/40">
              <CardTitle className="text-[10px] font-extrabold text-zinc-500 dark:text-zinc-500 uppercase tracking-widest flex items-center gap-1.5">
                <Activity className="w-4 h-4 text-teal-600" /> Differential Diagnosis list
              </CardTitle>
            </CardHeader>
            <CardContent className="space-y-3 pt-4">
              {differential_diagnoses.length === 0 ? (
                <p className="text-xs text-muted-foreground font-semibold">No differential matches found.</p>
              ) : (
                differential_diagnoses.map((diag, idx) => (
                  <div key={idx} className="flex items-center justify-between p-3.5 border border-border/40 dark:border-border/10 rounded-xl hover:bg-teal-500/5 dark:hover:bg-teal-500/10 hover:border-teal-500/20 transition-all duration-200">
                    <div className="min-w-0">
                      <div className="text-xs font-bold text-foreground flex items-center gap-1.5 truncate">
                        <span>{diag.condition}</span>
                        <RAGSourceChip 
                          source={{
                            title: `Clinical Guideline: ${diag.condition} (${diag.icd10})`,
                            chunk_id: `guide_${diag.icd10.replace(/\./g, '_').toLowerCase()}`
                          }}
                          label={diag.icd10}
                        />
                      </div>
                      <p className="text-[10px] text-muted-foreground mt-1 font-semibold">Probability Match: {diag.probability}</p>
                    </div>
                    {/* Visual Probability meter */}
                    <div className="w-24 shrink-0 bg-zinc-100 dark:bg-zinc-850 rounded-full h-1.5 overflow-hidden">
                      <div className="bg-teal-500 h-full rounded-full" style={{ 
                        width: (() => {
                          const prob = String(diag.probability || '').toLowerCase();
                          if (prob.includes('%')) return prob;
                          const num = Number(prob);
                          if (!isNaN(num)) return num <= 1 ? `${num * 100}%` : `${num}%`;
                          if (prob === 'high' || prob === 'strong') return '90%';
                          if (prob === 'medium' || prob === 'moderate') return '60%';
                          if (prob === 'low' || prob === 'weak') return '30%';
                          return '50%';
                        })()
                      }} />
                    </div>
                  </div>
                ))
              )}

              {/* Medical Sources & Guidelines */}
              {differential_diagnoses.length > 0 && (
                <div className="pt-4 border-t border-border/40 mt-4 space-y-2">
                  <h4 className="text-[10px] font-extrabold text-zinc-500 dark:text-zinc-500 uppercase tracking-widest flex items-center gap-1.5">
                    <BookOpen className="w-3.5 h-3.5 text-teal-600" /> Medical Sources & Guidelines
                  </h4>
                  <div className="flex flex-wrap gap-2">
                    {Array.from(new Set(differential_diagnoses.map(d => d.icd10))).map((icd10) => {
                      const diag = differential_diagnoses.find(d => d.icd10 === icd10);
                      const source = {
                        title: `Clinical Guideline: ${diag.condition} (${diag.icd10})`,
                        chunk_id: `guide_${diag.icd10.replace(/\./g, '_').toLowerCase()}`
                      };
                      return <RAGSourceChip key={icd10} source={source} />;
                    })}
                  </div>
                </div>
              )}
            </CardContent>
          </Card>

          {/* Advice and Seek Care Card */}
          <Card className="border border-border/60 bg-card/65 dark:bg-card/45 backdrop-blur-md shadow-sm rounded-2xl overflow-hidden">
            <CardHeader className="pb-3 border-b border-border/40">
              <CardTitle className="text-[10px] font-extrabold text-zinc-500 dark:text-zinc-500 uppercase tracking-widest flex items-center gap-1.5">
                <BookOpen className="w-4 h-4 text-teal-600" /> AI Doctor Clinical Advice
              </CardTitle>
            </CardHeader>
            <CardContent className="space-y-4 pt-4">
              <div>
                <h4 className="text-xs font-bold text-foreground">Recommendations</h4>
                <p className="text-xs text-muted-foreground mt-1 leading-relaxed whitespace-pre-line font-semibold">{advice}</p>
              </div>
              <div className="pt-4 border-t border-border/40">
                <h4 className="text-xs font-bold text-orange-600 dark:text-orange-400 flex items-center gap-1">
                  <AlertTriangle className="w-4 h-4 animate-pulse" /> When to Seek Care
                </h4>
                <p className="text-xs text-muted-foreground mt-1 leading-relaxed font-semibold">{when_to_seek_care}</p>
              </div>
            </CardContent>
          </Card>
        </div>
      </div>
    </div>
  );
}
