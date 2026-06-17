import React from 'react';
import { BarChart, Bar, XAxis, YAxis, CartesianGrid, Tooltip, ResponsiveContainer } from 'recharts';

const CustomTooltip = ({ active, payload, label }) => {
  if (active && payload && payload.length) {
    return (
      <div className="bg-popover/95 border border-border text-popover-foreground shadow-xl backdrop-blur-md px-3 py-2 rounded-lg text-xs font-sans select-none">
        {label && <p className="font-semibold text-foreground mb-1">{label}</p>}
        {payload.map((item, index) => (
          <div key={index} className="flex items-center gap-2 mt-0.5">
            <span 
              className="w-2.5 h-2.5 rounded-sm shrink-0" 
              style={{ backgroundColor: item.color || item.fill || '#4f46e5' }}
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

export default function SymptomFrequencyChart({ data = [] }) {
  const chartData = data.length > 0 ? data : [
    { name: 'Headache', count: 5 },
    { name: 'Cough', count: 4 },
    { name: 'Fatigue', count: 3 },
    { name: 'Nausea', count: 2 },
    { name: 'Fever', count: 1 },
  ];

  return (
    <div className="w-full h-64 bg-popover text-popover-foreground border border-border/80 p-4 rounded-2xl shadow-sm">
      <h3 className="text-xs font-extrabold text-slate-800 dark:text-slate-200 uppercase tracking-wider mb-4">Symptom Log Frequency</h3>
      <div className="w-full h-52">
        <ResponsiveContainer width="100%" height="100%">
          <BarChart data={chartData} margin={{ top: 5, right: 10, left: -20, bottom: 5 }} style={{ outline: 'none' }}>
            <CartesianGrid strokeDasharray="3 3" vertical={false} stroke="#f1f5f9" className="dark:stroke-slate-800" />
            <XAxis dataKey="name" stroke="#94a3b8" fontSize={10} tickLine={false} axisLine={false} />
            <YAxis stroke="#94a3b8" fontSize={10} tickLine={false} axisLine={false} />
            <Tooltip content={<CustomTooltip />} />
            <Bar dataKey="count" name="Logs Count" fill="#4f46e5" radius={[4, 4, 0, 0]} barSize={24} />
          </BarChart>
        </ResponsiveContainer>
      </div>
    </div>
  );
}
