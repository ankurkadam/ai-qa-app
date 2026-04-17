import { useCallback, useEffect, useState } from "react";
import { getAiConfig, getFiles } from "../api/client";
import FileCard from "../components/FileCard";
import FileUploader from "../components/FileUploader";
import Navbar from "../components/Navbar";
import { useFileStore } from "../store/fileStore";
import { useUiStore } from "../store/uiStore";

function getErrorMessage(err) {
  const msg = err.response?.data?.message;
  if (typeof msg === "string") return msg;
  if (Array.isArray(msg)) return msg.join("; ");
  return err.message || "Could not load files.";
}

export default function DashboardPage() {
  const files = useFileStore((s) => s.files);
  const setFiles = useFileStore((s) => s.setFiles);
  const addFile = useFileStore((s) => s.addFile);
  const removeFile = useFileStore((s) => s.removeFile);

  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState("");
  const [aiConfigured, setAiConfigured] = useState(true);
  const openSettings = useUiStore((s) => s.openSettings);
  const settingsOpen = useUiStore((s) => s.settingsOpen);

  const loadFiles = useCallback(async () => {
    setLoadError("");
    try {
      const data = await getFiles();
      setFiles(data.files ?? []);
    } catch (err) {
      setLoadError(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [setFiles]);

  useEffect(() => {
    loadFiles();
  }, [loadFiles]);

  useEffect(() => {
    let cancelled = false;
    (async () => {
      try {
        await getAiConfig();
        if (!cancelled) setAiConfigured(true);
      } catch (e) {
        if (e.response?.status === 404) {
          if (!cancelled) setAiConfigured(false);
        } else if (!cancelled) {
          setAiConfigured(true);
        }
      }
    })();
    return () => {
      cancelled = true;
    };
  }, [settingsOpen]);

  function handleUploaded(uploaded) {
    addFile(uploaded);
    loadFiles();
  }

  function handleDeleted(fileId) {
    removeFile(fileId);
  }

  return (
    <div className="min-h-screen bg-primary-light/30">
      <Navbar />
      <main className="mx-auto max-w-6xl px-4 py-8 sm:px-6">
        <h1 className="mb-6 text-2xl font-semibold text-primary-dark">Dashboard</h1>

        {!aiConfigured && (
          <div className="mb-6 rounded-xl border border-amber-300 bg-amber-50 px-4 py-3 text-amber-950 shadow-sm">
            <p className="text-sm font-medium">
              ⚙️ Configure your AI provider to start chatting →{" "}
              <button
                type="button"
                onClick={openSettings}
                className="font-semibold text-primary underline decoration-primary/50 hover:text-primary-dark"
              >
                Settings
              </button>
            </p>
          </div>
        )}

        <FileUploader onUploaded={handleUploaded} />

        <section className="mt-10">
          <h2 className="mb-4 text-lg font-semibold text-slate-800">Your files</h2>

          {loading && (
            <div className="flex justify-center py-16" aria-busy="true" aria-label="Loading files">
              <div className="h-10 w-10 animate-spin rounded-full border-4 border-primary/30 border-t-primary" />
            </div>
          )}

          {!loading && loadError && (
            <p className="rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-800">
              {loadError}
            </p>
          )}

          {!loading && !loadError && files.length === 0 && (
            <p className="rounded-xl border border-dashed border-primary/30 bg-white/80 px-6 py-12 text-center text-slate-600">
              No files uploaded yet
            </p>
          )}

          {!loading && !loadError && files.length > 0 && (
            <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
              {files.map((file) => (
                <FileCard key={file.id} file={file} onDeleted={handleDeleted} />
              ))}
            </div>
          )}
        </section>
      </main>
    </div>
  );
}
