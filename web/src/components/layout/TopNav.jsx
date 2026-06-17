import React, { useState } from 'react';
import { Bell, User, Menu, Sun, Moon, LogOut, Check } from 'lucide-react';
import { useUiStore } from '../../store/uiStore';
import { useAuthStore } from '../../store/authStore';
import { useHistory } from '../../hooks/useHistory';
import { DropdownMenu, DropdownMenuTrigger, DropdownMenuContent, DropdownMenuItem, DropdownMenuSeparator } from '../ui/dropdown-menu';
import { Button } from '../ui/button';
import { Avatar, AvatarImage, AvatarFallback } from '../ui/avatar';
import { Badge } from '../ui/badge';

export default function TopNav() {
  const toggleSidebar = useUiStore((state) => state.toggleSidebar);
  const setMobileSidebarOpen = useUiStore((state) => state.setMobileSidebarOpen);
  const { notifications, unreadCount, markAllAsRead } = useUiStore();
  const { markNotificationsRead } = useHistory();
  const user = useAuthStore((state) => state.user);
  const logout = useAuthStore((state) => state.logout);
  const [theme, setTheme] = useState(() => localStorage.getItem('theme') || 'light');

  const toggleTheme = () => {
    const nextTheme = theme === 'light' ? 'dark' : 'light';
    setTheme(nextTheme);
    localStorage.setItem('theme', nextTheme);
    if (nextTheme === 'dark') {
      document.documentElement.classList.add('dark');
    } else {
      document.documentElement.classList.remove('dark');
    }
  };

  const handleMarkRead = async () => {
    try {
      await markNotificationsRead();
      markAllAsRead();
    } catch (e) {}
  };

  return (
    <header className="h-14 shrink-0 border-b border-border bg-background/80 text-foreground backdrop-blur-md px-4 flex items-center justify-between z-30 select-none">
      {/* Left section: sidebar trigger for mobile */}
      <div className="flex items-center gap-4">
        <Button variant="ghost" size="icon" onClick={() => setMobileSidebarOpen(true)} className="md:hidden">
          <Menu className="w-5 h-5" />
        </Button>
        <span className="text-xs font-bold text-slate-400 dark:text-slate-500 hidden sm:inline-block">Clinical Analytics Panel</span>
      </div>

      {/* Right section: utility options */}
      <div className="flex items-center gap-3">
        {/* Dark Mode toggle */}
        <Button variant="ghost" size="icon" onClick={toggleTheme} className="text-slate-500 dark:text-slate-400">
          {theme === 'light' ? <Moon className="w-4.5 h-4.5" /> : <Sun className="w-4.5 h-4.5 text-amber-400" />}
        </Button>

        {/* Notifications center dropdown */}
        <DropdownMenu>
          <DropdownMenuTrigger asChild>
            <Button variant="ghost" size="icon" className="relative text-slate-500 dark:text-slate-400">
              <Bell className="w-4.5 h-4.5" />
              {unreadCount > 0 && (
                <Badge className="absolute -top-1 -right-1 flex h-4.5 w-4.5 items-center justify-center rounded-full bg-teal-500 p-0 text-[10px] font-bold text-white border-2 border-background">
                  {unreadCount}
                </Badge>
              )}
            </Button>
          </DropdownMenuTrigger>
          <DropdownMenuContent align="end" className="w-80 p-2 bg-popover text-popover-foreground border border-border shadow-lg">
            <div className="flex items-center justify-between px-3 py-2 border-b border-border">
              <span className="text-xs font-bold text-foreground">Alert Notifications</span>
              {unreadCount > 0 && (
                <button onClick={handleMarkRead} className="text-[10px] font-bold text-teal-600 hover:text-teal-500 flex items-center gap-0.5">
                  <Check className="w-3 h-3" /> Mark all read
                </button>
              )}
            </div>
            
            <div className="max-h-60 overflow-y-auto py-1">
              {notifications.length === 0 ? (
                <div className="text-center py-6 text-slate-400 text-xs font-medium">No alerts logged yet.</div>
              ) : (
                notifications.map((notif) => (
                  <div
                    key={notif.uuid}
                    className={`p-2.5 rounded-lg text-xs transition-colors mb-1 last:mb-0 ${
                      !notif.is_read ? 'bg-muted/50' : 'opacity-70'
                    }`}
                  >
                    <div className="flex items-center justify-between">
                      <span className="font-bold text-foreground">{notif.title}</span>
                      {!notif.is_read && <span className="h-1.5 w-1.5 rounded-full bg-teal-500" />}
                    </div>
                    <p className="text-slate-500 dark:text-slate-400 mt-1 leading-normal text-[11px]">{notif.message}</p>
                  </div>
                ))
              )}
            </div>
          </DropdownMenuContent>
        </DropdownMenu>

        {/* User profile actions */}
        <DropdownMenu>
          <DropdownMenuTrigger asChild>
            <button className="flex items-center gap-2 outline-none cursor-pointer">
              <Avatar className="h-8 w-8 border border-border">
                <AvatarFallback className="bg-muted text-muted-foreground text-xs font-bold">
                  {user?.email ? user.email.slice(0, 2).toUpperCase() : 'ME'}
                </AvatarFallback>
              </Avatar>
            </button>
          </DropdownMenuTrigger>
          <DropdownMenuContent align="end" className="w-48 bg-popover text-popover-foreground border border-border shadow-md">
            <div className="px-3 py-2">
              <p className="text-xs font-bold text-foreground truncate">{user?.full_name || 'Clinical Patient'}</p>
              <p className="text-[10px] text-slate-400 truncate mt-0.5">{user?.email}</p>
            </div>
            <DropdownMenuSeparator className="bg-border" />
            <DropdownMenuItem onClick={logout} className="text-xs font-semibold text-red-500 cursor-pointer focus:bg-destructive/10 py-2">
              <LogOut className="w-3.5 h-3.5 mr-2" /> Log out
            </DropdownMenuItem>
          </DropdownMenuContent>
        </DropdownMenu>
      </div>
    </header>
  );
}
