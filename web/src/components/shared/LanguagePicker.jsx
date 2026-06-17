import React from 'react';
import { LANGUAGES } from '../../config/constants';
import { Globe, ChevronDown } from 'lucide-react';
import { DropdownMenu, DropdownMenuTrigger, DropdownMenuContent, DropdownMenuItem } from '../ui/dropdown-menu';
import { Button } from '../ui/button';

export default function LanguagePicker({ value, onChange }) {
  const currentLanguage = LANGUAGES.find((lang) => lang.code === value) || LANGUAGES[0];

  return (
    <DropdownMenu>
      <DropdownMenuTrigger asChild>
        <Button variant="outline" size="sm" className="h-9 px-3 gap-1.5 border-border rounded-lg text-foreground hover:bg-teal-50/50 dark:hover:bg-teal-950/30 hover:text-teal-600 dark:hover:text-teal-400 hover:border-teal-500/20 transition-all cursor-pointer font-semibold">
          <Globe className="w-4 h-4 text-muted-foreground" />
          <span>{currentLanguage.name}</span>
          <ChevronDown className="w-3.5 h-3.5 opacity-55" />
        </Button>
      </DropdownMenuTrigger>
      <DropdownMenuContent align="end" className="w-36 bg-popover text-popover-foreground border border-border rounded-lg shadow-md">
        {LANGUAGES.map((lang) => (
          <DropdownMenuItem
            key={lang.code}
            onClick={() => onChange(lang.code)}
            className="text-xs font-semibold py-2 cursor-pointer text-foreground focus:bg-teal-500/10 focus:text-teal-600 dark:focus:bg-teal-500/20 dark:focus:text-teal-400"
          >
            {lang.name}
          </DropdownMenuItem>
        ))}
      </DropdownMenuContent>
    </DropdownMenu>
  );
}
