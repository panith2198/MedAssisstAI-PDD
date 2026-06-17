import React, { useEffect, useState } from 'react';
import { useParams, useNavigate, Link } from 'react-router-dom';
import PageHeader from '../../components/shared/PageHeader';
import BiomarkerRow from '../../components/shared/BiomarkerRow';
import MedDisclaimer from '../../components/shared/MedDisclaimer';
import { useLabReports } from '../../hooks/useLabReports';
import { useChat } from '../../hooks/useChat';
import { Card, CardHeader, CardTitle, CardContent } from '../../components/ui/card';
import { Button } from '../../components/ui/button';
import { useLabReportStore } from '../../store/labReportStore';
import { 
  ArrowLeft, MessageSquare, AlertTriangle, ShieldCheck, 
  Activity, BookOpen, Loader2 
} from 'lucide-react';
import { ROUTES } from '../../config/routes';
import RAGSourceChip from '../../components/shared/RAGSourceChip';

export default function LabResultPage() {
  const { reportId } = useParams();
  const navigate = useNavigate();
  const { useStatusQuery, getFileBlob } = useLabReports();
  const { createConversation } = useChat();

  const { data: currentReport, isLoading, error } = useStatusQuery(reportId);

  const [fileUrl, setFileUrl] = useState(null);
  const [fileError, setFileError] = useState(false);
  const [fileLoading, setFileLoading] = useState(false);

  useEffect(() => {
    if (!reportId) return;
    let objectUrl = null;
    const fetchFile = async () => {
      setFileLoading(true);
      setFileError(false);
      try {
        const blob = await getFileBlob(reportId);
        objectUrl = URL.createObjectURL(blob);
        setFileUrl(objectUrl);
      } catch (err) {
        console.error('Failed to retrieve file content:', err);
        setFileError(true);
      } finally {
        setFileLoading(false);
      }
    };
    fetchFile();
    return () => {
      if (objectUrl) {
        URL.revokeObjectURL(objectUrl);
      }
    };
  }, [reportId, getFileBlob]);

  const handleCreateChat = async () => {
    if (!reportId) return;
    try {
      const res = await createConversation({
        context_type: 'lab',
        reference_id: reportId,
        title: `Lab Report Analysis: ${currentReport?.summary?.slice(0, 30) || 'Unspecified'}`,
      });
      navigate(ROUTES.CHAT);
    } catch (err) {}
  };

  if (isLoading || (currentReport && currentReport.status === 'processing')) {
    return (
      <div className="flex flex-col items-center justify-center py-20 text-slate-400">
        <Loader2 className="w-10 h-10 animate-spin text-teal-600 mb-4" />
        <p className="text-sm font-bold text-slate-805">Parsing Lab Report...</p>
        <p className="text-xs text-slate-400 dark:text-slate-500 mt-1 max-w-xs text-center leading-relaxed font-semibold">
          MedAssist AI is running layout OCR diagnostics and extracting biomarker ranges. This may take 5-10 seconds.
        </p>
      </div>
    );
  }

  if (error || (currentReport && currentReport.status === 'failed')) {
    return (
      <div className="text-center py-20 space-y-4">
        <p className="text-sm text-red-500 font-bold">Failed to process lab report parsing.</p>
        <Link to={ROUTES.LAB_UPLOAD}>
          <Button size="sm">Go Back</Button>
        </Link>
      </div>
    );
  }

  if (!currentReport) return null;

  const {
    biomarkers,
    summary,
    ai_analysis,
    anomalies,
  } = currentReport;

  const keyFindings = ai_analysis?.key_findings || [];
  const recommendations = ai_analysis?.recommendations || [];
  
  const isPdf = currentReport?.file_type === 'pdf' || currentReport?.file_name?.toLowerCase().endsWith('.pdf');

  return (
    <div className="space-y-6 animate-in fade-in duration-300 select-none">
      {/* Page Header */}
      <div className="space-y-3">
        <div className="flex items-center gap-1.5 text-xs text-slate-450 dark:text-slate-500 font-semibold select-none">
          <Link to={ROUTES.DASHBOARD} className="hover:text-teal-600 dark:hover:text-teal-400 transition-colors">Dashboard</Link>
          <span className="text-[10px] text-slate-300 dark:text-slate-700">&gt;</span>
          <Link to={ROUTES.LAB_UPLOAD} className="hover:text-teal-600 dark:hover:text-teal-400 transition-colors">Lab Reports</Link>
          <span className="text-[10px] text-slate-300 dark:text-slate-700">&gt;</span>
          <span className="text-slate-700 dark:text-slate-300 font-black">Extraction Report</span>
        </div>

        <div className="flex items-center justify-between">
          <div className="flex items-center gap-3">
            <Link 
              to={ROUTES.LAB_UPLOAD} 
              className="flex h-9 w-9 items-center justify-center rounded-lg border border-teal-150/40 dark:border-teal-900/30 bg-teal-50/20 dark:bg-teal-950/20 hover:bg-teal-600 hover:text-white dark:hover:bg-teal-600 dark:hover:text-white text-teal-600 dark:text-teal-400 transition-all duration-200 shrink-0 shadow-sm"
            >
              <ArrowLeft className="w-4 h-4" />
            </Link>
            <h1 className="text-xl md:text-2xl font-black tracking-tight text-slate-900 dark:text-white leading-none">
              Lab Extraction Report
            </h1>
          </div>
        </div>
        
        <div className="border-b border-slate-100 dark:border-slate-850/60 pb-3" />
      </div>

      <MedDisclaimer />

      {/* Main Responsive Grid Layout */}
      <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-12 gap-6 xl:h-[calc(100vh-210px)] xl:min-h-[600px]">
        {/* Column 1: Document Preview */}
        <div className="md:col-span-1 xl:col-span-4 flex flex-col xl:h-full min-h-[500px] xl:min-h-0">
          <Card className="border border-border/60 bg-card/65 dark:bg-card/45 backdrop-blur-md shadow-sm rounded-2xl overflow-hidden flex flex-col h-full">
            <CardHeader className="pb-3 border-b border-border/40">
              <CardTitle className="text-[10px] font-extrabold text-slate-500 dark:text-slate-400 uppercase tracking-widest flex items-center gap-1.5">
                <BookOpen className="w-4 h-4 text-teal-600" /> Document Preview
              </CardTitle>
            </CardHeader>
            <CardContent className="flex-grow p-4 flex flex-col min-h-[400px] xl:min-h-0 h-full">
              {fileLoading ? (
                <div className="flex-grow flex flex-col items-center justify-center py-20 text-muted-foreground gap-2">
                  <Loader2 className="w-6 h-6 animate-spin text-teal-600" />
                  <p className="text-[10px] font-bold uppercase tracking-wider">Loading preview...</p>
                </div>
              ) : fileError ? (
                <div className="flex-grow flex flex-col items-center justify-center py-20 text-center gap-3">
                  <AlertTriangle className="w-8 h-8 text-amber-500" />
                  <div>
                    <h4 className="text-[11px] font-bold text-foreground">Preview Unavailable</h4>
                    <p className="text-[10px] text-muted-foreground mt-1 max-w-[180px] leading-relaxed font-semibold">
                      Could not fetch document content.
                    </p>
                  </div>
                </div>
              ) : fileUrl ? (
                isPdf ? (
                  <iframe
                    src={fileUrl}
                    title="Document PDF Preview"
                    className="w-full h-full flex-grow rounded-xl border border-border/40 min-h-0"
                  />
                ) : (
                  <div className="w-full h-full flex-grow flex items-center justify-center overflow-hidden rounded-xl border border-border/40 bg-zinc-950/20 p-2 min-h-0">
                    <img
                      src={fileUrl}
                      alt="Lab Report Page"
                      className="w-full h-full object-contain rounded-lg max-h-[450px] xl:max-h-none"
                    />
                  </div>
                )
              ) : (
                <p className="text-xs text-muted-foreground m-auto">No preview file found.</p>
              )}
            </CardContent>
          </Card>
        </div>

        {/* Column 2: Anomalies & Summary */}
        <div className="md:col-span-1 xl:col-span-3 flex flex-col xl:h-full gap-6 min-h-0">
          {/* Anomalies Card */}
          <Card className="border border-border/60 bg-card/65 dark:bg-card/45 backdrop-blur-md shadow-sm rounded-2xl overflow-hidden flex flex-col flex-grow min-h-0">
            <CardHeader className="pb-3 border-b border-border/40">
              <CardTitle className="text-[10px] font-extrabold text-slate-500 dark:text-slate-400 uppercase tracking-widest flex items-center gap-1.5 text-orange-600 dark:text-orange-400">
                <AlertTriangle className="w-4 h-4 shrink-0 animate-bounce" /> Flagged Anomalies
              </CardTitle>
            </CardHeader>
            <CardContent className="space-y-3 pt-4 flex-grow overflow-y-auto min-h-0">
              {anomalies.length === 0 ? (
                <div className="flex items-center gap-2 p-3 bg-emerald-50 dark:bg-emerald-950/20 text-emerald-700 dark:text-emerald-400 border border-emerald-100/50 dark:border-emerald-900/30 rounded-xl">
                  <ShieldCheck className="w-4 h-4 shrink-0" />
                  <span className="text-xs font-semibold">All parameters within normal clinical reference boundaries.</span>
                </div>
              ) : (
                anomalies.map((anom, idx) => (
                  <div key={idx} className="p-3 border border-border/50 rounded-xl bg-white/20 dark:bg-zinc-900/30 animate-in fade-in duration-200 flex flex-col gap-1.5">
                    <div className="flex items-center justify-between gap-2">
                      <div className="flex items-center gap-1.5 min-w-0">
                        <span className="text-xs font-bold text-slate-808 dark:text-slate-202 truncate" title={anom.marker}>{anom.marker}</span>
                        <RAGSourceChip 
                          source={{
                            title: `Clinical Guideline: ${anom.marker} Abnormal Range Reference`,
                            chunk_id: `guide_biomarker_${anom.marker.toLowerCase().replace(/[^a-z0-9]/g, '_')}`
                          }}
                          label="Guideline"
                        />
                      </div>
                      <span className={`text-[9px] font-bold uppercase px-1.5 py-0.5 rounded border shrink-0 ${
                        anom.severity === 'critical' ? 'bg-red-500/10 text-red-600 dark:text-red-400 border-red-500/20 animate-pulse' : 'bg-orange-500/10 text-orange-600 dark:text-orange-400 border-orange-500/20'
                      }`}>
                        {anom.severity}
                      </span>
                    </div>
                    <p className="text-[11px] text-slate-500 dark:text-slate-400 leading-relaxed font-medium">{anom.finding}</p>
                  </div>
                ))
              )}

              {/* Medical Sources & Guidelines navigation */}
              {anomalies.length > 0 && (
                <div className="pt-4 border-t border-border/40 mt-4 space-y-2">
                  <h4 className="text-[10px] font-extrabold text-zinc-500 dark:text-zinc-500 uppercase tracking-widest flex items-center gap-1.5">
                    <BookOpen className="w-3.5 h-3.5 text-teal-600" /> Medical Guidelines RAG Sources
                  </h4>
                  <div className="flex flex-wrap gap-2">
                    {anomalies.map((anom, idx) => {
                      const clean_name = anom.marker.toLowerCase().replace(/[^a-z0-9]/g, '_');
                      const source = {
                        title: `Clinical Guideline: ${anom.marker} Abnormal Range Reference`,
                        chunk_id: `guide_biomarker_${clean_name}`
                      };
                      return <RAGSourceChip key={idx} source={source} label={`${anom.marker} Ref`} />;
                    })}
                  </div>
                </div>
              )}

              <Button onClick={handleCreateChat} variant="outline" size="sm" className="w-full text-xs font-semibold gap-1.5 h-10 border-input mt-4 cursor-pointer shrink-0">
                <MessageSquare className="w-4 h-4 text-teal-650" />
                Ask Follow-Up Chat
              </Button>
            </CardContent>
          </Card>

          {/* AI Findings Summary */}
          {summary && (
            <Card className="border border-border/60 bg-card/65 dark:bg-card/45 backdrop-blur-md shadow-sm rounded-2xl overflow-hidden flex flex-col shrink-0 max-h-[35%] xl:max-h-[30%] min-h-0">
              <CardHeader className="pb-3 border-b border-border/40">
                <CardTitle className="text-[10px] font-extrabold text-slate-500 dark:text-slate-400 uppercase tracking-widest">Clinical Summary</CardTitle>
              </CardHeader>
              <CardContent className="pt-4 overflow-y-auto flex-grow min-h-0">
                <p className="text-xs text-slate-600 dark:text-slate-400 leading-relaxed font-semibold">
                  {summary}
                </p>
              </CardContent>
            </Card>
          )}
        </div>

        {/* Column 3: Biomarkers details & recommendations */}
        <div className="md:col-span-2 xl:col-span-5 flex flex-col xl:h-full gap-6 min-h-0">
          {/* Biomarkers Table List */}
          <Card className="border border-border/60 bg-card/65 dark:bg-card/45 backdrop-blur-md shadow-sm rounded-2xl overflow-hidden flex flex-col flex-grow min-h-0">
            <CardHeader className="pb-3 border-b border-border/40">
              <CardTitle className="text-[10px] font-extrabold text-slate-500 dark:text-slate-400 uppercase tracking-widest">Extracted Biomarker Ranges</CardTitle>
            </CardHeader>
            <CardContent className="divide-y divide-slate-100 dark:divide-slate-850 pt-2 overflow-y-auto pr-1 flex-grow min-h-0">
              {biomarkers.length === 0 ? (
                <p className="text-xs text-slate-400 py-6 text-center">No biomarker parameters found in document.</p>
              ) : (
                biomarkers.map((bio, idx) => (
                  <BiomarkerRow key={idx} biomarker={bio} />
                ))
              )}
            </CardContent>
          </Card>

          {/* Recommendations Card */}
          {recommendations.length > 0 && (
            <Card className="border border-border/60 bg-card/65 dark:bg-card/45 backdrop-blur-md shadow-sm rounded-2xl overflow-hidden flex flex-col shrink-0 max-h-[45%] xl:max-h-[40%] min-h-0">
              <CardHeader className="pb-3 border-b border-border/40">
                <CardTitle className="text-[10px] font-extrabold text-slate-500 dark:text-slate-400 uppercase tracking-widest flex items-center gap-1">
                  <BookOpen className="w-4 h-4 text-teal-600" /> AI Recommendations
                </CardTitle>
              </CardHeader>
              <CardContent className="space-y-4 pt-4 overflow-y-auto flex-grow min-h-0">
                <div className="space-y-2">
                  <h4 className="text-xs font-bold text-slate-808 dark:text-white">Key Findings</h4>
                  <ul className="list-disc pl-4 space-y-1 text-xs text-slate-505 dark:text-slate-450 font-medium">
                    {keyFindings.map((finding, idx) => (
                      <li key={idx}>{finding}</li>
                    ))}
                  </ul>
                </div>
                <div className="pt-4 border-t border-border/85 space-y-2">
                  <h4 className="text-xs font-bold text-slate-808 dark:text-white">Dietary & lifestyle Recommendations</h4>
                  <ul className="list-disc pl-4 space-y-1 text-xs text-slate-505 dark:text-slate-450 font-semibold">
                    {recommendations.map((rec, idx) => (
                      <li key={idx}>{rec}</li>
                    ))}
                  </ul>
                </div>
              </CardContent>
            </Card>
          )}
        </div>
      </div>
    </div>
  );
}
