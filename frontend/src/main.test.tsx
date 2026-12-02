import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { useContext } from "react";

vi.mock("react-oidc-context", async () => {
  const actual = await vi.importActual<typeof import("react-oidc-context")>("react-oidc-context");
  return {
    ...actual,
    // Stand-in for the real Cognito provider so no network or OIDC setup is needed.
    AuthProvider: ({ children }: { children: React.ReactNode }) => (
      <div data-testid="real-auth-provider">{children}</div>
    ),
  };
});

vi.mock("./app/App", async () => {
  const oidc = await vi.importActual<typeof import("react-oidc-context")>("react-oidc-context");
  return {
    default: function Probe() {
      const auth = useContext(oidc.AuthContext);
      return <div data-testid="probe">{auth?.isAuthenticated ? "authenticated" : "anonymous"}</div>;
    },
  };
});

async function renderMain(): Promise<HTMLElement> {
  document.body.innerHTML = '<div id="root"></div>';
  vi.resetModules();
  await import("./main");
  // React 18 createRoot renders asynchronously.
  await vi.waitFor(() => {
    expect(document.querySelector('[data-testid="probe"]')).not.toBeNull();
  });
  return document.body;
}

describe("main.tsx authentication wiring", () => {
  beforeEach(() => {
    vi.spyOn(console, "warn").mockImplementation(() => undefined);
  });

  afterEach(() => {
    vi.unstubAllEnvs();
    vi.restoreAllMocks();
    document.body.innerHTML = "";
  });

  it("bypasses Cognito when DEV is true and VITE_DEV_USER_EMAIL is set", async () => {
    vi.stubEnv("DEV", true);
    vi.stubEnv("VITE_DEV_USER_EMAIL", "dev@example.com");

    const body = await renderMain();

    expect(body.querySelector('[data-testid="probe"]')?.textContent).toBe("authenticated");
    expect(body.querySelector('[data-testid="real-auth-provider"]')).toBeNull();
  });

  it("uses the real provider when DEV is true but no email is configured", async () => {
    vi.stubEnv("DEV", true);
    vi.stubEnv("VITE_DEV_USER_EMAIL", "");

    const body = await renderMain();

    expect(body.querySelector('[data-testid="real-auth-provider"]')).not.toBeNull();
    expect(body.querySelector('[data-testid="probe"]')?.textContent).toBe("anonymous");
  });

  it("uses the real provider when DEV is false even if the email is set", async () => {
    vi.stubEnv("DEV", false);
    vi.stubEnv("VITE_DEV_USER_EMAIL", "dev@example.com");

    const body = await renderMain();

    expect(body.querySelector('[data-testid="real-auth-provider"]')).not.toBeNull();
    expect(body.querySelector('[data-testid="probe"]')?.textContent).toBe("anonymous");
  });
});
