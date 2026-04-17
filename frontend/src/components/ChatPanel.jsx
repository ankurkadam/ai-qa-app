import { useEffect, useRef, useState } from "react";

function formatTime(s) {
  if (s == null || Number.isNaN(Number(s))) return "?";
  return `${Number(s).toFixed(1)}`;
}

export default function ChatPanel({ messages, loading, onSend, onTimestamp, emptyHint }) {
  const [text, setText] = useState("");
  const bottomRef = useRef(null);
  const scrollRef = useRef(null);

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: "smooth" });
  }, [messages, loading]);

  async function submit() {
    const trimmed = text.trim();
    if (!trimmed || loading) return;
    setText("");
    await onSend(trimmed);
  }

  function handleKeyDown(e) {
    if (e.key === "Enter" && !e.shiftKey) {
      e.preventDefault();
      submit();
    }
  }

  const isUser = (role) => String(role).toUpperCase() === "USER";

  return (
    <div className="flex min-h-[420px] flex-col rounded-xl border border-slate-200 bg-white shadow-sm">
      <div
        ref={scrollRef}
        className="flex-1 space-y-4 overflow-y-auto p-4"
        style={{ maxHeight: "min(55vh, 520px)" }}
      >
        {!messages?.length && !loading && (
          <p className="py-12 text-center text-slate-500">{emptyHint}</p>
        )}

        {messages?.map((m) => (
          <div
            key={m.id}
            className={`flex ${isUser(m.role) ? "justify-end" : "justify-start"}`}
          >
            <div
              className={`max-w-[85%] rounded-2xl px-4 py-2 shadow-sm ${
                isUser(m.role)
                  ? "bg-primary text-white rounded-br-md"
                  : "bg-slate-100 text-slate-900 rounded-bl-md border border-slate-200"
              }`}
            >
              <p className="whitespace-pre-wrap text-sm leading-relaxed">{m.content}</p>
              {!isUser(m.role) && m.timestamps?.length > 0 && (
                <div className="mt-2 flex flex-wrap gap-2 border-t border-slate-200/80 pt-2">
                  {m.timestamps.map((ts, i) => (
                    <button
                      key={i}
                      type="button"
                      onClick={() => onTimestamp?.(ts.start ?? 0)}
                      className="text-xs font-medium text-primary hover:text-primary-dark underline decoration-primary/40"
                    >
                      ▶ Play {formatTime(ts.start)}s – {formatTime(ts.end)}s
                    </button>
                  ))}
                </div>
              )}
            </div>
          </div>
        ))}

        {loading && (
          <div className="flex justify-start">
            <div className="flex items-center gap-2 rounded-2xl rounded-bl-md border border-slate-200 bg-slate-100 px-4 py-3">
              <span className="sr-only">Assistant is typing</span>
              <span className="flex gap-1">
                <span className="h-2 w-2 animate-bounce rounded-full bg-slate-400 [animation-delay:-0.3s]" />
                <span className="h-2 w-2 animate-bounce rounded-full bg-slate-400 [animation-delay:-0.15s]" />
                <span className="h-2 w-2 animate-bounce rounded-full bg-slate-400" />
              </span>
            </div>
          </div>
        )}

        <div ref={bottomRef} />
      </div>

      <div className="border-t border-slate-200 p-3">
        <div className="flex gap-2">
          <textarea
            rows={2}
            value={text}
            onChange={(e) => setText(e.target.value)}
            onKeyDown={handleKeyDown}
            placeholder="Ask a question…"
            className="min-h-[44px] flex-1 resize-none rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-primary focus:outline-none focus:ring-2 focus:ring-primary/30"
            disabled={loading}
          />
          <button
            type="button"
            onClick={submit}
            disabled={loading || !text.trim()}
            className="self-end rounded-lg bg-primary px-4 py-2 text-sm font-medium text-white hover:bg-primary-dark disabled:opacity-50"
          >
            Send
          </button>
        </div>
      </div>
    </div>
  );
}
