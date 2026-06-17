import React from 'react';
import { LineChart, Line, XAxis, YAxis, CartesianGrid, Tooltip, ResponsiveContainer } from 'recharts';

const CustomTooltip = ({ active, payload, label }) => {
  if (active && payload && payload.length) {
    return (
      <div className="bg-popover/95 border border-border text-popover-foreground shadow-xl backdrop-blur-md px-3 py-2 rounded-lg text-xs font-sans select-none">
        {label && <p className="font-semibold text-foreground mb-1">{label}</p>}
        {payload.map((item, index) => (
          <div key={index} className="flex items-center gap-2 mt-0.5">
            <span 
              className="w-2.5 h-2.5 rounded-sm shrink-0" 
              style={{ backgroundColor: item.color || item.fill }}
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

export default function BpTrendChart({ data = [] }) {
  const hasData = data.length > 0;

  return (
    <div className="w-full min-w-0 overflow-hidden h-64 bg-popover text-popover-foreground border border-border/80 p-4 rounded-2xl shadow-sm flex flex-col justify-between">
      <h3 className="text-xs font-extrabold text-slate-800 dark:text-slate-200 uppercase tracking-wider mb-2">Blood Pressure Trends</h3>
      {hasData ? (
        <div className="w-full h-48 min-w-0 overflow-hidden">
          <ResponsiveContainer width="100%" height="100%">
            <LineChart data={data} margin={{ top: 5, right: 10, left: -20, bottom: 5 }} style={{ outline: 'none' }}>
              <CartesianGrid strokeDasharray="3 3" vertical={false} stroke="#f1f5f9" className="dark:stroke-slate-800" />
              <XAxis dataKey="date" stroke="#94a3b8" fontSize={10} tickLine={false} axisLine={false} />
              <YAxis stroke="#94a3b8" fontSize={10} tickLine={false} axisLine={false} />
              <Tooltip content={<CustomTooltip />} />
              <Line
                type="monotone"
                dataKey="systolic"
                name="Systolic"
                unit=" mmHg"
                stroke="#f43f5e"
                strokeWidth={3}
                dot={{ r: 4, stroke: '#f43f5e', strokeWidth: 2, fill: '#fff' }}
                activeDot={{ r: 6 }}
              />
              <Line
                type="monotone"
                dataKey="diastolic"
                name="Diastolic"
                unit=" mmHg"
                stroke="#10b981"
                strokeWidth={3}
                dot={{ r: 4, stroke: '#10b981', strokeWidth: 2, fill: '#fff' }}
                activeDot={{ r: 6 }}
              />
            </LineChart>
          </ResponsiveContainer>
        </div>
      ) : (
        <div className="flex-1 flex flex-col items-center justify-center text-center p-6">
          <p className="text-xs text-slate-400 font-medium">No blood pressure metrics logged yet.</p>
          <p className="text-[10px] text-slate-450 mt-1 leading-normal">Log your blood pressure on the dashboard to view trends.</p>
        </div>
      )}
    </div>
  );
}
