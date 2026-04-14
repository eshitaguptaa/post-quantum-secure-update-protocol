'use client';

import { useEffect, useState } from 'react';

const LINE_DELAY_MS = 80;

interface LiveConsoleProps {
  consoleLogs: string[] | undefined | null;
  disabled?: boolean;
  className?: string;
}

export function LiveConsole({
  consoleLogs,
  disabled = false,
  className = '',
}: LiveConsoleProps) {
  const [visibleCount, setVisibleCount] = useState(0);
  const lines = consoleLogs ?? [];
  const hasLines = lines.length > 0;

  useEffect(() => {
    if (disabled || !hasLines) {
      setVisibleCount(0);
      return;
    }
    setVisibleCount(0);
    let cancelled = false;
    let idx = 0;
    const lineCount = lines.length;
    const tick = () => {
      if (cancelled || idx >= lineCount) return;
      idx += 1;
      setVisibleCount(idx);
      if (idx < lineCount) {
        timeoutId = window.setTimeout(tick, LINE_DELAY_MS);
      }
    };
    let timeoutId = window.setTimeout(tick, LINE_DELAY_MS);
    return () => {
      cancelled = true;
      if (timeoutId) clearTimeout(timeoutId);
    };
  }, [disabled, consoleLogs]);

  if (!hasLines) {
    return null;
  }

  const visibleLines = lines.slice(0, visibleCount);

  return (
    <div
      className={
        'rounded-lg border border-slate-600 overflow-hidden ' + className
      }
      aria-label="Live cryptographic console"
    >
      <div className="bg-slate-800/80 px-2 py-1.5 border-b border-slate-600 flex items-center gap-2">
        <span className="w-2 h-2 rounded-full bg-emerald-500/80" />
        <span className="text-xs font-mono text-slate-400">
          Cryptographic log (live)
        </span>
      </div>
      <div
        className="bg-black text-green-400/95 font-mono text-xs p-3 min-h-[180px] max-h-[320px] overflow-y-auto overflow-x-auto"
        style={{ fontFamily: 'ui-monospace, monospace' }}
      >
        {visibleLines.map((line, i) => (
          <div
            key={i}
            className="whitespace-pre-wrap break-all leading-relaxed"
          >
            <span className="text-slate-500 select-none">{'$ '}</span>
            {line}
          </div>
        ))}
        {visibleCount < lines.length && (
          <span className="inline-block w-2 h-4 bg-green-400/80 animate-pulse ml-0.5 align-middle" />
        )}
      </div>
    </div>
  );
}
