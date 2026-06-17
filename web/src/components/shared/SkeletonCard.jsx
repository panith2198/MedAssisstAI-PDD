import React from 'react';
import { Skeleton } from '../ui/skeleton';

export default function SkeletonCard() {
  return (
    <div className="border border-border p-5 rounded-2xl bg-card/40 text-card-foreground w-full animate-pulse">
      <div className="flex items-center space-x-4 mb-4">
        <Skeleton className="h-10 w-10 rounded-lg bg-slate-200 dark:bg-slate-800" />
        <div className="space-y-2 flex-1">
          <Skeleton className="h-4 w-1/3 bg-slate-200 dark:bg-slate-800" />
          <Skeleton className="h-3 w-1/4 bg-slate-200 dark:bg-slate-800" />
        </div>
      </div>
      <div className="space-y-2">
        <Skeleton className="h-3.5 w-full bg-slate-200 dark:bg-slate-800" />
        <Skeleton className="h-3.5 w-5/6 bg-slate-200 dark:bg-slate-800" />
        <Skeleton className="h-3.5 w-4/6 bg-slate-200 dark:bg-slate-800" />
      </div>
    </div>
  );
}
