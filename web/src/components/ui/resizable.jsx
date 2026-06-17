"use client"

import { Group, Panel, Separator } from "react-resizable-panels"

import { cn } from "@/lib/utils"

function ResizablePanelGroup({
  className,
  direction,
  orientation,
  ...props
}) {
  return (
    <Group
      data-slot="resizable-panel-group"
      orientation={orientation || direction || "horizontal"}
      className={className}
      {...props} />
  );
}

function ResizablePanel({
  ...props
}) {
  return <Panel data-slot="resizable-panel" {...props} />;
}

function ResizableHandle({
  withHandle,
  className,
  ...props
}) {
  return (
    <Separator
      data-slot="resizable-handle"
      className={cn(
        "relative flex items-center justify-center transition-colors",
        "data-[separator=hover]:bg-teal-500/40",
        "data-[separator=active]:bg-teal-500/60",
        "data-[panel-group-direction=vertical]:h-1 data-[panel-group-direction=vertical]:w-full",
        "data-[panel-group-direction=horizontal]:w-1 data-[panel-group-direction=horizontal]:h-full",
        "[&[data-panel-group-direction=vertical]>div]:rotate-90",
        className
      )}
      style={{
        flexBasis: 4,
      }}
      {...props}>
      {withHandle && (
        <div className="z-10 flex h-8 w-1.5 shrink-0 rounded-full bg-slate-300 dark:bg-slate-600 border border-border shadow-sm" />
      )}
    </Separator>
  );
}

export { ResizableHandle, ResizablePanel, ResizablePanelGroup }
