import React from 'react';

export default function HealthScoreGauge({ score = 75 }) {
  const radius = 60;
  const stroke = 6;
  const normalizedRadius = radius - stroke * 1.5;
  const circumference = normalizedRadius * 2 * Math.PI;
  const strokeDashoffset = circumference - (score / 100) * circumference;

  const getGradientId = (val) => {
    if (val >= 80) return 'gauge-emerald';
    if (val >= 60) return 'gauge-indigo';
    if (val >= 45) return 'gauge-amber';
    return 'gauge-red';
  };

  const getTextColorClass = (val) => {
    if (val >= 80) return 'text-emerald-600 dark:text-emerald-400';
    if (val >= 60) return 'text-indigo-600 dark:text-indigo-400';
    if (val >= 45) return 'text-amber-600 dark:text-amber-400';
    return 'text-red-600 dark:text-red-400';
  };

  const activeGradient = getGradientId(score);
  const textColor = getTextColorClass(score);

  return (
    <div className="relative flex flex-col items-center justify-center p-2 select-none">
      <svg height={radius * 2} width={radius * 2} className="rotate-[-90deg] drop-shadow-[0_2px_8px_rgba(0,0,0,0.08)] dark:drop-shadow-[0_4px_12px_rgba(0,0,0,0.2)]">
        <defs>
          <linearGradient id="gauge-emerald" x1="0%" y1="0%" x2="100%" y2="100%">
            <stop offset="0%" stopColor="#10b981" />
            <stop offset="100%" stopColor="#0d9488" />
          </linearGradient>
          <linearGradient id="gauge-indigo" x1="0%" y1="0%" x2="100%" y2="100%">
            <stop offset="0%" stopColor="#6366f1" />
            <stop offset="100%" stopColor="#4f46e5" />
          </linearGradient>
          <linearGradient id="gauge-amber" x1="0%" y1="0%" x2="100%" y2="100%">
            <stop offset="0%" stopColor="#f59e0b" />
            <stop offset="100%" stopColor="#d97706" />
          </linearGradient>
          <linearGradient id="gauge-red" x1="0%" y1="0%" x2="100%" y2="100%">
            <stop offset="0%" stopColor="#ef4444" />
            <stop offset="100%" stopColor="#b91c1c" />
          </linearGradient>
          
          <filter id="gauge-glow" x="-20%" y="-20%" width="140%" height="140%">
            <feGaussianBlur stdDeviation="2.5" result="blur" />
            <feComposite in="SourceGraphic" in2="blur" operator="over" />
          </filter>
        </defs>

        {/* Outer subtle shadow/track ring */}
        <circle
          className="text-zinc-100 dark:text-zinc-800/60 stroke-current"
          strokeWidth={stroke + 2}
          fill="transparent"
          r={normalizedRadius}
          cx={radius}
          cy={radius}
        />

        {/* Active colored path with gradient and glow */}
        <circle
          stroke={`url(#${activeGradient})`}
          strokeWidth={stroke}
          strokeDasharray={circumference + ' ' + circumference}
          style={{ strokeDashoffset }}
          strokeLinecap="round"
          fill="transparent"
          r={normalizedRadius}
          cx={radius}
          cy={radius}
          className="transition-all duration-1000 ease-out"
          filter="url(#gauge-glow)"
        />
      </svg>
      
      {/* Center score details */}
      <div className="absolute flex flex-col items-center justify-center text-center">
        <span className={`text-3xl font-black tracking-tight leading-none ${textColor} animate-in fade-in zoom-in-75 duration-700`}>
          {score}
        </span>
        <span className="text-[8.5px] text-zinc-400 dark:text-zinc-500 font-extrabold tracking-[0.18em] mt-1.5 uppercase select-none">
          Index
        </span>
      </div>
    </div>
  );
}

