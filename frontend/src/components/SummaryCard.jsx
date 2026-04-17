import { useEffect, useState } from "react";
import { getSummary } from "../api/client";

function formatSummaryBody(text) {
  if (!text) return null;
  const lines = text.split(/\r?\n/).filter((l) => l.trim().length > 0);
  return (
    <div className="space-y-2">
      {lines.map((line, i) => {
        const trimmed = line.trim();
        const isBullet = /^[•\-\*]/.test(trimmed);
        return (
          <p
            key={i}
            className={`text-sm text-slate-700 ${isBullet ? "border-l-2 border-primary/40 pl-3" : ""}`}
          >
            {trimmed.replace(/^[•\-\*]\s*/, "")}
          </p>
        );
      })}
    </div>
  );
}

export default function SummaryCard({ fileId, fileName }) {
  const [summary, setSummary] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    let cancelled = false;
    (async () => {
      setLoading(true);
      setError("");
      try {
        const data = await getSummary(fileId);
        if (!cancelled) setSummary(data);
      } catch (e) {
        if (!cancelled) {
          setError(e.response?.data?.message || e.message || "Could not load summary.");
        }
      } finally {
        if (!cancelled) setLoading(false);
      }
    })();
    return () => {
      cancelled = true;
    };
  }, [fileId]);

  return (
    <details className="group rounded-xl border border-primary/25 bg-white shadow-sm open:shadow-md">
      <summary className="cursor-pointer list-none rounded-xl px-4 py-3 font-semibold text-primary-dark hover:bg-primary-light/40 [&::-webkit-details-marker]:hidden">
        <span className="flex items-center justify-between gap-2">
          <span>Summary — {fileName}</span>
          <span className="text-xs font-normal text-slate-500 group-open:hidden">Expand</span>
          <span className="hidden text-xs font-normal text-slate-500 group-open:inline">Collapse</span>
        </span>
      </summary>
      <div className="border-t border-primary/15 px-4 pb-4 pt-2">
        {loading && (
          <div className="space-y-2 animate-pulse" aria-busy="true">
            <div className="h-3 w-full rounded bg-slate-200" />
            <div className="h-3 w-[92%] rounded bg-slate-200" />
            <div className="h-3 w-4/5 rounded bg-slate-200" />
          </div>
        )}
        {!loading && error && <p className="text-sm text-red-700">{error}</p>}
        {!loading && !error && summary && (
          <div className="border-l-2 border-primary/40 pl-3">{formatSummaryBody(summary.summary)}</div>
        )}
      </div>
    </details>
  );
}
