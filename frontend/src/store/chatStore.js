import { create } from "zustand";

export const useChatStore = create((set) => ({
  currentSession: null,
  messages: [],
  isLoading: false,

  setSession: (session) => set({ currentSession: session }),

  setMessages: (messages) => set({ messages: messages ?? [] }),

  addMessage: (message) =>
    set((state) => ({
      messages: [...state.messages, message],
    })),

  setLoading: (isLoading) => set({ isLoading }),
}));
