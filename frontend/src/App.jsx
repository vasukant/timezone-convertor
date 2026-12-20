import { useEffect, useState } from 'react';
import ZonePicker from './ZonePicker.jsx';
import TodoList from './TodoList.jsx';

const API = import.meta.env.VITE_API_URL || '';

function nowLocalInput() {
  const d = new Date();
  d.setMinutes(d.getMinutes() - d.getTimezoneOffset());
  return d.toISOString().slice(0, 16);
}

export default function App() {
  const [options, setOptions] = useState([]);
  const [fromZone, setFromZone] = useState('country:IN');
  const [toZone, setToZone] = useState('country:US');
  const [dateTime, setDateTime] = useState(nowLocalInput());
  const [result, setResult] = useState(null);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);
  const [googleClientId, setGoogleClientId] = useState('');

  useEffect(() => {
    fetch(`${API}/api/zones`)
      .then((r) => r.json())
      .then(setOptions)
      .catch(() => setError('Could not reach the backend. Is it running on port 8080?'));
    fetch(`${API}/api/config`)
      .then((r) => r.json())
      .then((c) => setGoogleClientId(c.googleClientId || ''))
      .catch(() => {});
  }, []);

  // Convert automatically whenever an input changes (the button still works too).
  useEffect(() => {
    if (options.length && dateTime) convert();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [options, fromZone, toZone, dateTime]);

  async function convert(e) {
    e?.preventDefault();
    setLoading(true);
    setError('');
    try {
      const r = await fetch(`${API}/api/convert`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ fromZone, toZone, dateTime }),
      });
      const body = await r.json();
      if (!r.ok) throw new Error(body.error || 'Conversion failed');
      setResult(body);
    } catch (err) {
      setResult(null);
      setError(err.message);
    } finally {
      setLoading(false);
    }
  }

  function swap() {
    setFromZone(toZone);
    setToZone(fromZone);
  }

  return (
    <main className="card">
      <h1>Time Zone Converter</h1>
      <p className="subtitle">Pick two countries or time zones and a time to convert.</p>

      <form onSubmit={convert}>
        <div className="zones">
          <ZonePicker id="from" label="From" options={options} value={fromZone} onChange={setFromZone} />
          <button type="button" className="swap" onClick={swap} title="Swap zones" aria-label="Swap zones">
            ⇄
          </button>
          <ZonePicker id="to" label="To" options={options} value={toZone} onChange={setToZone} />
        </div>

        <div className="field">
          <label htmlFor="time">Time to convert</label>
          <input
            id="time"
            type="datetime-local"
            value={dateTime}
            onChange={(e) => setDateTime(e.target.value)}
            required
          />
        </div>

        <button type="submit" className="primary" disabled={loading || !options.length}>
          {loading ? 'Converting…' : 'Convert'}
        </button>
      </form>

      {error && <p className="error">{error}</p>}

      {result && (
        <section className="result">
          <div className="side">
            <span className="zone">{result.from.zoneId}</span>
            <span className="time">{result.from.time}</span>
            <span className="date">{result.from.date}</span>
            <span className="offset">{result.from.abbreviation} · {result.from.offset}</span>
          </div>
          <div className="arrow">→</div>
          <div className="side">
            <span className="zone">{result.to.zoneId}</span>
            <span className="time">{result.to.time}</span>
            <span className="date">{result.to.date}</span>
            <span className="offset">{result.to.abbreviation} · {result.to.offset}</span>
          </div>
          <p className="diff">{result.difference}</p>
        </section>
      )}

      <TodoList result={result} googleClientId={googleClientId} />
    </main>
  );
}
