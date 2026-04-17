import { create } from "zustand";

export const useFileStore = create((set) => ({
  files: [],
  selectedFile: null,

  setFiles: (files) => set({ files: files ?? [] }),

  addFile: (file) =>
    set((state) => ({
      files: [...state.files, file],
    })),

  removeFile: (fileId) =>
    set((state) => ({
      files: state.files.filter((f) => f.id !== fileId),
      selectedFile:
        state.selectedFile?.id === fileId ? null : state.selectedFile,
    })),

  setSelectedFile: (file) => set({ selectedFile: file }),
}));
