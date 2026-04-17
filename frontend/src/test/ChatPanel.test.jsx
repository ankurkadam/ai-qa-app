import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import ChatPanel from "../components/ChatPanel";

describe("ChatPanel", () => {
  const messages = [
    { id: "m1", role: "USER", content: "Hello from user" },
    {
      id: "m2",
      role: "ASSISTANT",
      content: "Assistant reply",
      timestamps: [{ start: 1.2, end: 3.4 }],
    },
  ];

  it("renders USER message on the right and ASSISTANT on the left", () => {
    render(
      <ChatPanel
        messages={messages}
        loading={false}
        onSend={vi.fn()}
        emptyHint="empty"
      />
    );

    const userBubble = screen.getByText("Hello from user");
    expect(userBubble.closest("div.flex")?.className).toMatch(/justify-end/);

    const assistantBubble = screen.getByText("Assistant reply");
    expect(assistantBubble.closest("div.flex")?.className).toMatch(/justify-start/);
  });

  it("shows timestamp jump links for assistant messages", () => {
    render(
      <ChatPanel messages={messages} loading={false} onSend={vi.fn()} emptyHint="empty" />
    );

    expect(
      screen.getByRole("button", { name: /play 1\.2s.*3\.4s/i })
    ).toBeInTheDocument();
  });

  it("calls onSend when the user types and presses Enter", async () => {
    const user = userEvent.setup();
    const onSend = vi.fn().mockResolvedValue(undefined);

    render(
      <ChatPanel messages={[]} loading={false} onSend={onSend} emptyHint="Ask something" />
    );

    const box = screen.getByPlaceholderText(/ask a question/i);
    await user.click(box);
    await user.keyboard("Hello bot");
    await user.keyboard("{Enter}");

    expect(onSend).toHaveBeenCalledTimes(1);
    expect(onSend).toHaveBeenCalledWith("Hello bot");
  });
});
