// index.js
// wrap the application with AuthProvider
import React from "react";
import ReactDOM from "react-dom/client";
import App from "./app/App";
import { AuthProvider } from "react-oidc-context";
import "./styles/index.css";

const cognitoAuthConfig = {
  authority: "https://cognito-idp.eu-west-1.amazonaws.com/eu-west-1_XekCrONe6",
  client_id: import.meta.env.VITE_COGNITO_CLIENT_ID || "caqh884p43pr4gi0610k08k6p",
  redirect_uri: import.meta.env.VITE_COGNITO_REDIRECT_URI || "http://localhost:5173/auth/callback",
  response_type: "code",
  scope: "phone openid email",
};

const root = ReactDOM.createRoot(document.getElementById("root")!);

root.render(
  <React.StrictMode>
    <AuthProvider {...cognitoAuthConfig}>
      <App />
    </AuthProvider>
  </React.StrictMode>
);
