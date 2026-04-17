import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter } from "react-router-dom";
import { beforeEach, describe, expect, it, vi } from "vitest";
import * as client from "../api/client";
import LoginPage from "../pages/LoginPage";

vi.mock("../api/client", () => ({
  login: vi.fn(),
}));

const mockNavigate = vi.fn();
vi.mock("react-router-dom", async (importOriginal) => {
  const actual = await importOriginal();
  return {
    ...actual,
    useNavigate: () => mockNavigate,
  };
});

const mockSetAuth = vi.fn();
vi.mock("../store/authStore", () => ({
  useAuthStore: (selector) =>
    selector({
      setAuth: mockSetAuth,
      token: null,
      user: null,
      logout: vi.fn(),
    }),
}));

function renderLogin() {
  return render(
    <MemoryRouter>
      <LoginPage />
    </MemoryRouter>
  );
}

describe("LoginPage", () => {
  beforeEach(() => {
    vi.mocked(client.login).mockReset();
    mockNavigate.mockReset();
    mockSetAuth.mockReset();
  });

  it("renders the sign-in form", () => {
    renderLogin();
    expect(screen.getByLabelText(/email/i)).toBeInTheDocument();
    expect(screen.getByLabelText(/^password$/i)).toBeInTheDocument();
    expect(screen.getByRole("button", { name: /sign in/i })).toBeInTheDocument();
  });

  it("submits valid credentials, stores auth, and navigates to the dashboard", async () => {
    const user = userEvent.setup();
    vi.mocked(client.login).mockResolvedValue({
      token: "jwt-token",
      email: "u@example.com",
      name: "User One",
    });

    renderLogin();

    await user.type(screen.getByLabelText(/email/i), "u@example.com");
    await user.type(screen.getByLabelText(/^password$/i), "secret12");
    await user.click(screen.getByRole("button", { name: /sign in/i }));

    await waitFor(() => {
      expect(client.login).toHaveBeenCalledWith("u@example.com", "secret12");
    });
    expect(mockSetAuth).toHaveBeenCalledWith("jwt-token", {
      name: "User One",
      email: "u@example.com",
    });
    expect(mockNavigate).toHaveBeenCalledWith("/dashboard", { replace: true });
  });

  it("shows an error message when login fails", async () => {
    const user = userEvent.setup();
    vi.mocked(client.login).mockRejectedValue({
      response: { data: { message: "Invalid credentials" } },
    });

    renderLogin();

    await user.type(screen.getByLabelText(/email/i), "bad@example.com");
    await user.type(screen.getByLabelText(/^password$/i), "wrong");
    await user.click(screen.getByRole("button", { name: /sign in/i }));

    expect(await screen.findByRole("alert")).toHaveTextContent("Invalid credentials");
  });
});
