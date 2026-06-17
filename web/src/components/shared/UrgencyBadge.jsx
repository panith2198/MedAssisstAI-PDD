import React from 'react';
import { cn } from '../../lib/utils';
import { ShieldAlert, Info, AlertTriangle, Flame } from 'lucide-react';

export default function UrgencyBadge({ level }) {
  const normalized = String(level).toLowerCase();

  let styles = '';
  let icon = null;
  let label = '';

  switch (normalized) {
    case 'emergency':
      styles = 'bg-red-50 text-red-700 border-red-200 dark:bg-red-950/30 dark:text-red-400 dark:border-red-900/50 animate-pulse';
      icon = <Flame className="w-3.5 h-3.5 mr-1 text-red-600 dark:text-red-400" />;
      label = 'Emergency Care Required';
      break;
    case 'high':
      styles = 'bg-orange-50 text-orange-700 border-orange-200 dark:bg-orange-950/30 dark:text-orange-400 dark:border-orange-900/50';
      icon = <ShieldAlert className="w-3.5 h-3.5 mr-1 text-orange-600 dark:text-orange-400" />;
      label = 'High Urgency';
      break;
    case 'medium':
      styles = 'bg-amber-50 text-amber-700 border-amber-200 dark:bg-amber-950/30 dark:text-amber-400 dark:border-amber-900/50';
      icon = <AlertTriangle className="w-3.5 h-3.5 mr-1 text-amber-600 dark:text-amber-400" />;
      label = 'Medium Urgency';
      break;
    case 'low':
    default:
      styles = 'bg-emerald-50 text-emerald-700 border-emerald-200 dark:bg-emerald-950/30 dark:text-emerald-400 dark:border-emerald-900/50';
      icon = <Info className="w-3.5 h-3.5 mr-1 text-emerald-600 dark:text-emerald-400" />;
      label = 'Low Urgency / Self Care';
      break;
  }

  return (
    <span
      className={cn(
        'inline-flex items-center px-2.5 py-1 rounded-full text-xs font-semibold border transition-all duration-300 shadow-sm',
        styles
      )}
    >
      {icon}
      {label}
    </span>
  );
}
