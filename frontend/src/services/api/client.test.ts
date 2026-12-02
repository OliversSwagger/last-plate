import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { apiRequest } from "./client";

const HEADER = "X-Dev-User-Email";

function sentHeaders(fetchMock: ReturnType<typeof vi.fn>): Record<string, string> {
  const init = fetchMock.mock.calls[0][1] as RequestInit;
  return init.headers as Record<string, string>;
}

describe("apiRequest local development header", () => {
  let fetchMock: ReturnType<typeof vi.fn>;

  beforeEach(() => {
    fetchMock = vi.fn().mockResolvedValue(
      new Response(JSON.stringify({ ok: true }), {
        status: 200,
        headers: { "Content-Type": "application/json" },
      })
    );
    vi.stubGlobal("fetch", fetchMock);
  });

  afterEach(() => {
    vi.unstubAllEnvs();
    vi.unstubAllGlobals();
  });

  it("sends the header when DEV is true and VITE_DEV_USER_EMAIL is set", async () => {
    vi.stubEnv("DEV", true);
    vi.stubEnv("VITE_DEV_USER_EMAIL", "dev@example.com");

    await apiRequest("/organisations/me");

    expect(sentHeaders(fetchMock)[HEADER]).toBe("dev@example.com");
  });

  it("trims the configured email", async () => {
    vi.stubEnv("DEV", true);
    vi.stubEnv("VITE_DEV_USER_EMAIL", "  dev@example.com  ");

    await apiRequest("/organisations/me");

    expect(sentHeaders(fetchMock)[HEADER]).toBe("dev@example.com");
  });

  it("does not send the header when VITE_DEV_USER_EMAIL is blank", async () => {
    vi.stubEnv("DEV", true);
    vi.stubEnv("VITE_DEV_USER_EMAIL", "   ");

    await apiRequest("/organisations/me");

    expect(HEADER in sentHeaders(fetchMock)).toBe(false);
  });

  it("does not send the header when DEV is false even if the variable is set", async () => {
    vi.stubEnv("DEV", false);
    vi.stubEnv("VITE_DEV_USER_EMAIL", "dev@example.com");

    await apiRequest("/organisations/me");

    expect(HEADER in sentHeaders(fetchMock)).toBe(false);
  });
});
