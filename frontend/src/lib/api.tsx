
import { getAccessToken } from "./auth";

// Cambiá esta constante según el entorno.
const API_ROOT = "http://localhost:8080/api/";

export async function apiFetch(
  path: string,
  options: RequestInit = {}
): Promise<Response> {
  const token = getAccessToken();

  const response = await fetch(`${API_ROOT}${path}`, {
    ...options,
    headers: {
      Accept: "application/json",
      ...options.headers,
      ...(token && { Authorization: `Bearer ${token}` }),
    },
  });

  return response;
}

// Métodos de uso común
export const api = {
  get: (path: string) => apiFetch(path),

  post: (path: string, body: unknown) =>
    apiFetch(path, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(body),
    }),

  put: (path: string, body: unknown) =>
    apiFetch(path, {
      method: "PUT",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(body),
    }),

  patch: (path: string, body: unknown) =>
    apiFetch(path, {
      method: "PATCH",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(body),
    }),

  delete: (path: string) =>
    apiFetch(path, { method: "DELETE" }),
};
