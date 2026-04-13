export function createAuthApi(httpClient) {
  return {
    async login(username, password) {
      return httpClient.request("/api/auth/login", {
        method: "POST",
        json: true,
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ username, password })
      });
    },

    async register({ username, email, password, fullName }) {
      return httpClient.request("/api/auth/register", {
        method: "POST",
        json: true,
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ username, email, password, fullName: fullName || null })
      });
    }
  };
}
