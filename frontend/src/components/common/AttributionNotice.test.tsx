import { render, screen } from "@testing-library/react";
import { describe, it, expect } from "vitest";
import { AttributionNotice, LOCATION_ATTRIBUTION_URL } from "./AttributionNotice";

describe("AttributionNotice", () => {
  it("names Amazon Location Service and links to the AWS data-attribution page", () => {
    render(<AttributionNotice />);

    expect(screen.getByText(/Address search uses Amazon Location Service/)).toBeInTheDocument();
    const link = screen.getByRole("link", { name: /Data sources and attribution/ });
    expect(link).toHaveAttribute("href", LOCATION_ATTRIBUTION_URL);
    expect(LOCATION_ATTRIBUTION_URL).toBe(
      "https://docs.aws.amazon.com/location/latest/developerguide/data-attribution.html"
    );
  });

  it("opens the link safely in a new tab", () => {
    render(<AttributionNotice />);

    const link = screen.getByRole("link", { name: /Data sources and attribution/ });
    expect(link).toHaveAttribute("target", "_blank");
    expect(link).toHaveAttribute("rel", expect.stringContaining("noopener"));
  });
});
