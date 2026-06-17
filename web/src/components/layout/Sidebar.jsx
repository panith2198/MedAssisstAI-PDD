import React, { useState } from 'react';
import { NavLink, useLocation } from 'react-router-dom';
import { cn } from '../../lib/utils';
import { ROUTES } from '../../config/routes';
import { useUiStore } from '../../store/uiStore';
import { useAuth } from '../../hooks/useAuth';
import { 
  LayoutDashboard, Stethoscope, FileSpreadsheet, 
  MessageSquare, History, User, Settings, LogOut, 
  PanelLeftClose, PanelLeftOpen, ChevronDown, ChevronUp,
  Apple, Activity, Calendar
} from 'lucide-react';

import { 
  Tooltip, 
  TooltipContent, 
  TooltipProvider, 
  TooltipTrigger 
} from '../ui/tooltip';

/* ──────────────────────────────────────────────────────────
   Tooltip wrapper – shows a label on the right side when
   the sidebar is collapsed using shadcn/ui Tooltip.
   ────────────────────────────────────────────────────────── */
function SidebarTooltip({ label, children, show, variant = 'default' }) {
  if (!show) return children;

  return (
    <TooltipProvider>
      <Tooltip>
        <TooltipTrigger asChild>
          <div>
            {children}
          </div>
        </TooltipTrigger>
        <TooltipContent
          side="right"
          sideOffset={8}
          className={cn(
            "text-[11.5px] font-bold px-3 py-1.5 shadow-md border rounded-md select-none",
            variant === 'danger' 
              ? "bg-red-50 dark:bg-red-950 text-red-700 dark:text-red-300 border-red-200 dark:border-red-900/40" 
              : "bg-teal-50 dark:bg-teal-950 text-teal-800 dark:text-teal-300 border-teal-200/50 dark:border-teal-900/30"
          )}
        >
          {label}
        </TooltipContent>
      </Tooltip>
    </TooltipProvider>
  );
}

export default function Sidebar({ forceOpen = false, onItemClick }) {
  const isSidebarOpenStore = useUiStore((state) => state.sidebarOpen);
  const sidebarOpen = forceOpen || isSidebarOpenStore;
  const toggleSidebar = useUiStore((state) => state.toggleSidebar);
  const setSidebarOpen = useUiStore((state) => state.setSidebarOpen);
  const { logout } = useAuth();
  const location = useLocation();

  const [expandedItems, setExpandedItems] = useState({});

  const toggleExpand = (label) => {
    if (!sidebarOpen) {
      setSidebarOpen(true);
      setExpandedItems(prev => ({ ...prev, [label]: true }));
    } else {
      setExpandedItems(prev => ({ ...prev, [label]: !prev[label] }));
    }
  };


  const mainLinks = [
    { to: ROUTES.DASHBOARD, label: 'Dashboard', icon: LayoutDashboard },
    { to: ROUTES.SYMPTOMS_INPUT, label: 'Symptom Checker', icon: Stethoscope },
    { to: ROUTES.LAB_UPLOAD, label: 'Lab Reports', icon: FileSpreadsheet },
    { to: ROUTES.CHAT, label: 'Clinical Chat', icon: MessageSquare },
    { to: ROUTES.DIET_LOGS, label: 'Diet Logs', icon: Apple },
    { to: ROUTES.METRIC_LOGS, label: 'Health Metrics', icon: Activity },
    { to: ROUTES.MEDICATIONS, label: 'Medications', icon: Calendar },
    { to: ROUTES.HISTORY, label: 'History', icon: History },
  ];

  const settingsLinks = [
    { to: ROUTES.PROFILE, label: 'Health Profile', icon: User },
    {
      label: 'Settings',
      icon: Settings,
      children: [
        { to: ROUTES.SETTINGS, label: 'General' },
        { to: ROUTES.PROFILE, label: 'Account' }
      ]
    }
  ];

  /* ── Shared styles ────────────────────────────── */
  const iconSize = 'w-[18px] h-[18px]';

  const itemBase = cn(
    'flex items-center rounded-lg transition-all duration-150 text-[13px] font-medium',
    'focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-teal-500/40'
  );

  const activeStyle = 'bg-teal-600/10 dark:bg-teal-500/10 text-teal-700 dark:text-teal-400 font-semibold';
  const hoverStyle  = 'text-sidebar-foreground/70 hover:bg-sidebar-accent hover:text-sidebar-foreground';

  /* ── Render a single nav item ─────────────────── */
  const renderItem = (item) => {
    const Icon = item.icon;
    const hasChildren = !!item.children;
    const isChildActive = hasChildren && item.children.some(c => location.pathname === c.to);
    const isExpanded = expandedItems[item.label];

    if (hasChildren) {
      return (
        <div key={item.label}>
          <SidebarTooltip label={item.label} show={!sidebarOpen}>
            <button
              onClick={() => toggleExpand(item.label)}
              className={cn(
                itemBase,
                sidebarOpen ? 'w-full px-3 py-2.5 gap-3 justify-between' : 'w-10 h-10 justify-center mx-auto',
                isChildActive ? activeStyle : hoverStyle
              )}
            >
              <span className="flex items-center gap-3">
                <Icon className={cn(iconSize, 'shrink-0', isChildActive && 'text-teal-600 dark:text-teal-400')} />
                {sidebarOpen && <span>{item.label}</span>}
              </span>
              {sidebarOpen && (
                isExpanded
                  ? <ChevronUp className="w-3.5 h-3.5 opacity-40" />
                  : <ChevronDown className="w-3.5 h-3.5 opacity-40" />
              )}
            </button>
          </SidebarTooltip>

          {/* Expanded sub-items */}
          {sidebarOpen && isExpanded && (
            <div className="ml-[21px] mt-0.5 pl-3 border-l-2 border-sidebar-border/60 space-y-0.5">
              {item.children.map((child) => (
                <NavLink
                  key={child.label}
                  to={child.to}
                  end
                  onClick={() => onItemClick?.()}
                  className={({ isActive }) =>
                    cn(
                       'block py-2 px-2.5 text-[12px] font-medium rounded-md transition-all duration-150',
                       isActive
                         ? 'bg-teal-600 text-white shadow-sm'
                         : 'text-sidebar-foreground/55 hover:text-sidebar-foreground hover:bg-sidebar-accent'
                    )
                  }
                >
                  {child.label}
                </NavLink>
              ))}
            </div>
          )}
        </div>
      );
    }

    return (
      <SidebarTooltip key={item.label} label={item.label} show={!sidebarOpen}>
        <NavLink
          to={item.to}
          end
          onClick={() => onItemClick?.()}
          className={({ isActive }) =>
            cn(
              itemBase,
              sidebarOpen ? 'w-full px-3 py-2.5 gap-3' : 'w-10 h-10 justify-center mx-auto',
              isActive ? activeStyle : hoverStyle
            )
          }
        >
          <Icon className={cn(iconSize, 'shrink-0')} />
          {sidebarOpen && <span>{item.label}</span>}
        </NavLink>
      </SidebarTooltip>
    );
  };

  /* ── Section header ───────────────────────────── */
  const renderSectionLabel = (title) => {
    if (sidebarOpen) {
      return (
        <p className="px-3 pt-5 pb-1.5 text-[10px] font-extrabold uppercase tracking-[0.15em] text-sidebar-foreground/30 select-none">
          {title}
        </p>
      );
    }
    return <hr className="my-3 border-sidebar-border/50 mx-3" />;
  };

  return (
    <aside
      className={cn(
        'h-screen flex flex-col bg-sidebar text-sidebar-foreground border-r border-sidebar-border',
        'transition-[width] duration-300 ease-in-out select-none overflow-hidden',
        sidebarOpen ? 'w-60' : 'w-[60px]'
      )}
    >
      {/* ─── Header ─── */}
      <div className={cn(
        'h-14 flex items-center shrink-0 border-b border-sidebar-border',
        sidebarOpen ? 'px-4 justify-between' : 'justify-center'
      )}>
        <div className="flex items-center gap-2.5 min-w-0">
          <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 72 72" fill="none" className="w-7 h-7 shrink-0">
            <path fill="#0d9488" fillRule="evenodd" d="M24,16 H48 A8,8 0 0 1 56,24 V48 A8,8 0 0 1 48,56 H24 A8,8 0 0 1 16,48 V24 A8,8 0 0 1 24,16 Z M32,26 H40 V32 H46 V40 H40 V46 H32 V40 H26 V32 H32 Z" />
          </svg>
          {sidebarOpen && (
            <span className="font-bold text-[13px] tracking-tight text-sidebar-foreground truncate">
              MedAssist <span className="text-teal-600 dark:text-teal-400">AI</span>
            </span>
          )}
        </div>

        {sidebarOpen && (
          <button
            onClick={toggleSidebar}
            className="p-1.5 rounded-md text-sidebar-foreground/40 hover:text-sidebar-foreground hover:bg-sidebar-accent transition-colors cursor-pointer"
            title="Collapse"
          >
            <PanelLeftClose className="w-4 h-4" />
          </button>
        )}
      </div>

      {/* ─── Collapsed Toggle (only in collapsed mode) ─── */}
      {!sidebarOpen && (
        <div className="flex justify-center pt-3 pb-1 shrink-0">
          <button
            onClick={toggleSidebar}
            className="w-10 h-10 rounded-lg flex items-center justify-center text-sidebar-foreground/40 hover:text-teal-600 dark:hover:text-teal-400 hover:bg-sidebar-accent transition-colors cursor-pointer"
            title="Expand Sidebar"
          >
            <PanelLeftOpen className="w-[18px] h-[18px]" />
          </button>
        </div>
      )}

      {/* ─── Navigation ─── */}
      <nav className={cn('flex-1 overflow-y-auto overflow-x-hidden', sidebarOpen ? 'px-2.5' : 'px-[10px]')}>
        {/* Main Section */}
        {renderSectionLabel('Main')}
        <div className="space-y-0.5">
          {mainLinks.map(renderItem)}
        </div>

        {/* Settings Section */}
        {renderSectionLabel('Settings')}
        <div className="space-y-0.5">
          {settingsLinks.map(renderItem)}
        </div>
      </nav>

      {/* ─── Footer ─── */}
      <div className={cn('shrink-0 border-t border-sidebar-border', sidebarOpen ? 'p-2.5' : 'py-3 px-[10px]')}>
        <SidebarTooltip label="Logout" show={!sidebarOpen} variant="danger">
          <button
            onClick={() => {
              logout();
              onItemClick?.();
            }}
            className={cn(
              itemBase,
              'text-red-500 hover:bg-red-500/10 hover:text-red-400 cursor-pointer',
              sidebarOpen ? 'w-full px-3 py-2.5 gap-3' : 'w-10 h-10 justify-center mx-auto'
            )}
          >
            <LogOut className={cn(iconSize, 'shrink-0')} />
            {sidebarOpen && <span>Logout</span>}
          </button>
        </SidebarTooltip>
      </div>
    </aside>
  );
}
