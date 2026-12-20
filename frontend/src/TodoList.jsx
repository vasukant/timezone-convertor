import { useEffect, useState } from 'react';
import * as gcal from './googleCalendar.js';

const STORAGE_KEY = 'tzc.tasks';

function load() {
  try {
    return JSON.parse(localStorage.getItem(STORAGE_KEY)) || [];
  } catch {
    return [];
  }
}

function formatIn(instant, zoneId) {
  return new Intl.DateTimeFormat('en-GB', {
    timeZone: zoneId,
    weekday: 'short',
    day: '2-digit',
    month: 'short',
    hour: '2-digit',
    minute: '2-digit',
    hour12: true,
  }).format(new Date(instant));
}

export default function TodoList({ result, googleClientId }) {
  const [tasks, setTasks] = useState(load);
  const [title, setTitle] = useState('');
  const [duration, setDuration] = useState(30);
  const [connected, setConnected] = useState(false);
  const [status, setStatus] = useState('');
  const [busy, setBusy] = useState(false);

  useEffect(() => localStorage.setItem(STORAGE_KEY, JSON.stringify(tasks)), [tasks]);

  function addTask(e) {
    e.preventDefault();
    if (!title.trim() || !result) return;
    setTasks((t) => [
      ...t,
      {
        id: crypto.randomUUID(),
        title: title.trim(),
        instant: result.instant,
        durationMin: Number(duration) || 30,
        fromZoneId: result.from.zoneId,
        toZoneId: result.to.zoneId,
        done: false,
        googleEventId: null,
      },
    ]);
    setTitle('');
  }

  const update = (id, patch) => setTasks((t) => t.map((x) => (x.id === id ? { ...x, ...patch } : x)));
  const remove = (id) => setTasks((t) => t.filter((x) => x.id !== id));

  async function connect() {
    setStatus('');
    try {
      await gcal.connect(googleClientId);
      setConnected(true);
      setStatus('Connected to Google Calendar.');
    } catch (err) {
      setStatus(err.message);
    }
  }

  function disconnect() {
    gcal.disconnect();
    setConnected(false);
    setStatus('Disconnected from Google Calendar.');
  }

  async function exportAll() {
    const pending = tasks.filter((t) => !t.googleEventId && !t.done);
    if (!pending.length) return setStatus('Every open task is already in Google Calendar.');
    setBusy(true);
    setStatus('');
    try {
      if (!gcal.isConnected()) {
        await gcal.connect(googleClientId);
        setConnected(true);
      }
      const created = await gcal.exportTasks(pending);
      setTasks((t) => t.map((x) => (created[x.id] ? { ...x, googleEventId: created[x.id] } : x)));
      setStatus(`Added ${pending.length} task${pending.length > 1 ? 's' : ''} to Google Calendar.`);
    } catch (err) {
      setStatus(err.message);
    } finally {
      setBusy(false);
    }
  }

  const sorted = [...tasks].sort((a, b) => a.instant.localeCompare(b.instant));

  return (
    <section className="todo">
      <h2>To-do list</h2>

      {result ? (
        <form className="todo-add" onSubmit={addTask}>
          <input
            placeholder={`Task at ${result.to.time} ${result.to.abbreviation}…`}
            value={title}
            onChange={(e) => setTitle(e.target.value)}
            aria-label="Task title"
          />
          <select value={duration} onChange={(e) => setDuration(e.target.value)} aria-label="Duration">
            {[15, 30, 45, 60, 90, 120].map((m) => (
              <option key={m} value={m}>
                {m < 60 ? `${m} min` : `${m / 60} h`}
              </option>
            ))}
          </select>
          <button type="submit" className="secondary" disabled={!title.trim()}>
            Add
          </button>
        </form>
      ) : (
        <p className="muted">Convert a time first, then add tasks for that converted time.</p>
      )}

      {sorted.length === 0 ? (
        <p className="muted">No tasks yet.</p>
      ) : (
        <ul className="tasks">
          {sorted.map((t) => (
            <li key={t.id} className={t.done ? 'done' : ''}>
              <input
                type="checkbox"
                checked={t.done}
                onChange={(e) => update(t.id, { done: e.target.checked })}
                aria-label={`Mark ${t.title} done`}
              />
              <div className="task-body">
                <span className="task-title">{t.title}</span>
                <span className="task-time">
                  {formatIn(t.instant, t.toZoneId)} · {t.toZoneId}
                  <span className="muted"> ({formatIn(t.instant, t.fromZoneId)} in {t.fromZoneId}, {t.durationMin} min)</span>
                </span>
              </div>
              {t.googleEventId ? (
                <span className="badge">In Google Calendar</span>
              ) : (
                <a className="link" href={gcal.templateLink(t)} target="_blank" rel="noreferrer">
                  + Google Calendar
                </a>
              )}
              <button className="icon" onClick={() => remove(t.id)} aria-label={`Delete ${t.title}`}>
                ✕
              </button>
            </li>
          ))}
        </ul>
      )}

      <div className="gcal">
        {googleClientId ? (
          <>
            {connected ? (
              <button className="secondary" onClick={disconnect}>Disconnect Google</button>
            ) : (
              <button className="secondary" onClick={connect}>Connect Google Calendar</button>
            )}
            <button className="secondary" onClick={exportAll} disabled={busy || !tasks.length}>
              {busy ? 'Exporting…' : 'Export tasks to Google Calendar'}
            </button>
          </>
        ) : (
          <span className="muted">
            Use “+ Google Calendar” on a task, or download all tasks and import them into Google Calendar.
          </span>
        )}
        <button className="secondary" onClick={() => gcal.downloadIcs(sorted)} disabled={!tasks.length}>
          Download .ics
        </button>
      </div>
      {status && <p className="status">{status}</p>}
    </section>
  );
}
