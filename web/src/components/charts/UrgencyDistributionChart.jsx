import React from 'react';
import { PieChart, Pie, Cell, Tooltip, ResponsiveContainer, Legend } from 'recharts';

const CustomTooltip = ({ active, payload }) => {
  if (active && payload && payload.length) {
    return (
      <div className="bg-popover/95 border border-border text-popover-foreground shadow-xl backdrop-blur-md px-3 py-2 rounded-lg text-xs font-sans select-none">
        {payload.map((item, index) => (
          <div key={index} className="flex items-center gap-2">
            <span 
              className="w-2.5 h-2.5 rounded-sm shrink-0" 
              style={{ backgroundColor: item.payload.color || item.color || item.fill }}
            />
            <span className="text-muted-foreground font-medium">{item.name}:</span>
            <span className="font-mono font-bold text-foreground tabular-nums">
              {item.value} {item.value === 1 ? 'case' : 'cases'}
            </span>
          </div>
        ))}
      </div>
    );
  }
  return null;
};

export default function UrgencyDistributionChart({ data = [] }) {
  const hasData = data.length > 0;

  return (
    <div className="w-full min-w-0 overflow-hidden h-64 bg-popover text-popover-foreground border border-border/80 p-4 rounded-2xl shadow-sm flex flex-col justify-between">
      <h3 className="text-xs font-extrabold text-slate-800 dark:text-slate-200 uppercase tracking-wider mb-2">Urgency Cases Distribution</h3>
      {hasData ? (
        <div className="w-full h-48 min-w-0 overflow-hidden">
          <ResponsiveContainer width="100%" height="100%">
            <PieChart style={{ outline: 'none' }}>
              <Pie
                data={data}
                cx="50%"
                cy="45%"
                innerRadius={45}
                outerRadius={65}
                paddingAngle={4}
                dataKey="value"
              >
                {data.map((entry, index) => (
                  <Cell key={`cell-${index}`} fill={entry.color} />
                ))}
              </Pie>
              <Tooltip content={<CustomTooltip />} />
              <Legend
                verticalAlign="bottom"
                height={36}
                iconType="circle"
                iconSize={8}
                wrapperStyle={{ fontSize: '10px', fontWeight: 'bold' }}
              />
            </PieChart>
          </ResponsiveContainer>
        </div>
      ) : (
        <div className="flex-1 flex flex-col items-center justify-center text-center p-6">
          <p className="text-xs text-slate-400 font-medium">No symptom cases analyzed yet.</p>
          <p className="text-[10px] text-slate-450 mt-1 leading-normal">Use the symptom scanner to log symptom checks and view urgency breakdown.</p>
        </div>
      )}
    </div>
  );
}
