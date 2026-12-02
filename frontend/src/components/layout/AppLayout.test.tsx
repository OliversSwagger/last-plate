import { render, screen } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { describe, it, expect, vi } from "vitest";
import { AppLayout } from "./AppLayout";

// The navigation needs the sign-in context, which is irrelevant here
vi.mock("./Navigation", () => ({ Navigation: () => <nav>Navigation</nav> }));

describe("AppLayout", () => {
  it("shows the Amazon Location data-source notice in the footer on every page", () => {
    render(
      <MemoryRouter>
        <AppLayout />
      </MemoryRouter>
    );

    const footer = screen.getByRole("contentinfo");
    expect(footer).toHaveTextContent("Address search uses Amazon Location Service");
    expect(screen.getByRole("link", { name: /Data sources and attribution/ })).toHaveAttribute(
      "href",
      "https://docs.aws.amazon.com/location/latest/developerguide/data-attribution.html"
    );
  });

  it("keeps the navigation and the main content area", () => {
    render(
      <MemoryRouter>
        <AppLayout />
      </MemoryRouter>
    );

    expect(screen.getByText("Navigation")).toBeInTheDocument();
    expect(screen.getByRole("main")).toBeInTheDocument();
  });
});
