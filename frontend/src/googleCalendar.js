// Google Calendar helpers.
// 1. templateLink(): an "Add to Google Calendar" link for one task. Needs no setup.
// 2. exportTasks(): signs in with Google (OAuth, Calendar events scope) and creates
//    events directly in the user's primary calendar. Needs a Google OAuth client id.

const SCOPE = 'https://www.googleapis.com/auth/calendar.events';
let tokenClient = null;
let accessToken = null;
let tokenExpiry = 0;

function gcalStamp(date) {
  // 20261220T143000Z
  return date.toISOString().replace(/[-:]/g, '').replace(/\.\d{3}/, '');
}

export function eventTimes(task) {
  const start = new Date(task.instant);
  const end = new Date(start.getTime() + task.durationMin * 60000);
  return { start, end };
}

export function templateLink(task) {
  const { start, end } = eventTimes(task);
  const params = new URLSearchParams({
    action: 'TEMPLATE',
    text: task.title,
    dates: `${gcalStamp(start)}/${gcalStamp(end)}`,
    ctz: task.toZoneId,
    details: `Planned with Time Zone Converter (${task.fromZoneId} → ${task.toZoneId})`,
  });
  return `https://calendar.google.com/calendar/render?${params}`;
}

function loadGis() {
  if (window.google?.accounts?.oauth2) return Promise.resolve();
  return new Promise((resolve, reject) => {
    const s = document.createElement('script');
    s.src = 'https://accounts.google.com/gsi/client';
    s.async = true;
    s.onload = resolve;
    s.onerror = () => reject(new Error('Could not load Google sign-in'));
    document.head.appendChild(s);
  });
}

export function isConnected() {
  return accessToken && Date.now() < tokenExpiry;
}

export async function connect(clientId) {
  await loadGis();
  return new Promise((resolve, reject) => {
    tokenClient = window.google.accounts.oauth2.initTokenClient({
      client_id: clientId,
      scope: SCOPE,
      callback: (resp) => {
        if (resp.error) return reject(new Error(resp.error_description || resp.error));
        accessToken = resp.access_token;
        tokenExpiry = Date.now() + (Number(resp.expires_in) - 60) * 1000;
        resolve();
      },
      error_callback: (err) => reject(new Error(err.message || 'Google sign-in was closed')),
    });
    tokenClient.requestAccessToken();
  });
}

export function disconnect() {
  if (accessToken) window.google?.accounts?.oauth2?.revoke(accessToken, () => {});
  accessToken = null;
  tokenExpiry = 0;
}

/** Creates one event per task. Returns a map of task id -> Google event id. */
export async function exportTasks(tasks) {
  const created = {};
  for (const task of tasks) {
    const { start, end } = eventTimes(task);
    const r = await fetch('https://www.googleapis.com/calendar/v3/calendars/primary/events', {
      method: 'POST',
      headers: { Authorization: `Bearer ${accessToken}`, 'Content-Type': 'application/json' },
      body: JSON.stringify({
        summary: task.title,
        description: `Planned with Time Zone Converter (${task.fromZoneId} → ${task.toZoneId})`,
        start: { dateTime: start.toISOString(), timeZone: task.toZoneId },
        end: { dateTime: end.toISOString(), timeZone: task.toZoneId },
      }),
    });
    if (!r.ok) {
      const body = await r.json().catch(() => ({}));
      throw new Error(body.error?.message || `Google Calendar returned ${r.status}`);
    }
    created[task.id] = (await r.json()).id;
  }
  return created;
}

/** A standard .ics file that Google Calendar (or any calendar) can import. */
export function downloadIcs(tasks) {
  const esc = (t) => t.replace(/[\\,;]/g, (m) => '\\' + m).replace(/\n/g, '\\n');
  const lines = ['BEGIN:VCALENDAR', 'VERSION:2.0', 'PRODID:-//Time Zone Converter//EN'];
  for (const task of tasks) {
    const { start, end } = eventTimes(task);
    lines.push(
      'BEGIN:VEVENT',
      `UID:${task.id}@timezone-converter`,
      `DTSTAMP:${gcalStamp(new Date())}`,
      `DTSTART:${gcalStamp(start)}`,
      `DTEND:${gcalStamp(end)}`,
      `SUMMARY:${esc(task.title)}`,
      'END:VEVENT'
    );
  }
  lines.push('END:VCALENDAR');
  const url = URL.createObjectURL(new Blob([lines.join('\r\n')], { type: 'text/calendar' }));
  const a = document.createElement('a');
  a.href = url;
  a.download = 'tasks.ics';
  a.click();
  URL.revokeObjectURL(url);
}
