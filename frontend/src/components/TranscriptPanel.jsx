import { useEffect, useState } from "react";
import { getTranscript } from "../api/client";

function formatSec(s) {
  if (s == null || Number.isNaN(Number(s))) return "?";
  return Number(s).toFixed(1);
}

export default function TranscriptPanel({ fileId, fileType, onTimestamp }) {
  const [segments, setSegments] = useState([]);
  const [fullText, setFullText] = useState("");
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");

  const isMedia = fileType === "AUDIO" || fileType === "VIDEO";

  useEffect(() => {
    if (!isMedia) {
      setSegments([]);
      setFullText("");
      setError("");
      setLoading(false);
      return;
    }
    let cancelled = false;
    (async () => {
      setLoading(true);
      setError("");
      try {
        const data = await getTranscript(fileId);
        if (cancelled) return;
        setFullText(data.fullText || "");
        setSegments(data.segments || []);
      } catch {
        if (!cancelled) {
          setError("unavailable");
          setSegments([]);
          setFullText("");
        }
      } finally {
        if (!cancelled) setLoading(false);
      }
    })();
    return () => {
      cancelled = true;
    };
  }, [fileId, isMedia]);

  if (!isMedia) {
    return (
      <div className="rounded-xl border border-slate-200 bg-slate-50 p-4 text-sm text-slate-600">
        No transcript available (PDF documents use text extraction instead).
      </div>
    );
  }

  return (
    <div className="flex max-h-80 flex-col rounded-xl border border-slate-200 bg-white shadow-sm">
      <h3 className="border-b border-slate-100 px-4 py-2 text-sm font-semibold text-slate-800">
        Transcript
      </h3>
      <div className="flex-1 overflow-y-auto p-3">
        {loading && (
          <p className="text-sm text-slate-500" aria-busy="true">
            Loading transcript…
          </p>
        )}
        {!loading && error && (
          <p className="text-sm text-slate-600">No transcript available</p>
        )}
        {!loading && !error && segments.length === 0 && !fullText && (
          <p className="text-sm text-slate-600">No transcript available</p>
        )}
        {!loading && !error && segments.length > 0 && (
          <ul className="space-y-3">
            {segments.map((seg) => (
              <li key={seg.id}>
                <button
                  type="button"
                  onClick={() => onTimestamp?.(seg.startTime ?? 0)}
                  className="w-full rounded-lg border border-transparent text-left hover:border-primary/30 hover:bg-primary-light/30"
                >
                  <span className="text-xs font-semibold text-primary">
                    [{formatSec(seg.startTime)}s - {formatSec(seg.endTime)}s]
                  </span>
                  <p className="mt-0.5 text-sm text-slate-700">{seg.text}</p>
                </button>
              </li>
            ))}
          </ul>
        )}
        {!loading && !error && segments.length === 0 && fullText && (
          <p className="whitespace-pre-wrap text-sm text-slate-700">{fullText}</p>
        )}
      </div>
    </div>
  );
}
