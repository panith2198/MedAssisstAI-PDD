import { useEffect, useState } from "react";
import { Toaster as Sonner } from "sonner";
import { HugeiconsIcon } from "@hugeicons/react"
import { CheckmarkCircle02Icon, InformationCircleIcon, Alert02Icon, MultiplicationSignCircleIcon, Loading03Icon } from "@hugeicons/core-free-icons"

const Toaster = ({
  ...props
}) => {
  const [theme, setTheme] = useState(() => 
    document.documentElement.classList.contains("dark") ? "dark" : "light"
  );

  useEffect(() => {
    // Sync initial state
    const isDark = document.documentElement.classList.contains("dark");
    setTheme(isDark ? "dark" : "light");

    const observer = new MutationObserver(() => {
      const isDark = document.documentElement.classList.contains("dark");
      setTheme(isDark ? "dark" : "light");
    });

    observer.observe(document.documentElement, {
      attributes: true,
      attributeFilter: ["class"],
    });

    return () => observer.disconnect();
  }, []);

  return (
    <Sonner
      theme={theme}
      className="toaster group"
      icons={{
        success: (
          <HugeiconsIcon icon={CheckmarkCircle02Icon} strokeWidth={2} className="size-4.5 text-emerald-600 dark:text-emerald-450" />
        ),
        info: (
          <HugeiconsIcon icon={InformationCircleIcon} strokeWidth={2} className="size-4.5 text-sky-600 dark:text-sky-400" />
        ),
        warning: (
          <HugeiconsIcon icon={Alert02Icon} strokeWidth={2} className="size-4.5 text-amber-600 dark:text-amber-400" />
        ),
        error: (
          <HugeiconsIcon icon={MultiplicationSignCircleIcon} strokeWidth={2} className="size-4.5 text-rose-600 dark:text-rose-400" />
        ),
        loading: (
          <HugeiconsIcon icon={Loading03Icon} strokeWidth={2} className="size-4.5 animate-spin text-teal-600 dark:text-teal-400" />
        ),
      }}
      toastOptions={{
        classNames: {
          toast: "group toast rounded-lg border flex gap-3 p-4 font-sans select-none items-center shadow-lg backdrop-blur-md transition-all duration-300 w-full md:max-w-md",
          default: "bg-white/95 border-slate-200 text-slate-800 dark:bg-slate-950/90 dark:border-slate-800/80 dark:text-slate-100",
          success: "bg-emerald-50/95 border-emerald-200/80 text-emerald-900 dark:bg-emerald-950/80 dark:border-emerald-900/40 dark:text-emerald-250",
          error: "bg-rose-50/95 border-rose-200/80 text-rose-900 dark:bg-rose-950/80 dark:border-rose-900/40 dark:text-rose-250",
          warning: "bg-amber-50/95 border-amber-200/80 text-amber-900 dark:bg-amber-950/80 dark:border-amber-900/40 dark:text-amber-250",
          info: "bg-sky-50/95 border-sky-200/80 text-sky-900 dark:bg-sky-950/80 dark:border-sky-900/40 dark:text-sky-250",
          title: "font-semibold text-sm",
          description: "text-xs opacity-90",
          actionButton: "rounded-md text-xs font-semibold px-2.5 py-1.5 bg-teal-600 text-white hover:bg-teal-500 transition-colors",
          cancelButton: "rounded-md text-xs font-semibold px-2.5 py-1.5 bg-slate-100 text-slate-700 dark:bg-slate-800 dark:text-slate-300 hover:bg-slate-200 dark:hover:bg-slate-700 transition-colors",
        },
      }}
      {...props} />
  );
}

export { Toaster }
