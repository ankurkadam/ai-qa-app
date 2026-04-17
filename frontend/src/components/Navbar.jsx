import { useNavigate } from "react-router-dom";
import { useAuthStore } from "../store/authStore";
import { useUiStore } from "../store/uiStore";
import AiConfigPanel from "./AiConfigPanel";

export default function Navbar() {
  const navigate = useNavigate();
  const user = useAuthStore((s) => s.user);
  const logout = useAuthStore((s) => s.logout);
  const settingsOpen = useUiStore((s) => s.settingsOpen);
  const openSettings = useUiStore((s) => s.openSettings);
  const closeSettings = useUiStore((s) => s.closeSettings);

  function handleLogout() {
    logout();
    navigate("/login", { replace: true });
  }

  return (
    <>
      <header className="bg-primary text-white shadow-md">
        <div className="mx-auto flex max-w-6xl items-center justify-between px-4 py-3 sm:px-6">
          <span className="text-lg font-semibold tracking-tight">AI Q&amp;A</span>
          <div className="flex items-center gap-3">
            <span className="text-sm text-white/90 truncate max-w-[140px] sm:max-w-xs">
              {user?.email ?? ""}
            </span>
            <button
              type="button"
              onClick={openSettings}
              className="rounded-lg bg-white/15 px-3 py-1.5 text-sm font-medium hover:bg-white/25 transition-colors"
              title="AI settings"
            >
              ⚙️ Settings
            </button>
            <button
              type="button"
              onClick={handleLogout}
              className="rounded-lg bg-white/15 px-3 py-1.5 text-sm font-medium hover:bg-white/25 transition-colors"
            >
              Logout
            </button>
          </div>
        </div>
      </header>
      {settingsOpen && (
        <AiConfigPanel
          onClose={closeSettings}
          onSaved={() => {
            closeSettings();
          }}
        />
      )}
    </>
  );
}
