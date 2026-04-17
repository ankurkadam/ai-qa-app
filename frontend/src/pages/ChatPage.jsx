import { useEffect, useRef, useState } from "react";
import { Link, useParams } from "react-router-dom";
import {
  createChatSession,
  getFiles,
  getMessages,
  getUploadsUrl,
  sendMessage,
} from "../api/client";
import ChatPanel from "../components/ChatPanel";
import MediaPlayer from "../components/MediaPlayer";
import Navbar from "../components/Navbar";
import SummaryCard from "../components/SummaryCard";
import TranscriptPanel from "../components/TranscriptPanel";
import { useChatStore } from "../store/chatStore";

export default function ChatPage() {
  const { id: fileId } = useParams();
  const mediaRef = useRef(null);

  const currentSession = useChatStore((s) => s.currentSession);
  const messages = useChatStore((s) => s.messages);
  const isLoading = useChatStore((s) => s.isLoading);
  const setSession = useChatStore((s) => s.setSession);
  const setMessages = useChatStore((s) => s.setMessages);
  const setLoading = useChatStore((s) => s.setLoading);

  const [file, setFile] = useState(null);
  const [booting, setBooting] = useState(true);
  const [notFound, setNotFound] = useState(false);
  const [bootError, setBootError] = useState("");

  useEffect(() => {
    let cancelled = false;
    (async () => {
      setBooting(true);
      setNotFound(false);
      setBootError("");
      setSession(null);
      setMessages([]);
      try {
        const { files } = await getFiles();
        const f = files.find((x) => String(x.id) === String(fileId));
        if (!f) {
          if (!cancelled) setNotFound(true);
          return;
        }
        if (cancelled) return;
        setFile(f);
        const session = await createChatSession(f.id, f.fileName);
        if (cancelled) return;
        setSession(session);
        const msgs = await getMessages(session.id);
        if (cancelled) return;
        setMessages(msgs);
      } catch (e) {
        if (!cancelled) {
          setBootError(e.response?.data?.message || e.message || "Failed to start chat.");
        }
      } finally {
        if (!cancelled) setBooting(false);
      }
    })();
    return () => {
      cancelled = true;
    };
  }, [fileId, setSession, setMessages]);

  async function handleSend(content) {
    const sessionId = currentSession?.id;
    if (!sessionId) return;
    setLoading(true);
    try {
      await sendMessage(sessionId, content);
      const list = await getMessages(sessionId);
      setMessages(list);
    } catch (e) {
      window.alert(e.response?.data?.message || e.message || "Send failed.");
    } finally {
      setLoading(false);
    }
  }

  function handleTimestamp(seconds) {
    mediaRef.current?.jumpTo?.(seconds);
  }

  const mediaSrc =
    file && file.fileType !== "PDF" && file.storagePath
      ? getUploadsUrl(file.storagePath)
      : "";

  if (booting) {
    return (
      <div className="min-h-screen bg-primary-light/20">
        <Navbar />
        <div className="flex justify-center py-24">
          <div
            className="h-12 w-12 animate-spin rounded-full border-4 border-primary/30 border-t-primary"
            aria-hidden
          />
        </div>
      </div>
    );
  }

  if (notFound) {
    return (
      <div className="min-h-screen bg-primary-light/20">
        <Navbar />
        <div className="mx-auto max-w-lg p-8 text-center">
          <p className="text-slate-700">File not found.</p>
          <Link to="/dashboard" className="mt-4 inline-block font-medium text-primary underline">
            Back to dashboard
          </Link>
        </div>
      </div>
    );
  }

  if (bootError) {
    return (
      <div className="min-h-screen bg-primary-light/20">
        <Navbar />
        <div className="mx-auto max-w-lg p-8 text-center">
          <p className="text-red-700">{bootError}</p>
          <Link to="/dashboard" className="mt-4 inline-block font-medium text-primary underline">
            Back to dashboard
          </Link>
        </div>
      </div>
    );
  }

  return (
    <div className="flex min-h-screen flex-col bg-primary-light/20">
      <Navbar />
      <div className="flex items-center gap-4 border-b border-primary/15 bg-white px-4 py-3">
        <Link to="/dashboard" className="text-sm font-medium text-primary hover:text-primary-dark">
          ← Back
        </Link>
        <span className="truncate font-semibold text-slate-800">{file?.fileName}</span>
      </div>

      <div className="mx-auto flex w-full max-w-7xl flex-1 flex-col gap-4 px-4 py-4 lg:flex-row">
        <aside className="w-full space-y-4 lg:w-1/3 lg:min-w-[280px]">
          <div className="rounded-xl border border-slate-200 bg-white p-4 text-sm text-slate-600">
            <p className="font-medium text-slate-800">File</p>
            <p className="mt-1 truncate" title={file?.fileName}>
              {file?.fileName}
            </p>
            <p className="mt-2">
              <span className="text-slate-500">Type:</span> {file?.fileType}
            </p>
            <p>
              <span className="text-slate-500">Status:</span> {file?.status}
            </p>
          </div>
          <SummaryCard fileId={file.id} fileName={file.fileName} />
          <TranscriptPanel
            fileId={file.id}
            fileType={file.fileType}
            onTimestamp={handleTimestamp}
          />
        </aside>

        <div className="flex w-full min-w-0 flex-1 flex-col gap-4 lg:w-2/3">
          {file?.fileType !== "PDF" && mediaSrc ? (
            <MediaPlayer ref={mediaRef} src={mediaSrc} fileType={file.fileType} />
          ) : null}
          <ChatPanel
            messages={messages}
            loading={isLoading}
            onSend={handleSend}
            onTimestamp={handleTimestamp}
            emptyHint="Ask a question about this file"
          />
        </div>
      </div>
    </div>
  );
}
