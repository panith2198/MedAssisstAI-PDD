import React from 'react';
import { Loader2 } from 'lucide-react';

export default function LoadingOverlay({ message = 'Loading, please wait...' }) {
  return (
    <div className="fixed inset-0 z-50 flex flex-col items-center justify-center bg-slate-900/40 backdrop-blur-md transition-all duration-300">
      <div className="flex flex-col items-center bg-popover/95 text-popover-foreground border border-border p-8 rounded-2xl shadow-xl max-w-sm w-full mx-4">
        <Loader2 className="w-10 h-10 text-teal-600 dark:text-teal-400 animate-spin mb-4" />
        <p className="text-sm font-semibold text-slate-800 dark:text-slate-200 text-center">{message}</p>
        <p className="text-xs text-slate-400 dark:text-slate-500 text-center mt-1">MedAssist AI is syncronizing data...</p>
      </div>
    </div>
  );
}
