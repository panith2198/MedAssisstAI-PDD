import React from 'react';
import { cn } from '../../lib/utils';
import BiomarkerChart from './BiomarkerChart';
import { TrendingDown, TrendingUp, CheckCircle, AlertTriangle } from 'lucide-react';

export default function BiomarkerRow({ biomarker }) {
  const { name, value, unit, status, reference_low, reference_high, flag } = biomarker;

  const getStatusStyles = (status) => {
    const s = String(status || '').toLowerCase();
    if (s === 'low') {
      return {
        bg: 'bg-blue-50 dark:bg-blue-950/20 text-blue-700 dark:text-blue-400 border-blue-200 dark:border-blue-900/50',
        icon: <TrendingDown className="w-3.5 h-3.5 mr-1" />,
      };
    }
    if (s === 'high') {
      return {
        bg: 'bg-orange-50 dark:bg-orange-950/20 text-orange-700 dark:text-orange-400 border-orange-200 dark:border-orange-900/50',
        icon: <TrendingUp className="w-3.5 h-3.5 mr-1" />,
      };
    }
    if (s === 'critical') {
      return {
        bg: 'bg-red-50 dark:bg-red-950/20 text-red-700 dark:text-red-400 border-red-200 dark:border-red-900/50 animate-pulse',
        icon: <AlertTriangle className="w-3.5 h-3.5 mr-1" />,
      };
    }
    return {
      bg: 'bg-emerald-50 dark:bg-emerald-950/20 text-emerald-700 dark:text-emerald-400 border-emerald-200 dark:border-emerald-900/50',
      icon: <CheckCircle className="w-3.5 h-3.5 mr-1" />,
    };
  };

  const currentStyles = getStatusStyles(status);

  return (
    <div className="flex flex-col sm:flex-row sm:items-center justify-between py-3.5 border-b border-border/40 last:border-0 hover:bg-muted/10 px-3 rounded-xl transition-all duration-200 gap-3">
      {/* Left section: Name and Reference Range */}
      <div className="flex-grow min-w-0 pr-2">
        <h4 className="font-bold text-slate-808 dark:text-slate-202 text-xs truncate" title={name}>
          {name}
        </h4>
        <p className="text-[10px] text-muted-foreground mt-0.5 font-medium">
          Ref Range: {reference_low ?? 'N/A'} - {reference_high ?? 'N/A'} {unit}
        </p>
      </div>

      {/* Right section: Value, Chart, and Status Badge */}
      <div className="flex items-center gap-3 shrink-0 justify-between sm:justify-end">
        {/* Value and Unit */}
        <div className="flex items-baseline gap-1 min-w-[70px] text-right">
          <span className="text-xs font-black text-slate-900 dark:text-white">{value ?? 'N/A'}</span>
          <span className="text-[9px] font-bold text-muted-foreground">{unit}</span>
        </div>

        {/* Chart (responsive width, visible across all devices) */}
        <div className="w-20 sm:w-28 shrink-0">
          <BiomarkerChart
            value={value}
            low={reference_low}
            high={reference_high}
            status={status}
          />
        </div>

        {/* Status Badge */}
        <span
          className={cn(
            'inline-flex items-center px-2 py-0.5 rounded text-[9px] font-black border uppercase tracking-wider font-mono shadow-sm',
            currentStyles.bg
          )}
        >
          {currentStyles.icon}
          {flag || status || 'Normal'}
        </span>
      </div>
    </div>
  );
}
