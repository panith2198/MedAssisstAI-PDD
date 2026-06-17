import React from 'react';
import {
  AlertDialog,
  AlertDialogContent,
  AlertDialogHeader,
  AlertDialogTitle,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogCancel,
  AlertDialogAction,
} from '../ui/alert-dialog';

export default function ConfirmDialog({
  open,
  onOpenChange,
  title = 'Are you sure?',
  description = 'This action cannot be undone.',
  onConfirm,
  confirmText = 'Confirm',
  variant = 'destructive',
  isPending = false
}) {
  return (
    <AlertDialog open={open} onOpenChange={onOpenChange}>
      <AlertDialogContent className="max-w-sm p-6 bg-popover text-popover-foreground border border-border">
        <AlertDialogHeader>
          <AlertDialogTitle className="text-base font-bold text-slate-850 dark:text-white">{title}</AlertDialogTitle>
          <AlertDialogDescription className="text-xs text-slate-500 dark:text-slate-400 mt-2 leading-relaxed">
            {description}
          </AlertDialogDescription>
        </AlertDialogHeader>
        <AlertDialogFooter className="mt-6 flex gap-2 justify-end">
          <AlertDialogCancel
            onClick={() => onOpenChange(false)}
            disabled={isPending}
            variant="outline"
            size="sm"
            className="text-xs border-input cursor-pointer"
          >
            Cancel
          </AlertDialogCancel>
          <AlertDialogAction
            onClick={onConfirm}
            disabled={isPending}
            variant={variant}
            size="sm"
            className="text-xs cursor-pointer"
          >
            {isPending ? 'Processing...' : confirmText}
          </AlertDialogAction>
        </AlertDialogFooter>
      </AlertDialogContent>
    </AlertDialog>
  );
}

