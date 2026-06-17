import React from 'react';

export default function BiomarkerChart({ value, low, high, status }) {
  const s = String(status || '').toLowerCase();
  
  // Determine color and default percentage based on status
  let statusColor = 'bg-emerald-500 dark:bg-emerald-400';
  let defaultPercent = 50;
  
  if (s === 'low') {
    statusColor = 'bg-blue-500 dark:bg-blue-400';
    defaultPercent = 25;
  } else if (s === 'high') {
    statusColor = 'bg-orange-500 dark:bg-orange-400';
    defaultPercent = 75;
  } else if (s === 'critical') {
    statusColor = 'bg-red-500 dark:bg-red-400';
    defaultPercent = 90;
  }

  // Parse bounds and values to ensure correct math
  const lowNum = low !== null && low !== undefined && low !== 'N/A' && low !== '' ? Number(low) : NaN;
  const highNum = high !== null && high !== undefined && high !== 'N/A' && high !== '' ? Number(high) : NaN;
  const valNum = value !== null && value !== undefined && value !== 'N/A' && value !== '' ? Number(value) : NaN;

  const hasBounds = !isNaN(lowNum) && !isNaN(highNum);
  const hasValue = !isNaN(valNum);

  let percentage;
  let normalLeft = 0;
  let normalWidth = 0;

  if (hasBounds && hasValue) {
    const diff = highNum - lowNum;
    if (diff > 0) {
      const minBound = lowNum - diff * 0.5;
      const maxBound = highNum + diff * 0.5;

      percentage = ((valNum - minBound) / (maxBound - minBound)) * 100;
      percentage = Math.max(5, Math.min(95, percentage));

      normalLeft = ((lowNum - minBound) / (maxBound - minBound)) * 100;
      normalWidth = (diff / (maxBound - minBound)) * 100;
    } else {
      percentage = defaultPercent;
    }
  } else {
    percentage = defaultPercent;
  }

  return (
    <div className="relative w-full py-3 flex items-center">
      {/* Background track */}
      <div className="h-1.5 bg-slate-200 dark:bg-slate-800 rounded-full w-full relative overflow-hidden">
        {/* Status progress fill */}
        <div
          className={`absolute h-1.5 ${statusColor} rounded-full transition-all duration-500`}
          style={{ left: '0%', width: `${percentage}%` }}
        />
        
        {hasBounds && (
          /* Normal range highlight overlay */
          <div
            className="absolute h-1.5 bg-emerald-500/20 dark:bg-emerald-400/25"
            style={{ left: `${normalLeft}%`, width: `${normalWidth}%` }}
          />
        )}
      </div>

      {/* Current value pin */}
      <div
        className={`absolute w-3 h-3 bg-white dark:bg-slate-900 border-2 rounded-full shadow-md transition-all duration-500 ${
          s === 'low' ? 'border-blue-500' :
          s === 'high' ? 'border-orange-500' :
          s === 'critical' ? 'border-red-500' : 'border-emerald-500'
        }`}
        style={{ 
          left: `calc(${percentage}% - 6px)`,
          top: '50%',
          transform: 'translateY(-50%)'
        }}
      />
    </div>
  );
}

