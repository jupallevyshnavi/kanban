import { useState } from "react";
import { session } from "./api.js";
import Login from "./Login.jsx";
import Boards from "./Boards.jsx";
import Board from "./Board.jsx";

export default function App() {
  const [user, setUser] = useState(session.get());
  const [boardId, setBoardId] = useState(null);

  if (!user) return <Login onLogin={(s) => { session.set(s); setUser(s); }} />;

  const logout = () => { session.clear(); setUser(null); setBoardId(null); };

  return (
    <div className="app">
      <header className="topbar">
        <button className="brand" onClick={() => setBoardId(null)}>Kanban</button>
        <span className="spacer" />
        <span className="who">{user.name}</span>
        <button className="ghost" onClick={logout}>Log out</button>
      </header>
      {boardId
        ? <Board id={boardId} onBack={() => setBoardId(null)} />
        : <Boards onOpen={setBoardId} />}
    </div>
  );
}
