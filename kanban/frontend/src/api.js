export const API = import.meta.env.VITE_API_URL || "http://localhost:8080";

export const session = {
  get: () => JSON.parse(localStorage.getItem("session") || "null"),
  set: (s) => localStorage.setItem("session", JSON.stringify(s)),
  clear: () => localStorage.removeItem("session"),
};

export async function api(path, { method = "GET", body } = {}) {
  const s = session.get();
  const res = await fetch(API + path, {
    method,
    headers: {
      "Content-Type": "application/json",
      ...(s ? { Authorization: `Bearer ${s.token}` } : {}),
    },
    body: body ? JSON.stringify(body) : undefined,
  });
  if (res.status === 401 && s) {
    session.clear();
    window.location.reload();
  }
  if (!res.ok) {
    let message = `Request failed (${res.status})`;
    try {
      const data = await res.json();
      if (data.message) message = data.message;
      else if (data.error) message = data.error;
    } catch {}
    throw new Error(message);
  }
  return res.status === 204 ? null : res.json().catch(() => null);
}
