import { useCallback, useState } from "react";
import { useDropzone } from "react-dropzone";
import { uploadFile } from "../api/client";

function getErrorMessage(err) {
  const msg = err.response?.data?.message;
  if (typeof msg === "string") return msg;
  if (Array.isArray(msg)) return msg.join("; ");
  return err.message || "Upload failed.";
}

export default function FileUploader({ onUploaded }) {
  const [progress, setProgress] = useState(null);
  const [success, setSuccess] = useState("");
  const [error, setError] = useState("");
  const [uploading, setUploading] = useState(false);

  const onDrop = useCallback(
    async (acceptedFiles) => {
      const file = acceptedFiles[0];
      if (!file) return;
      setError("");
      setSuccess("");
      setProgress(0);
      setUploading(true);
      try {
        const data = await uploadFile(file, (pct) => setProgress(pct));
        setProgress(100);
        setSuccess("File uploaded successfully.");
        if (typeof onUploaded === "function") {
          onUploaded(data);
        }
      } catch (err) {
        setError(getErrorMessage(err));
        setProgress(null);
      } finally {
        setUploading(false);
        setTimeout(() => setProgress(null), 800);
      }
    },
    [onUploaded]
  );

  const { getRootProps, getInputProps, isDragActive } = useDropzone({
    onDrop,
    accept: {
      "application/pdf": [".pdf"],
      "audio/*": [],
      "video/*": [],
    },
    maxFiles: 1,
    disabled: uploading,
  });

  return (
    <div className="rounded-xl border border-primary/20 bg-white p-6 shadow-sm">
      <h2 className="text-lg font-semibold text-primary-dark mb-3">Upload a file</h2>
      <div
        {...getRootProps()}
        className={`
          flex cursor-pointer flex-col items-center justify-center rounded-lg border-2 border-dashed px-6 py-10 transition-colors
          ${
            isDragActive
              ? "border-primary bg-primary-light/50"
              : "border-primary/40 bg-primary-light/20 hover:border-primary/60 hover:bg-primary-light/30"
          }
          ${uploading ? "pointer-events-none opacity-70" : ""}
        `}
      >
        <input {...getInputProps()} />
        <svg
          className="mb-3 h-12 w-12 text-primary"
          fill="none"
          stroke="currentColor"
          viewBox="0 0 24 24"
          aria-hidden
        >
          <path
            strokeLinecap="round"
            strokeLinejoin="round"
            strokeWidth={1.5}
            d="M7 16a4 4 0 01-.88-7.903A5 5 0 1115.9 6L16 6a5 5 0 011 9.9M15 13l-3-3m0 0l-3 3m3-3v12"
          />
        </svg>
        <p className="text-center text-sm font-medium text-slate-700">
          {isDragActive ? "Drop the file here…" : "Drag & drop a PDF, audio, or video file here"}
        </p>
        <p className="mt-1 text-center text-xs text-slate-500">or click to browse</p>
      </div>

      {uploading && progress != null && (
        <div className="mt-4">
          <div className="mb-1 flex justify-between text-xs text-slate-600">
            <span>Uploading…</span>
            <span>{progress}%</span>
          </div>
          <div className="h-2 w-full overflow-hidden rounded-full bg-slate-200">
            <div
              className="h-full rounded-full bg-primary transition-all duration-150"
              style={{ width: `${progress}%` }}
            />
          </div>
        </div>
      )}

      {success && (
        <p className="mt-3 text-sm font-medium text-emerald-700" role="status">
          {success}
        </p>
      )}
      {error && (
        <p className="mt-3 text-sm text-red-700" role="alert">
          {error}
        </p>
      )}
    </div>
  );
}
