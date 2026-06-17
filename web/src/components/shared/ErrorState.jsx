import React from 'react';
import { AlertCircle, RotateCcw } from 'lucide-react';

export default function ErrorState({ title = 'Something went wrong', message = 'Unable to connect to medical services API.', onRetry }) {
  return (
    <div className="flex flex-col items-center justify-center p-8 bg-popover text-popover-foreground border border-border/80 rounded-2xl shadow-sm max-w-md w-full mx-auto my-6 text-center animate-in fade-in duration-300">
      <div className="flex items-center justify-center w-12 h-12 rounded-full bg-red-50 dark:bg-red-950/20 text-red-600 dark:text-red-400 mb-4">
        <AlertCircle className="w-6 h-6" />
      </div>
      <h3 className="text-base font-bold text-slate-800 dark:text-slate-100">{title}</h3>
      <p className="text-xs text-slate-500 dark:text-slate-400 mt-2 mb-6 leading-relaxed">{message}</p>
      
      {onRetry && (
        <button
          onClick={onRetry}
          className="inline-flex items-center px-4 py-2 text-xs font-semibold text-white bg-slate-900 dark:bg-slate-850 hover:bg-slate-850 dark:hover:bg-slate-750 border border-transparent rounded-lg shadow-sm focus:outline-none transition-colors duration-200"
        >
          <RotateCcw className="w-3.5 h-3.5 mr-1.5" />
          Retry Request
        </button>
      )}
    </div>
  );
}
