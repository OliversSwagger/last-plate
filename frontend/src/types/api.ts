/**
 * Shared API type definitions.
 * These types mirror the backend DTOs and are used throughout the frontend.
 */

export interface HealthResponse {
  status: string;
  application: string;
  version: string;
  timestamp: string;
}

export interface ErrorResponse {
  errorCode: string;
  message: string;
  timestamp: string;
  path: string;
}
