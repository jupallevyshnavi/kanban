import { useState } from "react";
import { api } from "./api.js";

export default function Login({ onLogin }) {
  const [mode, setMode] = useState("login");
  const [form, setForm] = useState({ name: "", email: "", password: "" });
  const [error, setError] = useState("");
  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value });

  async function submit(e) {
    e.preventDefault();
    setError("");
    try {
      const body = mode === "login"
        ? { email: form.email, password: form.password }
        : form;
      onLogin(await api(`/api/auth/${mode === "login" ? "login" : "register"}`, { method: "POST", body }));
    } catch (err) {
      setError(err.message);
    }
  }

  return (
    <main className="auth">
      <form onSubmit={submit}>
        <h1>{mode === "login" ? "Log in" : "Create your account"}</h1>
        {mode === "register" && (
          <input placeholder="Name" value={form.name} onChange={set("name")} required />
        )}
        <input type="email" placeholder="Email" value={form.email} onChange={set("email")} required />
        <input type="password" placeholder="Password (6+ characters)" minLength={6}
               value={form.password} onChange={set("password")} required />
        {error && <p className="error" role="alert">{error}</p>}
        <button className="primary">{mode === "login" ? "Log in" : "Sign up"}</button>
        <button type="button" className="link"
                onClick={() => { setMode(mode === "login" ? "register" : "login"); setError(""); }}>
          {mode === "login" ? "New here? Create an account" : "Have an account? Log in"}
        </button>
      </form>
    </main>
  );
}
