import React from 'react';
import { cn } from '../../lib/utils';
import { User, BookOpen } from 'lucide-react';
import RAGSourceChip from './RAGSourceChip';

// ─── JSON Repair ────────────────────────────────────────────────────────────────

const repairTruncatedJson = (jsonStr) => {
  if (!jsonStr) return "";
  let str = jsonStr.trim();
  try { JSON.parse(str); return str; } catch {}

  let openQuotes = false, stack = [], escaped = false, cleanStr = "";
  for (let i = 0; i < str.length; i++) {
    const c = str[i];
    if (escaped) { cleanStr += c; escaped = false; continue; }
    if (c === '\\') { cleanStr += c; escaped = true; continue; }
    if (c === '"') { openQuotes = !openQuotes; cleanStr += c; continue; }
    if (!openQuotes) {
      if (c === '{' || c === '[') stack.push(c);
      else if (c === '}' || c === ']') {
        const last = stack[stack.length - 1];
        if ((c === '}' && last === '{') || (c === ']' && last === '[')) stack.pop();
      }
    }
    cleanStr += c;
  }
  if (openQuotes) cleanStr += '"';

  let repaired = cleanStr.trim();
  while (true) {
    let changed = false;
    const lc = repaired[repaired.length - 1];
    if ([',', ':', ' ', '\n', '\t'].includes(lc)) { repaired = repaired.slice(0, -1); changed = true; }
    const tkm = repaired.match(/,\s*"[^"]*"\s*$/);
    if (tkm) { repaired = repaired.slice(0, -tkm[0].length); changed = true; }
    if (!changed) break;
  }
  while (stack.length > 0) { const l = stack.pop(); repaired += l === '{' ? '}' : ']'; }
  try { JSON.parse(repaired); return repaired; } catch { return null; }
};

// ─── Inline Text Formatters ─────────────────────────────────────────────────────

const parseInlineBold = (str) => {
  if (!str) return '';
  const parts = str.split(/\*\*([^*]+)\*\*/g);
  return parts.map((part, idx) =>
    idx % 2 === 1
      ? <strong key={idx} className="font-bold text-zinc-900 dark:text-white">{part}</strong>
      : part
  );
};

const renderFormattedText = (text) => {
  if (!text || typeof text !== 'string') return null;
  const lines = text.split('\n');
  let isList = false, listItems = [];
  const elements = [];

  const flushList = (key) => {
    if (listItems.length > 0) {
      elements.push(<ul key={key} className="my-1.5 pl-1 space-y-0.5 list-none">{listItems}</ul>);
      isList = false;
      listItems = [];
    }
  };

  lines.forEach((line, idx) => {
    const trimmed = line.trim();
    const bulletMatch = trimmed.match(/^[-*•]\s+(.*)/);
    const numberMatch = trimmed.match(/^(\d+)\.\s+(.*)/);

    if (bulletMatch || numberMatch) {
      isList = true;
      const content = bulletMatch ? bulletMatch[1] : numberMatch[2];
      const prefix = numberMatch ? `${numberMatch[1]}. ` : '';
      listItems.push(
        <li key={`li-${idx}`} className="flex items-start gap-1.5 text-zinc-700 dark:text-zinc-300">
          {numberMatch
            ? <span className="text-teal-600 dark:text-teal-400 font-bold font-mono text-[11px] select-none shrink-0 mt-px">{prefix}</span>
            : <span className="text-teal-500 dark:text-teal-400 select-none shrink-0 mt-1 text-[10px]">•</span>
          }
          <span className="leading-relaxed">{parseInlineBold(content)}</span>
        </li>
      );
    } else {
      flushList(`ul-${idx}`);
      if (trimmed) {
        const isHeader = trimmed.endsWith(':') && trimmed.length > 3 && trimmed.length < 80;
        if (isHeader) {
          elements.push(
            <h4 key={`h-${idx}`} className="font-bold text-teal-600 dark:text-teal-400 text-[11px] uppercase tracking-wider mt-3 mb-1 first:mt-0 select-none">{trimmed}</h4>
          );
        } else {
          elements.push(
            <p key={`p-${idx}`} className="my-1 leading-relaxed text-zinc-800 dark:text-zinc-200">{parseInlineBold(trimmed)}</p>
          );
        }
      } else if (elements.length > 0) {
        elements.push(<div key={`gap-${idx}`} className="h-1.5" />);
      }
    }
  });
  flushList('ul-end');
  return elements.length > 0 ? <div className="space-y-0.5">{elements}</div> : null;
};

// ─── Smart JSON Content Extractor ───────────────────────────────────────────────

const TEXT_KEYS = ['response', 'reply', 'message', 'text', 'advice'];
const INNER_TEXT_KEYS = ['greeting', 'message', 'text', 'reply', 'description', 'advice', 'note'];
const STRUCTURAL_KEYS = new Set([
  'interpretation', 'prevention_and_management', 'prevention', 'categories',
  'icd10_codes', 'icd10', 'recommendations', 'risk_factors', 'prevention_tips',
  'symptoms_extracted', 'symptoms_identified', 'differential_diagnoses',
  'differential_diagnosis', 'urgent_recommendations', 'key_findings',
  'next_steps', 'immediate_actions', 'follow_up', 'summary',
  'context_guidelines', 'context', 'status', 'preventive_measures',
]);
const SKIP_KEYS = new Set(['status', 'context_guidelines', 'context', 'guidelines']);

const extractContent = (parsed) => {
  if (!parsed || typeof parsed !== 'object') return { mainText: String(parsed ?? ''), structured: null };

  // The LLM often wraps everything under "response"
  const responseVal = parsed.response;
  const topLevel = typeof responseVal === 'object' && responseVal !== null ? responseVal : parsed;

  let mainText = '';

  // 1. Look for a string response/reply/message/text at top level
  for (const k of TEXT_KEYS) {
    if (parsed[k] && typeof parsed[k] === 'string') { mainText = parsed[k]; break; }
  }

  // 2. If response is an object, look for text keys inside it
  if (!mainText && typeof responseVal === 'object' && responseVal !== null) {
    const parts = [];
    INNER_TEXT_KEYS.forEach(ik => {
      if (responseVal[ik] && typeof responseVal[ik] === 'string') parts.push(responseVal[ik]);
    });
    if (parts.length > 0) mainText = parts.join('\n\n');
  }

  // 3. Look for direct text keys
  if (!mainText) {
    const parts = [];
    INNER_TEXT_KEYS.forEach(dk => {
      if (parsed[dk] && typeof parsed[dk] === 'string') parts.push(parsed[dk]);
    });
    if (parts.length > 0) mainText = parts.join('\n\n');
  }

  // 4. Look inside nested object keys (like "explanation", "analysis", "symptom_check")
  if (!mainText) {
    for (const k of Object.keys(topLevel)) {
      const val = topLevel[k];
      if (val && typeof val === 'object' && !Array.isArray(val)) {
        for (const ik of INNER_TEXT_KEYS) {
          if (val[ik] && typeof val[ik] === 'string') {
            mainText = val[ik];
            break;
          }
        }
      }
      if (mainText) break;
    }
  }

  // 5. Append note/disclaimer
  const noteVal = parsed.note || topLevel?.note || parsed.disclaimer || topLevel?.disclaimer;
  if (noteVal && typeof noteVal === 'string' && !mainText.includes(noteVal)) {
    mainText = mainText ? mainText + '\n\n' + noteVal : noteVal;
  }

  // 6. Collect all structured data from the response object
  const structured = topLevel && typeof topLevel === 'object' ? topLevel : parsed;

  return { mainText, structured };
};

// ─── Universal Recursive Renderer ───────────────────────────────────────────────
// This is the key innovation: instead of hard-coding every JSON shape,
// we recursively walk any object/array and render it as professional UI.

const formatKey = (key) => key.replace(/_/g, ' ').replace(/\b\w/g, c => c.toUpperCase());

const renderStringList = (items, icon = '•', colorClass = 'text-teal-500 dark:text-teal-400') => (
  <ul className="space-y-1 list-none">
    {items.map((item, idx) => (
      <li key={idx} className="flex items-start gap-1.5 text-[11px] md:text-xs text-zinc-700 dark:text-zinc-300">
        <span className={`${colorClass} select-none shrink-0 mt-0.5 text-[10px]`}>{icon}</span>
        <span className="leading-relaxed">{parseInlineBold(String(item))}</span>
      </li>
    ))}
  </ul>
);

const renderObjectCard = (obj, title, idx) => {
  if (!obj || typeof obj !== 'object') return null;
  const entries = Object.entries(obj).filter(([k]) => !SKIP_KEYS.has(k));
  if (entries.length === 0) return null;

  return (
    <div key={idx} className="p-3 border border-zinc-200/40 dark:border-zinc-800/50 bg-zinc-50/50 dark:bg-zinc-900/30 rounded-xl space-y-2">
      {title && <span className="font-bold text-zinc-800 dark:text-zinc-200 text-xs md:text-sm block">{title}</span>}
      {entries.map(([k, v], i) => renderKeyValue(k, v, `${idx}-${i}`))}
    </div>
  );
};

const renderKeyValue = (key, value, keyPrefix) => {
  const label = formatKey(key);

  // String
  if (typeof value === 'string') {
    return (
      <div key={keyPrefix} className="text-[11px] md:text-xs">
        <span className="text-zinc-500 dark:text-zinc-400 font-semibold">{label}: </span>
        <span className="text-zinc-700 dark:text-zinc-300">{parseInlineBold(value)}</span>
      </div>
    );
  }

  // Number / Boolean
  if (typeof value === 'number' || typeof value === 'boolean') {
    return (
      <div key={keyPrefix} className="text-[11px] md:text-xs">
        <span className="text-zinc-500 dark:text-zinc-400 font-semibold">{label}: </span>
        <span className="text-teal-600 dark:text-teal-400 font-mono font-bold">{String(value)}</span>
      </div>
    );
  }

  // Array of strings
  if (Array.isArray(value) && value.length > 0 && value.every(v => typeof v === 'string')) {
    return (
      <div key={keyPrefix} className="mt-1.5">
        <span className="text-teal-600 dark:text-teal-400 font-bold text-[10px] uppercase tracking-wider block mb-1">{label}:</span>
        {renderStringList(value)}
      </div>
    );
  }

  // Array of objects
  if (Array.isArray(value) && value.length > 0 && typeof value[0] === 'object') {
    return (
      <div key={keyPrefix} className="mt-1.5 space-y-2">
        <span className="text-teal-600 dark:text-teal-400 font-bold text-[10px] uppercase tracking-wider block mb-1">{label}:</span>
        {value.map((item, i) => renderObjectCard(item, null, `${keyPrefix}-${i}`))}
      </div>
    );
  }

  // Nested object
  if (typeof value === 'object' && value !== null && !Array.isArray(value)) {
    return (
      <div key={keyPrefix} className="mt-2">
        <span className="text-teal-600 dark:text-teal-400 font-bold text-[10px] uppercase tracking-wider block mb-1.5">{label}:</span>
        {renderObjectCard(value, null, keyPrefix)}
      </div>
    );
  }

  return null;
};

// ─── Specialized Clinical Renderers ─────────────────────────────────────────────
// These provide premium rendering for known clinical data patterns.

const renderBiomarkerInterpretation = (interpretation) => {
  if (!interpretation || typeof interpretation !== 'object') return null;
  const entries = Object.entries(interpretation).filter(([, v]) => v && typeof v === 'object');
  if (entries.length === 0) return null;

  return (
    <div className="mt-4 pt-3 border-t border-zinc-200/50 dark:border-zinc-800/50">
      <span className="font-bold text-teal-600 dark:text-teal-400 text-[10px] uppercase tracking-wider block mb-2">Biomarker Analysis:</span>
      <div className="space-y-2.5">
        {entries.map(([biomarker, d], idx) => {
          const name = formatKey(biomarker);
          const s = (d.status || 'normal').toLowerCase();
          let badge = 'text-emerald-600 bg-emerald-500/10 border-emerald-500/20';
          if (s === 'low') badge = 'text-sky-600 bg-sky-500/10 border-sky-500/20';
          else if (s === 'high') badge = 'text-orange-600 bg-orange-500/10 border-orange-500/20';
          else if (s.includes('critical')) badge = 'text-red-600 bg-red-500/10 border-red-500/20';

          return (
            <div key={idx} className="p-3 border border-zinc-200/40 dark:border-zinc-800/50 bg-zinc-50/50 dark:bg-zinc-900/30 rounded-xl space-y-1.5">
              <div className="flex items-center justify-between gap-2 flex-wrap">
                <div>
                  <span className="font-bold text-zinc-800 dark:text-zinc-200 text-xs">{name}</span>
                  {d.reference_range && <span className="text-[10px] text-zinc-400 ml-2">Range: {d.reference_range}</span>}
                </div>
                <div className="flex items-center gap-1.5">
                  {d.value != null && <span className="font-mono text-xs font-bold text-teal-600 dark:text-teal-400">{d.value}</span>}
                  <span className={`px-1.5 py-0.5 rounded text-[8px] font-black uppercase tracking-wider border ${badge}`}>
                    {d.status} {d.flag && `(${d.flag})`}
                  </span>
                </div>
              </div>
              {d.possible_causes?.length > 0 && (
                <div className="text-[10px]">
                  <span className="text-zinc-400 font-bold">Possible Causes: </span>
                  <span className="text-zinc-600 dark:text-zinc-400">{d.possible_causes.join(', ')}</span>
                </div>
              )}
              {d.recommendation && (
                <div className="text-[10px] pt-1 border-t border-zinc-200/20 dark:border-zinc-800/20">
                  <span className="text-teal-600 dark:text-teal-400 font-bold">Recommendation: </span>
                  <span className="text-zinc-600 dark:text-zinc-400">{d.recommendation}</span>
                </div>
              )}
            </div>
          );
        })}
      </div>
    </div>
  );
};

const renderPreventionAndManagement = (data) => {
  if (!data || typeof data !== 'object') return null;
  const entries = Object.entries(data).filter(([, v]) => v && typeof v === 'object');
  if (entries.length === 0) return null;

  return (
    <div className="mt-4 pt-3 border-t border-zinc-200/50 dark:border-zinc-800/50">
      <span className="font-bold text-teal-600 dark:text-teal-400 text-[10px] uppercase tracking-wider block mb-2">Prevention & Management:</span>
      <div className="space-y-2.5">
        {entries.map(([condition, info], idx) => (
          <div key={idx} className="p-3 border border-zinc-200/40 dark:border-zinc-800/50 bg-zinc-50/50 dark:bg-zinc-900/30 rounded-xl space-y-2">
            <span className="font-bold text-zinc-800 dark:text-zinc-200 text-xs block">{formatKey(condition)}</span>
            {info.description && <p className="text-[11px] text-zinc-500 dark:text-zinc-400 leading-relaxed">{info.description}</p>}
            {(info.preventive_measures || info.measures)?.length > 0 && (
              <div className="pt-1.5 border-t border-zinc-200/20 dark:border-zinc-800/20">
                <span className="text-teal-600 dark:text-teal-400 font-bold text-[10px] uppercase tracking-wider block mb-1">Preventive Actions:</span>
                {renderStringList(info.preventive_measures || info.measures, '•')}
              </div>
            )}
          </div>
        ))}
      </div>
    </div>
  );
};

const renderUrgentAlerts = (data) => {
  if (!data) return null;

  // Array format
  if (Array.isArray(data) && data.length > 0) {
    return (
      <div className="mt-3 pt-3 border-t border-zinc-200/50 dark:border-zinc-800/50">
        <span className="font-bold text-red-600 dark:text-red-400 text-[10px] uppercase tracking-wider mb-1.5 flex items-center gap-1 select-none">
          <span className="animate-pulse w-1.5 h-1.5 rounded-full bg-red-500 shrink-0" /> Urgent Recommendations:
        </span>
        <ul className="space-y-1.5 list-none mt-1.5">
          {data.map((rec, idx) => (
            <li key={idx} className="flex items-start gap-1.5 p-2 bg-red-500/5 dark:bg-red-500/10 border border-red-500/10 dark:border-red-500/20 rounded-xl text-[11px] font-semibold text-red-700 dark:text-red-400">
              <span className="text-red-500 select-none shrink-0">⚠</span>
              <span>{rec}</span>
            </li>
          ))}
        </ul>
      </div>
    );
  }

  // Object format with immediate_actions / next_steps
  if (typeof data === 'object') {
    const actions = data.immediate_actions || data.immediate || [];
    const steps = data.next_steps || data.steps || [];
    if (actions.length === 0 && steps.length === 0) return null;

    return (
      <div className="mt-3 pt-3 border-t border-zinc-200/50 dark:border-zinc-800/50 space-y-3">
        {actions.length > 0 && (
          <div>
            <span className="font-bold text-red-600 dark:text-red-400 text-[10px] uppercase tracking-wider mb-1.5 flex items-center gap-1 select-none">
              <span className="animate-pulse w-1.5 h-1.5 rounded-full bg-red-500 shrink-0" /> Immediate Actions Required:
            </span>
            <ul className="space-y-1.5 list-none mt-1.5">
              {actions.map((rec, idx) => (
                <li key={idx} className="flex items-start gap-1.5 p-2 bg-red-500/5 dark:bg-red-500/10 border border-red-500/10 dark:border-red-500/20 rounded-xl text-[11px] font-semibold text-red-700 dark:text-red-400">
                  <span className="text-red-500 select-none shrink-0">⚠</span>
                  <span>{rec}</span>
                </li>
              ))}
            </ul>
          </div>
        )}
        {steps.length > 0 && (
          <div>
            <span className="font-bold text-teal-600 dark:text-teal-400 text-[10px] uppercase tracking-wider block mb-1">Recommended Follow-up:</span>
            {renderStringList(steps, '→')}
          </div>
        )}
      </div>
    );
  }
  return null;
};

// ─── Render Structured Data (orchestrator) ──────────────────────────────────────
// This tries specialized renderers first, then falls back to the universal renderer.

const renderStructuredData = (data) => {
  if (!data || typeof data !== 'object') return null;

  const sections = [];

  // Specialized: Biomarker interpretation
  const interp = data.interpretation;
  if (interp && typeof interp === 'object' && !Array.isArray(interp)) {
    sections.push(<React.Fragment key="interp">{renderBiomarkerInterpretation(interp)}</React.Fragment>);
  }

  // Specialized: Prevention & management
  const pam = data.prevention_and_management || data.prevention;
  if (pam && typeof pam === 'object' && !Array.isArray(pam)) {
    sections.push(<React.Fragment key="pam">{renderPreventionAndManagement(pam)}</React.Fragment>);
  }

  // Specialized: Urgent recommendations
  const urgent = data.urgent_recommendations;
  if (urgent) {
    sections.push(<React.Fragment key="urgent">{renderUrgentAlerts(urgent)}</React.Fragment>);
  }

  // Specialized: Key findings (array of strings)
  const findings = data.key_findings || data.summary?.key_findings;
  if (Array.isArray(findings) && findings.length > 0) {
    sections.push(
      <div key="findings" className="mt-3 pt-3 border-t border-zinc-200/50 dark:border-zinc-800/50">
        <span className="font-bold text-teal-600 dark:text-teal-400 text-[10px] uppercase tracking-wider block mb-1.5">Key Findings:</span>
        {renderStringList(findings, '•')}
      </div>
    );
  }

  // Specialized: Next steps
  const ns = data.next_steps || data.follow_up?.next_steps;
  if (Array.isArray(ns) && ns.length > 0) {
    sections.push(
      <div key="ns" className="mt-3 pt-3 border-t border-zinc-200/50 dark:border-zinc-800/50">
        <span className="font-bold text-teal-600 dark:text-teal-400 text-[10px] uppercase tracking-wider block mb-1.5">Recommended Next Steps:</span>
        {renderStringList(ns, '→')}
      </div>
    );
  }

  // Specialized: Recommendations
  const recs = data.recommendations;
  if (recs) {
    if (Array.isArray(recs) && recs.length > 0) {
      sections.push(
        <div key="recs" className="mt-3 pt-3 border-t border-zinc-200/50 dark:border-zinc-800/50">
          <span className="font-bold text-teal-600 dark:text-teal-400 text-[10px] uppercase tracking-wider block mb-1.5">Recommendations:</span>
          {recs.every(r => typeof r === 'string')
            ? renderStringList(recs, '✓', 'text-emerald-500 dark:text-emerald-400')
            : recs.map((r, i) => renderObjectCard(r, null, `rec-${i}`))
          }
        </div>
      );
    } else if (typeof recs === 'object' && !Array.isArray(recs)) {
      sections.push(
        <div key="recs" className="mt-3 pt-3 border-t border-zinc-200/50 dark:border-zinc-800/50">
          <span className="font-bold text-teal-600 dark:text-teal-400 text-[10px] uppercase tracking-wider block mb-1.5">Recommendations:</span>
          {Object.entries(recs).map(([k, v], i) => renderKeyValue(k, v, `rec-${i}`))}
        </div>
      );
    }
  }

  // Specialized: Risk factors & prevention tips side-by-side
  const rf = data.risk_factors;
  const pt = data.prevention_tips;
  if ((Array.isArray(rf) && rf.length > 0) || (Array.isArray(pt) && pt.length > 0)) {
    sections.push(
      <div key="rf-pt" className="mt-3 pt-3 border-t border-zinc-200/50 dark:border-zinc-800/50 grid grid-cols-1 sm:grid-cols-2 gap-3">
        {Array.isArray(rf) && rf.length > 0 && (
          <div>
            <span className="font-bold text-teal-600 dark:text-teal-400 text-[10px] uppercase tracking-wider block mb-1">Risk Factors:</span>
            {renderStringList(rf, '•', 'text-red-500 dark:text-red-400')}
          </div>
        )}
        {Array.isArray(pt) && pt.length > 0 && (
          <div>
            <span className="font-bold text-teal-600 dark:text-teal-400 text-[10px] uppercase tracking-wider block mb-1">Prevention Tips:</span>
            {renderStringList(pt, '✓', 'text-emerald-500 dark:text-emerald-400')}
          </div>
        )}
      </div>
    );
  }

  // Specialized: Symptoms extracted
  const symptoms = data.symptoms_extracted || data.symptoms_identified;
  if (Array.isArray(symptoms) && symptoms.length > 0) {
    sections.push(
      <div key="symptoms" className="mt-3 pt-3 border-t border-zinc-200/50 dark:border-zinc-800/50">
        <span className="font-bold text-teal-600 dark:text-teal-400 text-[10px] uppercase tracking-wider block mb-2">Symptoms Identified:</span>
        <div className="flex flex-wrap gap-1.5">
          {symptoms.map((s, idx) => {
            const name = s.name || s.symptom || 'Unknown';
            const sev = s.severity || '';
            const dur = s.duration_days ? `${s.duration_days}d` : '';
            return (
              <div key={idx} className="px-2 py-1 rounded-lg bg-teal-500/5 dark:bg-teal-500/10 border border-teal-500/10 dark:border-teal-500/20 text-[11px] font-semibold text-zinc-800 dark:text-zinc-200 flex items-center gap-1.5 select-none">
                <span className="font-bold">{name}</span>
                {sev && <span className="text-[8px] px-1 rounded bg-zinc-200 dark:bg-zinc-800 text-zinc-500 uppercase font-bold">{sev}</span>}
                {dur && <span className="text-[9px] text-zinc-400 font-mono">({dur})</span>}
              </div>
            );
          })}
        </div>
      </div>
    );
  }

  // Specialized: Differential diagnoses
  const dd = data.differential_diagnoses || data.differential_diagnosis;
  if (Array.isArray(dd) && dd.length > 0) {
    sections.push(
      <div key="dd" className="mt-3 pt-3 border-t border-zinc-200/50 dark:border-zinc-800/50">
        <span className="font-bold text-teal-600 dark:text-teal-400 text-[10px] uppercase tracking-wider block mb-2">Differential Diagnoses:</span>
        <div className="space-y-1.5">
          {dd.map((diag, idx) => {
            const cond = diag.condition || diag.diagnosis || 'Unknown';
            const prob = diag.probability || diag.confidence_score;
            const rationale = diag.clinical_rationale || '';
            return (
              <div key={idx} className="p-2 border border-zinc-200/40 dark:border-zinc-800/50 bg-zinc-50/50 dark:bg-zinc-900/30 rounded-xl">
                <div className="flex items-center justify-between gap-2">
                  <span className="font-bold text-zinc-700 dark:text-zinc-300 text-xs">{cond}</span>
                  {prob != null && (
                    <span className="text-[9px] font-bold uppercase px-1.5 py-0.5 rounded border border-zinc-200/60 dark:border-zinc-800 bg-zinc-100/50 dark:bg-zinc-800 text-zinc-500 shrink-0">
                      {typeof prob === 'number' ? `${(prob * 100).toFixed(0)}%` : prob}
                    </span>
                  )}
                </div>
                {rationale && <p className="text-[10px] text-zinc-500 dark:text-zinc-400 mt-1">{rationale}</p>}
              </div>
            );
          })}
        </div>
      </div>
    );
  }

  // Specialized: Categories table
  const cats = data.categories;
  if (Array.isArray(cats) && cats.length > 0) {
    sections.push(
      <div key="cats" className="mt-3 pt-3 border-t border-zinc-200/50 dark:border-zinc-800/50 overflow-x-auto">
        <span className="font-bold text-teal-600 dark:text-teal-400 text-[10px] uppercase tracking-wider block mb-2">Clinical Classifications:</span>
        <table className="w-full text-left border-collapse text-[10px] md:text-[11px] min-w-[300px]">
          <thead>
            <tr className="border-b border-zinc-200/60 dark:border-zinc-800/80 text-zinc-500 dark:text-zinc-400 font-bold">
              {Object.keys(cats[0]).map(k => <th key={k} className="pb-1.5 pr-2">{formatKey(k)}</th>)}
            </tr>
          </thead>
          <tbody className="divide-y divide-zinc-200/40 dark:divide-zinc-800/40">
            {cats.map((row, idx) => (
              <tr key={idx}>
                {Object.values(row).map((val, ci) => (
                  <td key={ci} className="py-1.5 pr-2 text-zinc-700 dark:text-zinc-300">{String(val)}</td>
                ))}
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    );
  }

  // ─── Universal fallback ───────────────────────────────────────────────
  // For any remaining keys we haven't handled with specialized renderers,
  // render them with the universal recursive approach.
  const handledKeys = new Set([
    'interpretation', 'prevention_and_management', 'prevention',
    'urgent_recommendations', 'key_findings', 'next_steps', 'follow_up',
    'recommendations', 'risk_factors', 'prevention_tips',
    'symptoms_extracted', 'symptoms_identified',
    'differential_diagnoses', 'differential_diagnosis', 'categories',
    'summary', // summary's inner keys are handled above
    // Skip non-display keys
    'response', 'reply', 'message', 'text', 'advice',
    'greeting', 'note', 'disclaimer', 'status',
    'context_guidelines', 'context', 'guidelines',
  ]);

  const remainingEntries = Object.entries(data).filter(([k, v]) => {
    if (handledKeys.has(k)) return false;
    if (v === null || v === undefined) return false;
    if (typeof v === 'string' && v.length === 0) return false;
    return true;
  });

  if (remainingEntries.length > 0) {
    sections.push(
      <div key="remaining" className="mt-3 pt-3 border-t border-zinc-200/50 dark:border-zinc-800/50 space-y-2">
        {remainingEntries.map(([k, v], i) => renderKeyValue(k, v, `rem-${i}`))}
      </div>
    );
  }

  return sections.length > 0 ? <>{sections}</> : null;
};

// ─── Guidelines Checklist ───────────────────────────────────────────────────────

const renderGuidelines = (guidelines) => {
  if (!guidelines || typeof guidelines !== 'object') return null;
  const entries = Object.entries(guidelines).filter(([, v]) => v);
  if (entries.length === 0) return null;

  return (
    <div className="flex flex-wrap gap-1.5 mt-3 pt-3 border-t border-zinc-200/50 dark:border-zinc-800/50 text-[10px]">
      <span className="font-bold text-teal-600 dark:text-teal-400 select-none uppercase tracking-wider w-full mb-1">Safety Rules Enforced:</span>
      {entries.map(([key]) => (
        <span key={key} className="px-2 py-0.5 rounded bg-emerald-500/10 border border-emerald-500/20 text-emerald-600 dark:text-emerald-400 font-bold select-none font-mono tracking-wide">
          ✓ {formatKey(key)}
        </span>
      ))}
    </div>
  );
};

// ─── Partial Text Extractor for JSON streams ────────────────────────────────────

const extractPartialText = (rawStr) => {
  if (!rawStr) return null;
  const keys = ['summary', 'response', 'reply', 'text', 'advice', 'message'];
  for (const key of keys) {
    const regex = new RegExp(`"${key}"\\s*:\\s*"([^"\\\\]*(?:\\\\.[^"\\\\]*)*)`, 'i');
    const match = rawStr.match(regex);
    if (match && match[1]) {
      return match[1]
        .replace(/\\"/g, '"')
        .replace(/\\n/g, '\n')
        .replace(/\\t/g, '\t')
        .replace(/\\\\/g, '\\');
    }
  }
  return null;
};

// ─── Main ChatBubble Component ──────────────────────────────────────────────────

export default function ChatBubble({ message, sources = [], isStreaming }) {
  const { role, content, created_at, language, sources: msgSources } = message;
  const isUser = role === 'user';

  // ── Parse JSON ──
  let parsedJson = null;
  let mainText = content;
  let structuredData = null;

  if (content && typeof content === 'object') {
    parsedJson = content;
    const { mainText: mt, structured } = extractContent(content);
    mainText = mt;
    structuredData = structured;
  } else if (typeof content === 'string') {
    let trimmed = content.trim();
    if (trimmed.startsWith('{') || trimmed.startsWith('[')) {
      // Try repair if truncated
      if ((trimmed.startsWith('{') && !trimmed.endsWith('}')) || (trimmed.startsWith('[') && !trimmed.endsWith(']'))) {
        const repaired = repairTruncatedJson(trimmed);
        if (repaired) trimmed = repaired;
      }
      try {
        const parsed = JSON.parse(trimmed);
        parsedJson = parsed;
        const { mainText: mt, structured } = extractContent(parsed);
        mainText = mt || '';
        structuredData = structured;
      } catch {
        // Truncated / Invalid JSON (e.g. during streaming)
        const partialText = extractPartialText(content);
        if (partialText) {
          mainText = partialText;
        } else if (isStreaming) {
          mainText = ""; // Show streaming typing dots
        } else {
          mainText = content; // Fallback to raw content for legacy / completed broken messages
        }
        structuredData = null;
      }
    }
  }

  // Ensure mainText is a string
  if (typeof mainText !== 'string') mainText = '';

  // If no mainText and we have structured data, show a header
  if (!mainText && structuredData) {
    mainText = 'Here is the analysis based on your query:';
  }

  const displaySources = (sources?.length > 0) ? sources : (msgSources || []);
  const guidelines = parsedJson?.context?.guidelines || parsedJson?.context_guidelines?.guidelines;

  return (
    <div
      className={cn(
        'flex w-full items-start gap-3 my-3 animate-in fade-in slide-in-from-bottom-2 duration-300 select-none',
        isUser ? 'justify-end' : 'justify-start'
      )}
    >
      {/* Bot Avatar */}
      {!isUser && (
        <div className="flex h-8 w-8 shrink-0 items-center justify-center rounded-full bg-gradient-to-br from-teal-500 to-teal-700 text-white shadow-md dark:from-teal-600 dark:to-teal-900">
          <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 72 72" fill="none" className={cn("w-4 h-4 shrink-0", isStreaming && "animate-pulse")}>
            <path fill="currentColor" fillRule="evenodd" d="M24,16 H48 A8,8 0 0 1 56,24 V48 A8,8 0 0 1 48,56 H24 A8,8 0 0 1 16,48 V24 A8,8 0 0 1 24,16 Z M32,26 H40 V32 H46 V40 H40 V46 H32 V40 H26 V32 H32 Z" />
          </svg>
        </div>
      )}

      {/* Message Container */}
      <div className={cn('flex flex-col max-w-[80%] md:max-w-[75%]', isUser ? 'items-end' : 'items-start')}>
        <div
          className={cn(
            'rounded-2xl px-4 py-3 text-[13px] leading-relaxed shadow-sm border',
            isUser
              ? 'bg-teal-600 border-teal-500/50 text-white rounded-tr-md dark:bg-teal-700/80 dark:border-teal-600/30'
              : 'bg-white border-zinc-200/80 text-zinc-800 rounded-tl-md dark:bg-zinc-900/60 dark:border-zinc-800/80 dark:text-zinc-200'
          )}
        >
          {/* Main message text */}
          <div>
            {isStreaming && !mainText ? (
              <div className="flex items-center gap-1.5 py-1 px-0.5 justify-start select-none">
                <span className="w-1.5 h-1.5 rounded-full bg-teal-600 dark:bg-teal-400 animate-bounce" style={{ animationDelay: '0ms' }} />
                <span className="w-1.5 h-1.5 rounded-full bg-teal-600 dark:bg-teal-400 animate-bounce" style={{ animationDelay: '150ms' }} />
                <span className="w-1.5 h-1.5 rounded-full bg-teal-600 dark:bg-teal-400 animate-bounce" style={{ animationDelay: '300ms' }} />
              </div>
            ) : (
              renderFormattedText(mainText)
            )}
          </div>

          {/* Structured clinical data — rendered automatically for any JSON shape */}
          {!isUser && structuredData && renderStructuredData(structuredData)}

          {/* Guidelines checklist */}
          {!isUser && guidelines && renderGuidelines(guidelines)}
        </div>

        {/* Timestamp */}
        <div className="flex items-center gap-1.5 mt-1 px-1 text-[9px] text-zinc-400 dark:text-zinc-500">
          <span>{created_at ? new Date(created_at).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }) : ''}</span>
          {language && language !== 'en' && (
            <span className="uppercase px-1 rounded bg-zinc-100 dark:bg-zinc-800 font-bold">{language}</span>
          )}
        </div>

        {/* Sources */}
        {!isUser && displaySources?.length > 0 && (
          <div className="flex flex-wrap gap-1.5 mt-1.5 select-none">
            <span className="inline-flex items-center text-[9px] text-zinc-400 dark:text-zinc-500 mr-1 py-0.5 font-bold uppercase tracking-wider">
              <BookOpen className="w-3 h-3 mr-1 text-teal-600 dark:text-teal-400" /> Sources:
            </span>
            {displaySources.map((src, idx) => (
              <RAGSourceChip key={idx} source={src} />
            ))}
          </div>
        )}
      </div>

      {/* User Avatar */}
      {isUser && (
        <div className="flex h-8 w-8 shrink-0 items-center justify-center rounded-full bg-gradient-to-br from-zinc-600 to-zinc-800 text-white shadow-md dark:from-zinc-500 dark:to-zinc-700">
          <User className="h-4 w-4" />
        </div>
      )}
    </div>
  );
}
