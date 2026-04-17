import { forwardRef, useImperativeHandle, useRef } from "react";

const MediaPlayer = forwardRef(function MediaPlayer({ src, fileType }, ref) {
  const innerRef = useRef(null);

  useImperativeHandle(ref, () => ({
    jumpTo(seconds) {
      const el = innerRef.current;
      if (!el || fileType === "PDF") return;
      const t = typeof seconds === "number" ? seconds : Number(seconds);
      if (Number.isNaN(t)) return;
      el.currentTime = Math.max(0, t);
      el.play().catch(() => {});
    },
  }));

  if (fileType === "PDF" || !src) {
    return null;
  }

  const className = "w-full rounded-lg border border-slate-200 bg-black/5 shadow-sm";

  if (fileType === "AUDIO") {
    return <audio ref={innerRef} src={src} controls className={className} preload="metadata" />;
  }

  if (fileType === "VIDEO") {
    return (
      <video ref={innerRef} src={src} controls className={className} preload="metadata" playsInline />
    );
  }

  return null;
});

export default MediaPlayer;
