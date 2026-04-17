import { useNavigate } from "react-router-dom";
import { deleteFile } from "../api/client";

function formatBytes(bytes) {
  if (bytes == null || bytes === undefined) return "—";
  const n = Number(bytes);
  if (n === 0) return "0 B";
  const k = 1024;
  const sizes = ["B", "KB", "MB", "GB"];
  const i = Math.floor(Math.log(n) / Math.log(k));
  return `${parseFloat((n / Math.pow(k, i)).toFixed(1))} ${sizes[i]}`;
}

function formatDate(iso) {
  if (!iso) return "—";
  try {
    return new Date(iso).toLocaleString(undefined, {
      dateStyle: "medium",
      timeStyle: "short",
    });
  } catch {
    return iso;
  }
}

const typeStyles = {
  PDF: "bg-blue-100 text-blue-800 border-blue-200",
  AUDIO: "bg-emerald-100 text-emerald-800 border-emerald-200",
  VIDEO: "bg-purple-100 text-purple-800 border-purple-200",
};

const statusStyles = {
  READY: "bg-emerald-100 text-emerald-800 border-emerald-200",
  PROCESSING: "bg-amber-100 text-amber-900 border-amber-200",
  FAILED: "bg-red-100 text-red-800 border-red-200",
};

export default function FileCard({ file, onDeleted }) {
  const navigate = useNavigate();
  const typeBadge = typeStyles[file.fileType] ?? "bg-slate-100 text-slate-800 border-slate-200";
  const statusBadge = statusStyles[file.status] ?? "bg-slate-100 text-slate-700 border-slate-200";

  async function handleDelete() {
    if (!window.confirm(`Delete “${file.fileName}”? This cannot be undone.`)) {
      return;
    }
    try {
      await deleteFile(file.id);
      if (typeof onDeleted === "function") {
        onDeleted(file.id);
      }
    } catch {
      window.alert("Could not delete file. Please try again.");
    }
  }

  return (
    <article className="group rounded-xl border border-slate-200 bg-white p-5 shadow-sm transition-shadow hover:shadow-md">
      <div className="flex flex-wrap items-start justify-between gap-2">
        <h3 className="font-medium text-slate-900 line-clamp-2 pr-2" title={file.fileName}>
          {file.fileName}
        </h3>
        <div className="flex flex-wrap gap-2">
          <span
            className={`inline-flex rounded-full border px-2 py-0.5 text-xs font-semibold uppercase ${typeBadge}`}
          >
            {file.fileType}
          </span>
          <span
            className={`inline-flex rounded-full border px-2 py-0.5 text-xs font-semibold uppercase ${statusBadge}`}
          >
            {file.status}
          </span>
        </div>
      </div>
      <dl className="mt-3 grid gap-1 text-sm text-slate-600">
        <div className="flex justify-between gap-4">
          <dt className="text-slate-500">Size</dt>
          <dd>{formatBytes(file.fileSize)}</dd>
        </div>
        <div className="flex justify-between gap-4">
          <dt className="text-slate-500">Uploaded</dt>
          <dd>{formatDate(file.createdAt)}</dd>
        </div>
      </dl>
      <div className="mt-4 flex flex-wrap gap-2">
        <button
          type="button"
          onClick={() => navigate(`/files/${file.id}/chat`)}
          className="rounded-lg bg-primary px-3 py-1.5 text-sm font-medium text-white hover:bg-primary-dark transition-colors"
        >
          Chat
        </button>
        <button
          type="button"
          onClick={handleDelete}
          className="rounded-lg border border-red-200 bg-white px-3 py-1.5 text-sm font-medium text-red-700 hover:bg-red-50 transition-colors"
        >
          Delete
        </button>
      </div>
    </article>
  );
}
