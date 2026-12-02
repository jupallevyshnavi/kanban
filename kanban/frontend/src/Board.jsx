import { useCallback, useEffect, useRef, useState } from "react";
import { Client } from "@stomp/stompjs";
import { api, API } from "./api.js";

const GAP = 1000;

export default function Board({ id, onBack }) {
  const [board, setBoard] = useState(null);
  const [error, setError] = useState("");
  const [newList, setNewList] = useState("");
  const [invite, setInvite] = useState("");
  const dragId = useRef(null);

  const load = useCallback(
    () => api(`/api/boards/${id}`).then(setBoard).catch((e) => setError(e.message)),
    [id]
  );

  // Initial load + live updates: the server publishes "changed" and every open client refetches.
  useEffect(() => {
    load();
    const client = new Client({
      brokerURL: API.replace(/^http/, "ws") + "/ws",
      reconnectDelay: 3000,
      onConnect: () => client.subscribe(`/topic/boards/${id}`, load),
    });
    client.activate();
    return () => { client.deactivate(); };
  }, [id, load]);

  const run = (fn) => fn().then(load).catch((e) => setError(e.message));

  const addList = (e) => {
    e.preventDefault();
    if (!newList.trim()) return;
    run(() => api(`/api/boards/${id}/lists`, { method: "POST", body: { title: newList } }));
    setNewList("");
  };

  const addMember = (e) => {
    e.preventDefault();
    if (!invite.trim()) return;
    run(() => api(`/api/boards/${id}/members`, { method: "POST", body: { email: invite } }));
    setInvite("");
  };

  // Drop a card into `list`, before `beforeCard` (or at the end if null).
  // The new position is the midpoint of its neighbours, so only one row changes.
  function drop(list, beforeCard) {
    const moving = dragId.current;
    dragId.current = null;
    if (moving == null) return;
    const others = list.cards.filter((c) => c.id !== moving);
    let position;
    if (!beforeCard) {
      position = others.length ? others[others.length - 1].position + GAP : GAP;
    } else {
      const i = others.findIndex((c) => c.id === beforeCard.id);
      const prev = i > 0 ? others[i - 1].position : 0;
      position = (prev + beforeCard.position) / 2;
    }
    run(() => api(`/api/cards/${moving}/move`, { method: "PUT", body: { listId: list.id, position } }));
  }

  if (!board) return <main className="page">{error ? <p className="error">{error}</p> : <p className="muted">Loading board…</p>}</main>;

  return (
    <main className="board-page">
      <div className="board-head">
        <button className="ghost" onClick={onBack}>All boards</button>
        <h2>{board.name}</h2>
        <span className="muted">{board.members.join(", ")}</span>
        <span className="spacer" />
        <form className="inline" onSubmit={addMember}>
          <input type="email" placeholder="Invite by email" value={invite} onChange={(e) => setInvite(e.target.value)} />
          <button className="ghost">Invite</button>
        </form>
      </div>
      {error && <p className="error" role="alert" onClick={() => setError("")}>{error}</p>}

      <div className="lists">
        {board.lists.map((list) => (
          <section key={list.id} className="list"
                   onDragOver={(e) => e.preventDefault()}
                   onDrop={() => drop(list, null)}>
            <div className="list-head">
              <h3>{list.title}</h3>
              <button className="icon" aria-label={`Delete list ${list.title}`}
                      onClick={() => run(() => api(`/api/lists/${list.id}`, { method: "DELETE" }))}>×</button>
            </div>
            {list.cards.map((card) => (
              <CardView key={card.id} card={card}
                        onDragStart={() => (dragId.current = card.id)}
                        onDrop={(e) => { e.stopPropagation(); drop(list, card); }}
                        onSave={(title, description) =>
                          run(() => api(`/api/cards/${card.id}`, { method: "PUT", body: { title, description } }))}
                        onDelete={() => run(() => api(`/api/cards/${card.id}`, { method: "DELETE" }))} />
            ))}
            <AddCard onAdd={(title) =>
              run(() => api(`/api/lists/${list.id}/cards`, { method: "POST", body: { title } }))} />
          </section>
        ))}

        <form className="list new-list" onSubmit={addList}>
          <input placeholder="Add a list" value={newList} onChange={(e) => setNewList(e.target.value)} />
        </form>
      </div>
    </main>
  );
}

function CardView({ card, onDragStart, onDrop, onSave, onDelete }) {
  const [editing, setEditing] = useState(false);
  const [title, setTitle] = useState(card.title);
  const [description, setDescription] = useState(card.description || "");

  if (editing) {
    return (
      <div className="card editing">
        <input value={title} onChange={(e) => setTitle(e.target.value)} />
        <textarea rows={3} placeholder="Description" value={description}
                  onChange={(e) => setDescription(e.target.value)} />
        <div className="row">
          <button className="primary" onClick={() => { onSave(title, description); setEditing(false); }}>Save changes</button>
          <button className="ghost" onClick={() => setEditing(false)}>Cancel</button>
          <span className="spacer" />
          <button className="ghost danger" onClick={onDelete}>Delete card</button>
        </div>
      </div>
    );
  }
  return (
    <div className="card" draggable onDragStart={onDragStart}
         onDragOver={(e) => e.preventDefault()} onDrop={onDrop}
         onClick={() => { setTitle(card.title); setDescription(card.description || ""); setEditing(true); }}>
      <div>{card.title}</div>
      {card.description && <p className="muted small">{card.description}</p>}
    </div>
  );
}

function AddCard({ onAdd }) {
  const [title, setTitle] = useState("");
  return (
    <form onSubmit={(e) => { e.preventDefault(); if (title.trim()) { onAdd(title); setTitle(""); } }}>
      <input className="add-card" placeholder="Add a card" value={title} onChange={(e) => setTitle(e.target.value)} />
    </form>
  );
}
