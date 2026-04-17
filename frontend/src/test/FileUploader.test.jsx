import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, describe, expect, it, vi } from "vitest";
import * as client from "../api/client";
import FileUploader from "../components/FileUploader";

vi.mock("../api/client", () => ({
  uploadFile: vi.fn(),
}));

describe("FileUploader", () => {
  beforeEach(() => {
    vi.mocked(client.uploadFile).mockReset();
  });

  it("renders the dropzone", () => {
    render(<FileUploader />);
    expect(screen.getByText(/drag & drop a pdf, audio, or video file here/i)).toBeInTheDocument();
  });

  it("calls upload when a file is selected", async () => {
    const user = userEvent.setup();
    vi.mocked(client.uploadFile).mockResolvedValue({ id: "f1", fileName: "doc.pdf" });

    render(<FileUploader />);

    const input = document.querySelector('input[type="file"]');
    expect(input).toBeTruthy();

    const file = new File(["%PDF-1.4"], "doc.pdf", { type: "application/pdf" });
    await user.upload(input, file);

    await waitFor(() => {
      expect(client.uploadFile).toHaveBeenCalledTimes(1);
    });
    expect(client.uploadFile).toHaveBeenCalledWith(file, expect.any(Function));
  });

  it("shows the progress bar while uploading", async () => {
    const user = userEvent.setup();
    let resolveUpload;
    vi.mocked(client.uploadFile).mockImplementation(
      () =>
        new Promise((resolve) => {
          resolveUpload = resolve;
        })
    );

    render(<FileUploader />);

    const input = document.querySelector('input[type="file"]');
    const file = new File(["x"], "doc.pdf", { type: "application/pdf" });
    await user.upload(input, file);

    expect(await screen.findByText(/uploading/i)).toBeInTheDocument();
    expect(screen.getByText(/0%/)).toBeInTheDocument();

    resolveUpload({ id: "f1" });

    await waitFor(() => {
      expect(screen.queryByText(/uploading/i)).not.toBeInTheDocument();
    });
  });
});
