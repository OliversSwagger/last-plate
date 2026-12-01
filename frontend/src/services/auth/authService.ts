/**
 * Token accessor used by the API client.
 *
 * react-oidc-context manages the full OIDC flow and token storage.
 * Components set the current access token here after auth state changes
 * so the non-hook API client can attach it to requests.
 *
 * The token is set by AppTokenSync (rendered inside AuthProvider).
 */

let _accessToken: string | null = null;

export const tokenStore = {
  set(token: string | null) {
    _accessToken = token;
  },
  get(): string | null {
    return _accessToken;
  },
};
