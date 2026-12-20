import { useEffect, useMemo, useRef, useState } from 'react';

// Extra words people type that don't appear in the zone labels.
const ALIASES = {
  'country:IN': 'india bharat delhi new delhi mumbai bombay bangalore bengaluru chennai hyderabad pune ist',
  'country:US': 'usa america united states new york washington boston miami est',
  'country:GB': 'uk england britain great britain scotland wales gmt',
  'country:AE': 'uae emirates abu dhabi',
  'country:CN': 'china beijing prc',
  'country:JP': 'japan jst',
  'country:KR': 'south korea korea',
  'country:AU': 'australia melbourne canberra aest',
  'country:CA': 'canada ottawa montreal',
  'country:DE': 'germany munich frankfurt cet',
  'country:RU': 'russia',
  'country:SA': 'saudi arabia ksa jeddah',
  'country:NL': 'holland netherlands',
  'country:CH': 'switzerland geneva',
  'America/Los_Angeles': 'san francisco california seattle pst pacific',
  'America/Chicago': 'texas dallas houston cst central',
  'America/Denver': 'colorado mst mountain',
};

const GROUP_ORDER = { Countries: 0, 'US states': 1, 'All time zones': 2 };

// Aliases for an option: its own, its country's (country:US:America/Chicago -> country:US),
// and for US states the two-letter code plus the US aliases.
function aliasesFor(value) {
  const country = value.split(':').slice(0, 2).join(':');
  let extra = `${ALIASES[value] || ''} ${value !== country ? ALIASES[country] || '' : ''}`;
  if (value.startsWith('state:')) extra += ` ${value.slice(6).toLowerCase()} usa us america`;
  return extra.toLowerCase();
}

function score(option, q) {
  const name = (option.name || option.label).toLowerCase();
  const label = option.label.toLowerCase();
  const aliases = aliasesFor(option.value);
  const words = `${label} ${aliases}`.split(/[\s/(),_–-]+/);
  if (name.startsWith(q)) return 0;
  if (words.some((w) => w.startsWith(q))) return 1;
  if (label.includes(q) || aliases.includes(q)) return 2;
  return -1;
}

// A type-ahead box: start typing a country or city and pick from the suggestions.
export default function ZonePicker({ id, label, options, value, onChange }) {
  const selected = options.find((o) => o.value === value);
  const [query, setQuery] = useState('');
  const [open, setOpen] = useState(false);
  const [active, setActive] = useState(0);
  const listRef = useRef(null);
  const inputRef = useRef(null);

  const suggestions = useMemo(() => {
    const q = query.trim().toLowerCase();
    if (!q) return options.filter((o) => o.group !== 'All time zones');
    return options
      .map((o) => ({ o, s: score(o, q) }))
      .filter((x) => x.s >= 0)
      .sort((a, b) => a.s - b.s || GROUP_ORDER[a.o.group] - GROUP_ORDER[b.o.group])
      .slice(0, 60)
      .map((x) => x.o);
  }, [options, query]);

  useEffect(() => setActive(0), [query]);

  useEffect(() => {
    listRef.current?.children[active]?.scrollIntoView({ block: 'nearest' });
  }, [active]);

  function choose(o) {
    onChange(o.value);
    setQuery('');
    setOpen(false);
    inputRef.current?.blur(); // the next click opens a fresh, empty search
  }

  function onKeyDown(e) {
    if (e.key === 'ArrowDown') {
      e.preventDefault();
      setOpen(true);
      setActive((a) => Math.min(a + 1, suggestions.length - 1));
    } else if (e.key === 'ArrowUp') {
      e.preventDefault();
      setActive((a) => Math.max(a - 1, 0));
    } else if (e.key === 'Enter' && open && suggestions[active]) {
      e.preventDefault();
      choose(suggestions[active]);
    } else if (e.key === 'Escape') {
      setOpen(false);
      setQuery('');
      inputRef.current?.blur();
    }
  }

  return (
    <div className="field combo">
      <label htmlFor={id}>{label}</label>
      <input
        id={id}
        ref={inputRef}
        role="combobox"
        aria-expanded={open}
        aria-controls={`${id}-list`}
        aria-autocomplete="list"
        autoComplete="off"
        placeholder="Type a country or city…"
        value={open ? query : selected?.label || ''}
        onFocus={(e) => {
          setOpen(true);
          e.target.select();
        }}
        onBlur={() => {
          setOpen(false);
          setQuery('');
        }}
        onClick={() => {
          if (!open) {
            setQuery('');
            setOpen(true);
          }
        }}
        onChange={(e) => {
          // If the list was closed the box still showed the chosen label; start from the typed text only.
          setQuery(open ? e.target.value : e.nativeEvent.data || '');
          setOpen(true);
        }}
        onKeyDown={onKeyDown}
      />
      {open && (
        <ul id={`${id}-list`} role="listbox" className="suggestions" ref={listRef}>
          {suggestions.length === 0 && <li className="empty">No match for “{query}”</li>}
          {suggestions.map((o, i) => (
            <li
              key={o.value}
              role="option"
              aria-selected={i === active}
              className={i === active ? 'active' : ''}
              onMouseDown={(e) => {
                e.preventDefault();
                choose(o);
              }}
              onMouseEnter={() => setActive(i)}
            >
              <span>{o.name || o.label}</span>
              <span className="hint">
                {o.group !== 'All time zones' ? o.zoneId + ' · ' : ''}
                {o.offset}
              </span>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}
