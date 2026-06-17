import React from 'react';
import { AreaChart, Area, XAxis, YAxis, CartesianGrid, Tooltip, ResponsiveContainer } from 'recharts';

const CustomTooltip = ({ active, payload, label }) => {
  if (active && payload && payload.length) {
    return (
      <div className="bg-popover/95 border border-border text-popover-foreground shadow-xl backdrop-blur-md px-3 py-2 rounded-lg text-xs font-sans select-none">
        {label && <p className="font-semibold text-foreground mb-1">{label}</p>}
        {payload.map((item, index) => (
          <div key={index} className="flex items-center gap-2 mt-0.5">
            <span 
              className="w-2.5 h-2.5 rounded-sm shrink-0" 
              style={{ backgroundColor: item.color || item.fill || '#0d9488' }}
            />
            <span className="text-muted-foreground font-medium">{item.name}:</span>
            <span className="font-mono font-bold text-foreground tabular-nums">
              {item.value}{item.unit || ''}
            </span>
          </div>
        ))}
      </div>
    );
  }
  return null;
};

export default function HealthScoreChart({ data = [] }) {
  const chartData = data.length > 0 ? data : [
    { date: 'Mon', score: 68 },
    { date: 'Tue', score: 70 },
    { date: 'Wed', score: 72 },
    { date: 'Thu', score: 78 },
    { date: 'Fri', score: 75 },
    { date: 'Sat', score: 82 },
    { date: 'Sun', score: 85 },
  ];

  return (
    <div className="w-full h-64 bg-popover text-popover-foreground border border-border/80 p-4 rounded-2xl shadow-sm">
      <h3 className="text-xs font-extrabold text-slate-800 dark:text-slate-200 uppercase tracking-wider mb-4">Wellness Index Progress</h3>
      <div className="w-full h-52">
        <ResponsiveContainer width="100%" height="100%">
          <AreaChart data={chartData} margin={{ top: 5, right: 10, left: -20, bottom: 5 }} style={{ outline: 'none' }}>
            <defs>
              <linearGradient id="colorScore" x1="0" y1="0" x2="0" y2="1">
                <stop offset="5%" stopColor="#0d9488" stopOpacity={0.2}/>
                <stop offset="95%" stopColor="#0d9488" stopOpacity={0.0}/>
              </linearGradient>
            </defs>
            <CartesianGrid strokeDasharray="3 3" vertical={false} stroke="#f1f5f9" className="dark:stroke-slate-800" />
            <XAxis dataKey="date" stroke="#94a3b8" fontSize={10} tickLine={false} axisLine={false} />
            <YAxis stroke="#94a3b8" fontSize={10} tickLine={false} axisLine={false} />
            <Tooltip content={<CustomTooltip />} />
            <Area
              type="monotone"
              dataKey="score"
              name="Wellness Index"
              unit="%"
              stroke="#0d9488"
              strokeWidth={2}
              fillOpacity={1}
              fill="url(#colorScore)"
            />
          </AreaChart>
        </ResponsiveContainer>
      </div>
    </div>
  );
}
