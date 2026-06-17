import React, { useEffect } from 'react';
import { Outlet } from 'react-router-dom';
import Sidebar from './Sidebar';
import TopNav from './TopNav';
import MobileBottomNav from './MobileBottomNav';
import { useUiStore } from '../../store/uiStore';
import { useHistory } from '../../hooks/useHistory';
import { useProfile } from '../../hooks/useProfile';

export default function AppLayout() {
  const sidebarOpen = useUiStore((state) => state.sidebarOpen);
  
  // Pre-fetch/synchronize profile details at layout level
  const { profile } = useProfile();
  
  // Activate notifications query polling at layout level
  const { notifications } = useHistory();

  useEffect(() => {
    // Lock window-level scrolling while dashboard layout is active
    const originalBodyOverflow = document.body.style.overflow;
    const originalHtmlOverflow = document.documentElement.style.overflow;
    const originalBodyHeight = document.body.style.height;
    const originalHtmlHeight = document.documentElement.style.height;

    document.body.style.overflow = 'hidden';
    document.documentElement.style.overflow = 'hidden';
    document.body.style.height = '100%';
    document.documentElement.style.height = '100%';

    return () => {
      // Restore original scrolling styles on unmount
      document.body.style.overflow = originalBodyOverflow;
      document.documentElement.style.overflow = originalHtmlOverflow;
      document.body.style.height = originalBodyHeight;
      document.documentElement.style.height = originalHtmlHeight;
    };
  }, []);

  return (
    <div className="h-screen bg-background text-foreground transition-colors duration-300 flex overflow-hidden">
      {/* Sidebar - Desktop */}
      <div className="hidden md:block shrink-0">
        <Sidebar />
      </div>

      {/* Main Container */}
      <div className="flex-1 flex flex-col min-w-0 overflow-hidden">
        <TopNav />
        
        {/* Main Content Area — only this region scrolls */}
        <main className="flex-1 overflow-y-auto px-4 py-6 md:p-8 pb-24 md:pb-8">
          <div className="max-w-6xl mx-auto w-full">
            <Outlet />
          </div>
        </main>

        {/* Bottom Nav - Mobile */}
        <div className="md:hidden fixed bottom-0 left-0 right-0 z-40 bg-background/95 border-t border-border backdrop-blur-md">
          <MobileBottomNav />
        </div>
      </div>
    </div>
  );
}
