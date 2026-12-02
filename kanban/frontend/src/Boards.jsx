import { useEffect, useState } from "react";
import { api } from "./api.js";

export default function Boards({ onOpen }) {
  const [boards, setBoards] = useState(null);
  const [title, setTitle] = useState("");
  const [error, setError] = useState("");

  const load = () => api("/api/boards").then(setBoards).catch((e) => setError(e.message));
  useEffect(() => { load(); }, []);

  async function create(e) {
    e.preventDefault();
    if (!title.trim()) return;
    try {
      const b = await api("/api/boards", { method: "POST", body: { title } });
      setTitle("");
      onOpen(b.id);
    } catch (err) { setError(err.message); }
  }

  return (
    <main className="page">
      <h2>Your boards</h2>
      {error && <p className="error" role="alert">{error}</p>}
      {boards && boards.length === 0 && <p className="muted">No boards yet. Name one below to get started.</p>}
      <div className="board-grid">
        {boards?.map((b) => (
          <button key={b.id} className="board-tile" onClick={() => onOpen(b.id)}>{b.name}</button>
        ))}
      </div>
      <form className="inline" onSubmit={create}>
        <input placeholder="New board name" value={title} onChange={(e) => setTitle(e.target.value)} />
        <button className="primary">Create board</button>
      </form>
    </main>
  );
}
