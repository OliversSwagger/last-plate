import { apiRequest } from "./client";
import type { HealthResponse } from "@/types/api";

export const healthService = {
  check: () => apiRequest<HealthResponse>("/health"),
};
