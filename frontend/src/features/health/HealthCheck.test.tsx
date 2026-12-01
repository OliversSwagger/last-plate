import { render, screen, waitFor } from "@testing-library/react";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { describe, it, expect, vi } from "vitest";
import { HealthCheck } from "./HealthCheck";
import { healthService } from "@/services/api/healthService";

vi.mock("@/services/api/healthService");

function renderWithQuery(ui: React.ReactElement) {
  const queryClient = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  });
  return render(
    <QueryClientProvider client={queryClient}>{ui}</QueryClientProvider>
  );
}

describe("HealthCheck", () => {
  it("displays health data when the API call succeeds", async () => {
    vi.mocked(healthService.check).mockResolvedValue({
      status: "UP",
      application: "Last Plate API",
      version: "1.0.0-SNAPSHOT",
      timestamp: "2026-11-26T12:00:00Z",
    });

    renderWithQuery(<HealthCheck />);

    await waitFor(() => {
      expect(screen.getByText("UP")).toBeInTheDocument();
      expect(screen.getByText("Last Plate API")).toBeInTheDocument();
      expect(screen.getByText("1.0.0-SNAPSHOT")).toBeInTheDocument();
    });
  });

  it("displays an error message when the API call fails", async () => {
    vi.mocked(healthService.check).mockRejectedValue(
      new Error("Failed to fetch")
    );

    renderWithQuery(<HealthCheck />);

    await waitFor(() => {
      expect(screen.getByText("Backend Unreachable")).toBeInTheDocument();
      expect(screen.getByText("Failed to fetch")).toBeInTheDocument();
    });
  });

  it("displays a loading state while the request is in flight", () => {
    vi.mocked(healthService.check).mockReturnValue(new Promise(() => {}));

    renderWithQuery(<HealthCheck />);

    expect(screen.getByText("Checking backend status…")).toBeInTheDocument();
  });
});
