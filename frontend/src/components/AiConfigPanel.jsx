import { useCallback, useEffect, useMemo, useState } from "react";
import { getAiConfig, saveAiConfig, testAiConnection } from "../api/client";

const PROVIDER_OPTIONS = [
  { value: "XAI", label: "xAI" },
  { value: "OPENAI", label: "OPENAI" },
  { value: "OLLAMA", label: "OLLAMA" },
];

const MODELS = {
  XAI: ["grok-3-mini", "grok-3", "grok-2"],
  OPENAI: ["gpt-4o", "gpt-4o-mini", "gpt-3.5-turbo"],
  OLLAMA: ["llama3.2", "llama3.1:8b", "phi3", "mistral"],
};

const DEFAULT_PROVIDER = "XAI";

export default function AiConfigPanel({ onClose, onSaved }) {
  const [provider, setProvider] = useState(DEFAULT_PROVIDER);
  const [model, setModel] = useState(MODELS.XAI[0]);
  const [apiKey, setApiKey] = useState("");
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [testing, setTesting] = useState(false);
  const [error, setError] = useState("");
  const [testResult, setTestResult] = useState(null);
  const [summary, setSummary] = useState(null);

  const modelsForProvider = useMemo(() => MODELS[provider] || MODELS.XAI, [provider]);

  const load = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const cfg = await getAiConfig();
      const p = cfg.provider || DEFAULT_PROVIDER;
      setProvider(p);
      setModel(cfg.model || MODELS[p]?.[0] || MODELS.XAI[0]);
      setApiKey("");
      setSummary(
        `Currently using: ${cfg.provider} / ${cfg.model} (key: ${cfg.apiKeyMasked})`
      );
    } catch (e) {
      if (e.response?.status === 404) {
        setSummary(null);
        setProvider(DEFAULT_PROVIDER);
        setModel(MODELS.XAI[0]);
      } else {
        setError(e.response?.data?.message || e.message || "Could not load AI settings.");
      }
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  useEffect(() => {
    if (!modelsForProvider.includes(model)) {
      setModel(modelsForProvider[0]);
    }
  }, [provider, modelsForProvider, model]);

  async function handleSave(e) {
    e.preventDefault();
    setSaving(true);
    setError("");
    setTestResult(null);
    try {
      const keyPayload = provider === "OLLAMA" ? (apiKey.trim() || "") : apiKey;
      await saveAiConfig(provider, model, keyPayload);
      await load();
      onSaved?.();
    } catch (err) {
      setError(err.response?.data?.message || err.message || "Save failed.");
    } finally {
      setSaving(false);
    }
  }

  async function handleTest() {
    setTesting(true);
    setTestResult(null);
    setError("");
    try {
      const r = await testAiConnection();
      setTestResult(r);
    } catch (err) {
      setTestResult({
        success: false,
        message: err.response?.data?.message || err.message || "Test failed.",
      });
    } finally {
      setTesting(false);
    }
  }

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 p-4">
      <div
        className="absolute inset-0"
        aria-hidden
        onClick={onClose}
      />
      <div className="relative z-10 w-full max-w-lg rounded-2xl border border-slate-200 bg-white p-6 shadow-xl">
        <div className="mb-4 flex items-start justify-between gap-4">
          <div>
            <h2 className="text-lg font-semibold text-primary-dark">AI configuration</h2>
            <p className="mt-1 text-sm text-slate-600">
              Choose provider and model. Keys are stored per account — never hardcoded in the app.
            </p>
          </div>
          <button
            type="button"
            onClick={onClose}
            className="rounded-lg px-2 py-1 text-sm text-slate-500 hover:bg-slate-100"
          >
            ✕
          </button>
        </div>

        {loading && (
          <p className="text-sm text-slate-600" role="status">
            Loading…
          </p>
        )}

        {!loading && summary && (
          <p className="mb-4 rounded-lg bg-primary-light/40 px-3 py-2 text-sm text-primary-dark">
            {summary}
          </p>
        )}

        {provider === "XAI" && (
          <p className="mb-4 rounded-lg border border-slate-200 bg-slate-50 px-3 py-2 text-sm text-slate-700">
            Get your free API key at{" "}
            <a
              href="https://console.x.ai"
              target="_blank"
              rel="noopener noreferrer"
              className="font-medium text-primary underline"
            >
              console.x.ai
            </a>
            .
          </p>
        )}

        {provider === "OLLAMA" && (
          <p className="mb-4 rounded-lg border border-amber-200 bg-amber-50 px-3 py-2 text-sm text-amber-900">
            No API key needed for Ollama — make sure Ollama is running locally (default{" "}
            <code className="rounded bg-white/80 px-1">http://localhost:11434</code>).
          </p>
        )}

        <form onSubmit={handleSave} className="space-y-4">
          <div>
            <label htmlFor="ai-provider" className="mb-1 block text-sm font-medium text-slate-700">
              Provider
            </label>
            <select
              id="ai-provider"
              value={provider}
              onChange={(e) => setProvider(e.target.value)}
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            >
              {PROVIDER_OPTIONS.map((p) => (
                <option key={p.value} value={p.value}>
                  {p.label}
                </option>
              ))}
            </select>
          </div>

          <div>
            <label htmlFor="ai-model" className="mb-1 block text-sm font-medium text-slate-700">
              Model
            </label>
            <select
              id="ai-model"
              value={model}
              onChange={(e) => setModel(e.target.value)}
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            >
              {modelsForProvider.map((m) => (
                <option key={m} value={m}>
                  {m}
                </option>
              ))}
            </select>
          </div>

          <div>
            <label htmlFor="ai-key" className="mb-1 block text-sm font-medium text-slate-700">
              API key
            </label>
            <input
              id="ai-key"
              type="password"
              autoComplete="off"
              placeholder={
                provider === "OLLAMA"
                  ? "Optional for Ollama"
                  : provider === "XAI"
                    ? "Get your free API key at console.x.ai"
                    : "Enter API key"
              }
              value={apiKey}
              onChange={(e) => setApiKey(e.target.value)}
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            />
            <p className="mt-1 text-xs text-slate-500">
              Leave blank when updating to keep your existing key.
            </p>
          </div>

          {error && (
            <p className="text-sm text-red-700" role="alert">
              {error}
            </p>
          )}

          {testResult && (
            <p
              className={`text-sm ${testResult.success ? "text-emerald-800" : "text-red-800"}`}
              role="status"
            >
              {testResult.success ? "✅ " : "❌ "}
              {testResult.message}
            </p>
          )}

          <div className="flex flex-wrap gap-2 pt-2">
            <button
              type="submit"
              disabled={saving}
              className="rounded-lg bg-primary px-4 py-2 text-sm font-medium text-white hover:bg-primary-dark disabled:opacity-60"
            >
              {saving ? "Saving…" : "Save"}
            </button>
            <button
              type="button"
              onClick={handleTest}
              disabled={testing}
              className="rounded-lg border border-primary/30 bg-white px-4 py-2 text-sm font-medium text-primary hover:bg-primary-light/30 disabled:opacity-60"
            >
              {testing ? "Testing…" : "Test connection"}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
