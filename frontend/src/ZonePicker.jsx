import { useMemo, useState } from 'react';

// A select with a search box above it, grouped into Countries and All time zones.
export default function ZonePicker({ id, label, options, value, onChange }) {
  const [query, setQuery] = useState('');

  const groups = useMemo(() => {
    const q = query.trim().toLowerCase();
    const filtered = q
      ? options.filter((o) => o.label.toLowerCase().includes(q) || o.value === value)
      : options;
    return filtered.reduce((acc, o) => {
      (acc[o.group] ||= []).push(o);
      return acc;
    }, {});
  }, [options, query, value]);

  return (
    <div className="field">
      <label htmlFor={id}>{label}</label>
      <input
        className="search"
        type="search"
        placeholder="Search country or city…"
        value={query}
        onChange={(e) => setQuery(e.target.value)}
        aria-label={`Search ${label}`}
      />
      <select id={id} value={value} onChange={(e) => onChange(e.target.value)}>
        {Object.entries(groups).map(([group, items]) => (
          <optgroup key={group} label={group}>
            {items.map((o) => (
              <option key={o.value} value={o.value}>
                {o.label}
              </option>
            ))}
          </optgroup>
        ))}
      </select>
    </div>
  );
}
