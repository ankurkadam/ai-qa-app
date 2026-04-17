import axios from "axios";

const api = axios.create({
  baseURL: import.meta.env.VITE_API_URL,
  headers: {
    "Content-Type": "application/json",
  },
});

api.interceptors.request.use((config) => {
  const token = localStorage.getItem("token");
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401) {
      localStorage.removeItem("token");
      localStorage.removeItem("user");
      window.location.href = "/login";
    }
    return Promise.reject(error);
  }
);

/**
 * @returns {Promise<{ token: string, email: string, name: string }>}
 */
export async function login(email, password) {
  const { data } = await api.post("/auth/login", { email, password });
  return data;
}

/**
 * @returns {Promise<{ token: string, email: string, name: string }>}
 */
export async function register(name, email, password) {
  const { data } = await api.post("/auth/register", { name, email, password });
  return data;
}

/**
 * @param {File} file
 * @param {(percent: number) => void} [onProgress]
 */
export async function uploadFile(file, onProgress) {
  const formData = new FormData();
  formData.append("file", file);
  const { data } = await api.post("/files/upload", formData, {
    onUploadProgress: (e) => {
      if (e.total && typeof onProgress === "function") {
        onProgress(Math.round((e.loaded * 100) / e.total));
      }
    },
    transformRequest: (data, headers) => {
      if (data instanceof FormData) {
        delete headers["Content-Type"];
      }
      return data;
    },
  });
  return data;
}

/** @returns {Promise<{ files: object[] }>} */
export async function getFiles() {
  const { data } = await api.get("/files");
  return data;
}

export async function deleteFile(fileId) {
  await api.delete(`/files/${fileId}`);
}

/**
 * @returns {Promise<{ fileId: string, fileName: string, summary: string, createdAt: string }>}
 */
export async function getSummary(fileId) {
  const { data } = await api.get(`/files/${fileId}/summary`);
  return data;
}

/** Public URL for uploaded binary (served at /uploads/** on the backend). */
export function getUploadsUrl(storagePath) {
  if (!storagePath) return "";
  const fromEnv = (import.meta.env.VITE_FILE_ORIGIN || "").replace(/\/$/, "");
  let base = fromEnv;
  if (!base) {
    const apiUrl = import.meta.env.VITE_API_URL || "";
    if (apiUrl.startsWith("/") && typeof window !== "undefined") {
      base = window.location.origin;
    } else {
      base = apiUrl.replace(/\/api\/?$/, "") || "http://localhost:8080";
    }
  }
  const path = storagePath
    .split("/")
    .filter(Boolean)
    .map(encodeURIComponent)
    .join("/");
  return `${base}/uploads/${path}`;
}

export async function createChatSession(fileId, title) {
  const { data } = await api.post("/chat/sessions", { fileId, title });
  return data;
}

export async function sendMessage(sessionId, content) {
  const { data } = await api.post(`/chat/sessions/${sessionId}/messages`, { content });
  return data;
}

export async function getMessages(sessionId) {
  const { data } = await api.get(`/chat/sessions/${sessionId}/messages`);
  return data;
}

export async function getTranscript(fileId) {
  const { data } = await api.get(`/files/${fileId}/transcript`);
  return data;
}

/** @returns {Promise<{ id: string, provider: string, model: string, apiKeyMasked: string, updatedAt: string }>} */
export async function getAiConfig() {
  const { data } = await api.get("/ai-config");
  return data;
}

export async function saveAiConfig(provider, model, apiKey) {
  const { data } = await api.post("/ai-config", {
    provider,
    model,
    apiKey: apiKey ?? "",
  });
  return data;
}

/** @returns {Promise<{ message: string, success: boolean }>} */
export async function testAiConnection() {
  const { data } = await api.post("/ai-config/test");
  return data;
}

export default api;
