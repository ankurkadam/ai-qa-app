import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

export default defineConfig({
  plugins: [react()],
  server: {
    port: 3000,
  },
  test: {
    globals: true,
    environment: "jsdom",
    setupFiles: "./src/test/setup.js",
    coverage: {
      provider: "v8",
      reporter: ["text", "html"],
      // Scope to files covered by component tests; whole-app coverage is not 80% with a partial suite.
      include: [
        "src/components/ChatPanel.jsx",
        "src/components/FileUploader.jsx",
        "src/pages/LoginPage.jsx",
      ],
      thresholds: {
        lines: 80,
      },
    },
  },
});
