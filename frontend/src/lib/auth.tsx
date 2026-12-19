
export function saveTokens(
  accessToken: string,
  refreshToken: string,
  rememberMe: boolean
) {
  // Evitamos que queden tokens anteriores en el otro storage.
  localStorage.removeItem("accessToken");
  localStorage.removeItem("refreshToken");
  sessionStorage.removeItem("accessToken");
  sessionStorage.removeItem("refreshToken");

  const storage = rememberMe ? localStorage : sessionStorage;

  storage.setItem("accessToken", accessToken);
  storage.setItem("refreshToken", refreshToken);
}

export function getAccessToken(): string | null {
  return (
    sessionStorage.getItem("accessToken") ??
    localStorage.getItem("accessToken")
  );
}

export function getRefreshToken(): string | null {
  return (
    sessionStorage.getItem("refreshToken") ??
    localStorage.getItem("refreshToken")
  );
}

export function logout() {
  localStorage.removeItem("accessToken");
  localStorage.removeItem("refreshToken");
  sessionStorage.removeItem("accessToken");
  sessionStorage.removeItem("refreshToken");
}
