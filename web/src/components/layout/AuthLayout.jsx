import React from 'react';
import { Outlet } from 'react-router-dom';
import { Activity } from 'lucide-react';

export default function AuthLayout() {

  return (
    <div className="min-h-screen bg-background text-foreground flex flex-col md:flex-row transition-colors duration-300">
      
      {/* Branding Column - Left (Desktop) */}
      <div className="hidden md:flex md:w-[42%] bg-slate-950 dark:bg-slate-950/40 relative items-center justify-center p-12 overflow-hidden border-r border-border/65">
        
        {/* Subtle grid background & decorative shapes */}
        <div className="absolute inset-0 opacity-[0.03] dark:opacity-[0.06] bg-[linear-gradient(to_right,#808080_1px,transparent_1px),linear-gradient(to_bottom,#808080_1px,transparent_1px)] bg-[size:28px_28px] pointer-events-none" />
        <div className="absolute top-1/4 left-1/4 w-72 h-72 rounded-full bg-teal-500/10 blur-[90px] pointer-events-none" />
        <div className="absolute bottom-1/4 right-1/4 w-60 h-60 rounded-full bg-indigo-500/10 blur-[90px] pointer-events-none" />

        <div className="relative flex flex-col max-w-sm z-10 text-white space-y-6">
          <div className="flex items-center gap-2.5">
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 72 72" fill="none" className="w-10 h-10 shrink-0">
              <path fill="#0d9488" fillRule="evenodd" d="M24,16 H48 A8,8 0 0 1 56,24 V48 A8,8 0 0 1 48,56 H24 A8,8 0 0 1 16,48 V24 A8,8 0 0 1 24,16 Z M32,26 H40 V32 H46 V40 H40 V46 H32 V40 H26 V32 H32 Z" />
            </svg>
            <span className="font-black text-lg tracking-tight uppercase">MedAssist AI</span>
          </div>

          <div className="space-y-3">
            <h2 className="text-2xl font-black leading-snug tracking-tight">
              AI-Powered Clinical Analysis & Health Parameters Logs
            </h2>
            <p className="text-xs text-slate-400 leading-relaxed font-semibold">
              Evaluate natural symptom records, structure lab PDF documents with EasyOCR, and track vital biomarker ranges using secure retrieval networks.
            </p>
          </div>
          
          <div className="pt-8 border-t border-slate-800/80 flex items-center gap-3">
            <div className="text-teal-400 font-black text-xs uppercase tracking-wider">Clinical Grounding RAG Active</div>
            <div className="w-2 h-2 rounded-full bg-emerald-500 animate-ping" />
          </div>
        </div>
      </div>

      {/* Inputs Column - Right */}
      <div className="flex-1 flex items-center justify-center p-6 sm:p-12 relative bg-background">
        <div className="w-full max-w-md animate-in fade-in slide-in-from-bottom-4 duration-300">
          <div className="md:hidden flex items-center justify-center gap-2.5 mb-8">
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 72 72" fill="none" className="w-8 h-8 shrink-0">
              <path fill="#0d9488" fillRule="evenodd" d="M24,16 H48 A8,8 0 0 1 56,24 V48 A8,8 0 0 1 48,56 H24 A8,8 0 0 1 16,48 V24 A8,8 0 0 1 24,16 Z M32,26 H40 V32 H46 V40 H40 V46 H32 V40 H26 V32 H32 Z" />
            </svg>
            <span className="font-black text-lg text-foreground uppercase tracking-tight">MedAssist AI</span>
          </div>
          <Outlet />
        </div>
      </div>
    </div>
  );
}
