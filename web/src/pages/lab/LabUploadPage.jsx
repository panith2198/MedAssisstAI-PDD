import React, { useState } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import FileUploadZone from '../../components/shared/FileUploadZone';
import MedDisclaimer from '../../components/shared/MedDisclaimer';
import { useLabReports } from '../../hooks/useLabReports';
import { ROUTES } from '../../config/routes';
import { Card, CardHeader, CardTitle, CardDescription, CardContent } from '../../components/ui/card';
import { FileSpreadsheet, Clock, Loader2, ArrowLeft, Trash2 } from 'lucide-react';
import ConfirmDialog from '../../components/shared/ConfirmDialog';
import { Button } from '../../components/ui/button';

export default function LabUploadPage() {
  const { upload, isUploading, reports, isLoadingReports, deleteReport, isDeleting: isDeletingReport } = useLabReports();
  const [errorMsg, setErrorMsg] = useState('');
  const [itemToDelete, setItemToDelete] = useState(null);
  const navigate = useNavigate();

  const handleFileSelect = async (file) => {
    setErrorMsg('');
    try {
      const response = await upload(file);
      // Route immediately to results page where it polls processing status
      navigate(ROUTES.LAB_RESULT.replace(':reportId', response.report_id));
    } catch (err) {
      setErrorMsg(err.response?.data?.detail || 'Failed to upload document.');
    }
  };

  const handleDeleteConfirm = async () => {
    if (!itemToDelete) return;
    try {
      await deleteReport(itemToDelete.uuid);
      setItemToDelete(null);
    } catch (err) {
      console.error('Failed to delete lab report:', err);
    }
  };

  const historyItems = reports || [];


  return (
    <div className="space-y-6 animate-in fade-in duration-300 select-none">
      {/* Page Header */}
      <div className="space-y-3">
        <div className="flex items-center gap-1.5 text-xs text-slate-450 dark:text-slate-500 font-semibold select-none">
          <Link to={ROUTES.DASHBOARD} className="hover:text-teal-600 dark:hover:text-teal-400 transition-colors">Dashboard</Link>
          <span className="text-[10px] text-slate-300 dark:text-slate-700">&gt;</span>
          <span className="text-slate-700 dark:text-slate-300 font-black">Lab Reports</span>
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
                Lab Report Parser
              </h1>
              <p className="text-[11px] text-slate-500 dark:text-slate-400 font-semibold leading-relaxed">
                Upload clinical diagnostic panel sheets to automatically structure and log biomarker concentrations.
              </p>
            </div>
          </div>
        </div>
        
        <div className="border-b border-slate-100 dark:border-slate-850/60 pb-3" />
      </div>

      <MedDisclaimer />

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Left Column: Upload Zone */}
        <div className="lg:col-span-2 space-y-6">
          <Card className="border border-border/60 bg-card/65 dark:bg-card/45 backdrop-blur-md shadow-sm rounded-2xl overflow-hidden">
            <CardHeader className="flex flex-row items-center justify-between pb-4 border-b border-border/40">
              <div className="space-y-1">
                <CardTitle className="text-[10px] font-extrabold text-slate-500 dark:text-slate-400 uppercase tracking-widest flex items-center gap-1.5">
                  <FileSpreadsheet className="w-4.5 h-4.5 text-teal-600" /> Upload Diagnostic Panel
                </CardTitle>
                <CardDescription className="text-[10px] text-muted-foreground font-semibold leading-relaxed">
                  Upload document PDFs or images of blood panels, metabolic reports, lipid metrics, etc.
                </CardDescription>
              </div>
            </CardHeader>
            <CardContent className="pt-6">
              {errorMsg && (
                <div className="flex items-center gap-1.5 p-3.5 rounded-lg border border-red-205 bg-red-50 text-red-700 dark:border-red-950/20 dark:bg-red-950/10 dark:text-red-400 text-xs font-semibold mb-4">
                  <span>{errorMsg}</span>
                </div>
              )}

              <FileUploadZone onFileSelect={handleFileSelect} isUploading={isUploading} />
            </CardContent>
          </Card>
        </div>

        {/* Right Column: Parser History */}
        <div className="lg:col-span-1">
          <Card className="border border-border/60 bg-card/65 dark:bg-card/45 backdrop-blur-md shadow-sm rounded-2xl overflow-hidden flex flex-col h-full max-h-[640px]">
            <CardHeader className="pb-3 border-b border-border/40">
              <CardTitle className="text-[10px] font-extrabold text-slate-500 dark:text-slate-400 uppercase tracking-widest flex items-center gap-1.5">
                <Clock className="w-4 h-4 text-teal-600" /> Parser History
              </CardTitle>
              <CardDescription className="text-[10px] text-muted-foreground font-semibold">
                Quick access to your past parsed lab reports.
              </CardDescription>
            </CardHeader>
            <CardContent className="flex-grow overflow-y-auto pt-4 space-y-3.5 pr-2 max-h-[500px]">
              {isLoadingReports ? (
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
                      Your uploaded reports will be archived here.
                    </p>
                  </div>
                </div>
              ) : (
                historyItems.map((item) => (
                  <Link
                    key={item.id || item.uuid}
                    to={ROUTES.LAB_RESULT.replace(':reportId', item.uuid)}
                    className="flex flex-col p-3 border border-border/45 dark:border-border rounded-xl hover:bg-teal-500/5 dark:hover:bg-teal-500/10 hover:border-teal-500/20 transition-all duration-200 cursor-pointer gap-2 group bg-white/20 dark:bg-zinc-900/30"
                  >
                    <div className="flex items-center justify-between gap-2">
                      <span className="text-[10px] font-black text-foreground truncate max-w-[120px] group-hover:text-teal-600 dark:group-hover:text-teal-400 transition-colors" title={item.file_name}>
                        {item.file_name || 'Lab Report'}
                      </span>
                      <div className="flex items-center gap-1.5 shrink-0">
                        <span className={`text-[8px] font-black px-1.5 py-0.5 rounded uppercase font-mono border ${
                          item.status === 'completed' ? 'bg-emerald-500/10 text-emerald-600 dark:text-emerald-400 border-emerald-500/20' :
                          item.status === 'processing' ? 'bg-amber-500/10 text-amber-600 dark:text-amber-400 border-amber-500/20' :
                          'bg-red-500/10 text-red-600 dark:text-red-400 border-red-500/20'
                        }`}>
                          {item.status}
                        </span>
                        <Button
                          variant="ghost"
                          size="icon"
                          onClick={(e) => {
                            e.preventDefault();
                            e.stopPropagation();
                            setItemToDelete(item);
                          }}
                          className="h-6 w-6 text-zinc-400 hover:text-red-500 hover:bg-red-50 dark:hover:bg-red-950/20 transition-colors cursor-pointer rounded-md opacity-0 group-hover:opacity-100"
                          title="Delete lab report"
                        >
                          <Trash2 className="w-3 h-3" />
                        </Button>
                      </div>
                    </div>
                    <p className="text-[10px] text-muted-foreground line-clamp-2 leading-relaxed font-semibold">
                      {item.summary || `Lab file processed successfully.`}
                    </p>
                    {item.created_at && (
                      <span className="text-[8px] text-slate-400 dark:text-slate-500 font-medium">
                        Uploaded: {new Date(item.created_at).toLocaleDateString()}
                      </span>
                    )}
                  </Link>
                ))
              )}
            </CardContent>
          </Card>
        </div>
      </div>

      <ConfirmDialog
        open={itemToDelete !== null}
        onOpenChange={(open) => !open && setItemToDelete(null)}
        title="Delete Lab Report"
        description={`Are you sure you want to delete "${itemToDelete?.file_name || 'this report'}"? This action cannot be undone.`}
        onConfirm={handleDeleteConfirm}
        isPending={isDeletingReport}
      />
    </div>
  );
}
