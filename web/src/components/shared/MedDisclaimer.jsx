import React from 'react';
import { AlertCircle } from 'lucide-react';

export default function MedDisclaimer() {
  return (
    <div className="flex items-start gap-3 p-4 bg-amber-50/40 dark:bg-amber-950/10 border border-amber-200/50 dark:border-amber-900/30 rounded-xl text-amber-800 dark:text-amber-300">
      <AlertCircle className="w-5 h-5 shrink-0 text-amber-600 dark:text-amber-400 mt-0.5" />
      <div>
        <h5 className="text-xs font-bold leading-normal">Clinical AI Safety Advisory Disclaimer</h5>
        <p className="text-[11px] leading-relaxed opacity-90 mt-1">
          MedAssist AI uses Mistral LLM reasoning and retrieval algorithms to analyze symptoms and laboratory reports. 
          All suggestions, anomalies, and differential analyses provided are for informational, guidance, and educational purposes only. 
          They **do not** constitute formal medical advice, prescription diagnostics, or clinical treatment plans. 
          Always consult with a qualified healthcare physician or medical practitioner before making clinical decisions.
        </p>
      </div>
    </div>
  );
}
