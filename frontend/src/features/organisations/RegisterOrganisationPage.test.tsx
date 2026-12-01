import { render, screen, fireEvent, waitFor } from "@testing-library/react";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { MemoryRouter } from "react-router-dom";
import { describe, it, expect, vi, beforeEach } from "vitest";
import { RegisterOrganisationPage } from "./RegisterOrganisationPage";
import { organisationService } from "@/services/api/organisationService";

vi.mock("@/services/api/organisationService");
vi.mock("react-router-dom", async () => {
  const actual = await vi.importActual("react-router-dom");
  return { ...actual, useNavigate: () => vi.fn() };
});

function renderPage() {
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return render(
    <QueryClientProvider client={queryClient}>
      <MemoryRouter>
        <RegisterOrganisationPage />
      </MemoryRouter>
    </QueryClientProvider>
  );
}

describe("RegisterOrganisationPage", () => {
  beforeEach(() => {
    vi.mocked(organisationService.register).mockResolvedValue({} as never);
  });

  it("renders the registration form", () => {
    renderPage();
    expect(screen.getByText("Register Your Organisation")).toBeInTheDocument();
    expect(screen.getByLabelText(/Organisation Name/)).toBeInTheDocument();
    expect(screen.getByRole("group", { name: /Platform Role/ })).toBeInTheDocument();
    expect(screen.getByRole("radio", { name: /Service Provider/ })).toBeInTheDocument();
    expect(screen.getByRole("radio", { name: /Service Consumer/ })).toBeInTheDocument();
  });

  it("shows validation errors when required fields are empty", async () => {
    renderPage();
    fireEvent.click(screen.getByRole("button", { name: /Register Organisation/ }));
    await waitFor(() => {
      expect(screen.getByText("Organisation name is required")).toBeInTheDocument();
      expect(screen.getByText("Contact email is required")).toBeInTheDocument();
    });
  });

  it("allows selecting Service Consumer role", () => {
    renderPage();
    const consumerRadio = screen.getByLabelText(/receive food/i);
    fireEvent.click(consumerRadio);
    expect(consumerRadio).toBeChecked();
  });
});
