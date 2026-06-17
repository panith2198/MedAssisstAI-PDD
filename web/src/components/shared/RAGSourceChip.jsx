import React from 'react';
import { BookOpen } from 'lucide-react';
import { Tooltip, TooltipTrigger, TooltipContent, TooltipProvider } from '../ui/tooltip';

export default function RAGSourceChip({ source, label }) {
  // Sources look like { title: "DASH Diet Manual", chunk_id: "..." } or simple string
  const isObject = typeof source === 'object' && source !== null;
  const rawTitle = isObject ? source.title : String(source);
  const chunkId = isObject ? source.chunk_id || '' : '';

  // Clean raw file paths from title display
  const cleanTitle = (text) => {
    if (!text) return '';
    let name = text;

    // Truncate any 64-character hex hash (like SHA-256 checksums)
    const hexPattern = /(?<![a-fA-F0-9])([a-fA-F0-9]{64})(?![a-fA-F0-9])/i;
    const match = name.match(hexPattern);
    if (match) {
      const fullHash = match[1];
      const truncated = `${fullHash.slice(0, 8)}...${fullHash.slice(-4)}`;
      name = name.replace(fullHash, truncated);
    }

    if (name.includes('/') || name.includes('\\')) {
      const parts = name.split(/[/\\]/);
      name = parts[parts.length - 1];
    }
    name = name.replace(/\.(txt|md|pdf|json|csv)$/i, '');
    name = name
      .replace(/[_-]/g, ' ')
      .replace(/\b\w/g, (c) => c.toUpperCase());
    return name;
  };

  const title = cleanTitle(rawTitle);

  // Categorize source
  const getCategory = () => {
    const cid = chunkId.toLowerCase();
    const t = rawTitle.toLowerCase();
    if (cid.includes('icd') || t.includes('icd')) {
      return {
        label: 'ICD-10 Classification',
        color: 'text-sky-600 bg-sky-500/10 border-sky-500/20 dark:text-sky-400 dark:bg-sky-500/25',
      };
    }
    if (cid.includes('guide') || t.includes('guideline')) {
      return {
        label: 'Clinical Guideline',
        color: 'text-teal-600 bg-teal-500/10 border-teal-500/20 dark:text-teal-400 dark:bg-teal-500/25',
      };
    }
    if (cid.includes('lab') || cid.includes('ref')) {
      return {
        label: 'Lab Reference Standard',
        color: 'text-purple-600 bg-purple-500/10 border-purple-500/20 dark:text-purple-400 dark:bg-purple-500/25',
      };
    }
    if (cid.includes('drug') || cid.includes('med')) {
      return {
        label: 'Drug Monograph',
        color: 'text-amber-600 bg-amber-500/10 border-amber-500/20 dark:text-amber-400 dark:bg-amber-500/25',
      };
    }
    return {
      label: 'Medical Reference Source',
      color: 'text-zinc-600 bg-zinc-500/10 border-zinc-500/20 dark:text-zinc-400 dark:bg-zinc-500/25',
    };
  };

  const cat = getCategory();

  // Determine external URL for original clinical source documentation
  const getSourceUrl = () => {
    // Extract ICD-10 code using regex
    const icdPattern = /([A-Z]\d{2}(?:\.\d{1,4})?)/i;
    const match = title.match(icdPattern) || chunkId.match(icdPattern);
    const icdCode = match ? match[1].toUpperCase() : null;

    if (icdCode) {
      return `https://www.icd10data.com/Search.aspx?search=${icdCode}`;
    }

    // Clean the title term
    const term = title
      .replace(/Clinical Guideline:/i, '')
      .replace(/Lab Reference Standard:/i, '')
      .replace(/Drug Monograph:/i, '')
      .replace(/Medical Reference Source:/i, '')
      .replace(/Vector ID:/i, '')
      .replace(/\([A-Z]\d{2}(?:\.\d{1,4})?\)/i, '')
      .trim();

    const encodedTerm = encodeURIComponent(term);

    const cid = chunkId.toLowerCase();
    const t = title.toLowerCase();
    if (cid.includes('drug') || t.includes('drug')) {
      return `https://www.ncbi.nlm.nih.gov/books/?term=${encodedTerm}`;
    }
    if (cid.includes('lab') || cid.includes('ref') || t.includes('lab')) {
      return `https://medlineplus.gov/lab-tests/${encodedTerm}`;
    }

    return `https://pubmed.ncbi.nlm.nih.gov/?term=${encodedTerm}+guideline`;
  };

  const url = getSourceUrl();
  const displayLabel = label || (title.length > 20 ? `${title.slice(0, 20)}...` : title);

  return (
    <TooltipProvider>
      <Tooltip>
        <TooltipTrigger asChild>
          <a
            href={url}
            target="_blank"
            rel="noopener noreferrer"
            className="inline-flex items-center px-2 py-0.5 rounded-full text-[10px] font-bold bg-teal-50 hover:bg-teal-100/80 dark:bg-teal-950/20 dark:hover:bg-teal-900/30 text-teal-700 dark:text-teal-400 border border-teal-100 dark:border-teal-900/40 cursor-pointer select-none transition-all hover:scale-[1.02] active:scale-95 shadow-sm max-w-xs"
          >
            <BookOpen className="w-2.5 h-2.5 mr-1 shrink-0 text-teal-600 dark:text-teal-400" />
            <span className="truncate max-w-[120px] md:max-w-[180px]">{displayLabel}</span>
          </a>
        </TooltipTrigger>
        <TooltipContent className="bg-popover text-popover-foreground border-border text-[10px] p-3 max-w-[90vw] sm:max-w-xs rounded-xl shadow-lg leading-relaxed select-none">
          <div className="space-y-1.5 break-words">
            <div className="flex items-center justify-between gap-4">
              <span className={`px-1.5 py-0.5 rounded text-[8px] font-black uppercase tracking-wider border ${cat.color}`}>
                {cat.label}
              </span>
              <span className="text-zinc-450 dark:text-zinc-500 font-mono text-[8px] select-none">
                {isObject && source.chunk_id 
                  ? `ID: ${source.chunk_id.slice(0, 8)}...${source.chunk_id.slice(-4)}` 
                  : 'Local Vector DB'}
              </span>
            </div>
            <p className="font-bold text-foreground text-[11px] break-all">{title}</p>
            <p className="text-muted-foreground italic text-[9px] leading-normal">
              This medical reference provides diagnostic parameters and clinical evidence relevant to the identified health criteria. Content is derived from peer-reviewed resources to ensure the information is precise and actionable.
            </p>
            <div className="pt-1.5 border-t border-border flex items-center gap-1 text-teal-600 dark:text-teal-400 font-extrabold uppercase tracking-wider text-[8px]">
              <span>Click to view original source documentation</span>
              <span className="text-[10px]">↗</span>
            </div>
          </div>
        </TooltipContent>
      </Tooltip>
    </TooltipProvider>
  );
}
