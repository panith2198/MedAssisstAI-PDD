import React from 'react';
import { NavLink } from 'react-router-dom';
import { cn } from '../../lib/utils';
import { ROUTES } from '../../config/routes';
import { LayoutDashboard, Stethoscope, FileSpreadsheet, MessageSquare, History, User } from 'lucide-react';

export default function MobileBottomNav() {
  const items = [
    { to: ROUTES.DASHBOARD, label: 'Home', icon: LayoutDashboard },
    { to: ROUTES.SYMPTOMS_INPUT, label: 'Check', icon: Stethoscope },
    { to: ROUTES.LAB_UPLOAD, label: 'Labs', icon: FileSpreadsheet },
    { to: ROUTES.CHAT, label: 'Chat', icon: MessageSquare },
    { to: ROUTES.HISTORY, label: 'Logs', icon: History },
    { to: ROUTES.PROFILE, label: 'Profile', icon: User },
  ];

  return (
    <nav className="flex justify-around items-center h-16 w-full px-2 max-w-lg mx-auto select-none">
      {items.map((item) => {
        const Icon = item.icon;
        return (
          <NavLink
            key={item.to}
            to={item.to}
            className={({ isActive }) =>
              cn(
                'flex flex-col items-center justify-center flex-1 h-full text-slate-400 dark:text-slate-500 gap-1 transition-all duration-200',
                isActive ? 'text-teal-600 dark:text-teal-400 scale-105 font-bold' : 'hover:text-slate-650'
              )
            }
          >
            <Icon className="w-5 h-5 shrink-0" />
            <span className="text-[10px] uppercase tracking-wider font-semibold">{item.label}</span>
          </NavLink>
        );
      })}
    </nav>
  );
}
