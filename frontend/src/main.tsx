// index.js
// wrap the application with AuthProvider
import React from "react";
import ReactDOM from "react-dom/client";
import App from "./app/App";
import { AuthContext, AuthProvider, type AuthContextProps } from "react-oidc-context";
import type { User } from "oidc-client-ts";
import "./styles/index.css";

const cognitoAuthConfig = {
  authority: "https://cognito-idp.eu-west-1.amazonaws.com/eu-west-1_XekCrONe6",
  client_id: import.meta.env.VITE_COGNITO_CLIENT_ID || "caqh884p43pr4gi0610k08k6p",
  redirect_uri: import.meta.env.VITE_COGNITO_REDIRECT_URI || "https://last-plate.amplify.app/auth/callback",
  response_type: "code",
  scope: "phone openid email",
};

/**
 * Chooses how the application is authenticated.
 *
 * LOCAL DEVELOPMENT ONLY: when the Vite dev server runs (import.meta.env.DEV is true) and
 * VITE_DEV_USER_EMAIL is set, Cognito is bypassed. The app is shown as signed in as that email, and
 * api calls send it in the X-Dev-User-Email header to a backend running the 'local' profile.
 *
 * In a production build import.meta.env.DEV is replaced with false at build time, so the whole
 * `if` block below is removed from the bundle. Production always uses the real Cognito AuthProvider.
 */
function renderAuthenticatedApp() {
  if (import.meta.env.DEV) {
    const devUserEmail = (import.meta.env.VITE_DEV_USER_EMAIL as string | undefined)?.trim();
    if (devUserEmail) {
      const unavailable = async () => {
        console.warn("Sign-in and sign-out are disabled while local development authentication is active.");
      };
      const devAuth = {
        isAuthenticated: true,
        isLoading: false,
        user: {
          access_token: "local-dev-token",
          token_type: "Bearer",
          expired: false,
          profile: { sub: `local-dev|${devUserEmail}`, email: devUserEmail },
        } as unknown as User,
        error: undefined,
        signinRedirect: unavailable,
        signoutRedirect: unavailable,
        removeUser: unavailable,
      } as unknown as AuthContextProps;

      console.warn(`LOCAL DEVELOPMENT AUTHENTICATION: acting as ${devUserEmail}. Cognito is bypassed.`);
      return (
        <AuthContext.Provider value={devAuth}>
          <App />
        </AuthContext.Provider>
      );
    }
  }

  return (
    <AuthProvider {...cognitoAuthConfig}>
      <App />
    </AuthProvider>
  );
}

const root = ReactDOM.createRoot(document.getElementById("root")!);

root.render(<React.StrictMode>{renderAuthenticatedApp()}</React.StrictMode>);
