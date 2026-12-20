# Time Zone Converter

Java (Spring Boot) backend + React (Vite) frontend.

## Requirements
- Java 17+ and Maven 3.9+
- Node.js 18+

## Run the backend (port 8080)
```
cd backend
mvn spring-boot:run
```
Run the tests with `mvn test`.

## Run the frontend (port 5173)
```
cd frontend
npm install
npm run dev
```
Open http://localhost:5173. The dev server forwards `/api` calls to the backend.

## To-do list
After converting a time, type a task and press **Add**. The task is scheduled at the converted moment and
shows the time in both zones. Tasks are saved in the browser (localStorage), can be ticked off or deleted.

## Google Calendar
- **+ Google Calendar** on a task opens Google Calendar with the event pre-filled. No setup needed.
- **Download .ics** saves every task as a calendar file you can import in Google Calendar (Settings → Import).
- **Connect Google Calendar / Export tasks** signs in with Google and creates the events directly.
  This needs a free OAuth client id:
  1. Open https://console.cloud.google.com, create a project and enable the **Google Calendar API**.
  2. Configure the OAuth consent screen (External, add yourself as a test user).
  3. Create credentials → OAuth client ID → Web application. Add your site to **Authorized JavaScript origins**
     (for example `https://timezone-converter.onrender.com` and `http://localhost:5173`).
  4. Set the client id as the `GOOGLE_CLIENT_ID` environment variable for the backend. The buttons appear automatically.

## Free hosting (Render)
The `Dockerfile` builds the React app and bundles it into the Spring Boot jar, so the whole site is one service.
`render.yaml` describes a free Render web service. Push this folder to GitHub, then in Render choose
New → Blueprint (or Web Service, runtime Docker) and pick the repository.
Free services sleep after 15 minutes without traffic and take about a minute to wake up.

## API
- `GET /api/zones` lists countries (mapped to their main zone) and every IANA time zone.
- `GET /api/config` returns the Google client id for the frontend.
- `POST /api/convert` with `{"fromZone":"country:IN","toZone":"America/New_York","dateTime":"2026-12-20T20:00"}`
  returns the converted time, both UTC offsets, the hour difference and the UTC instant. Daylight saving is handled by `java.time`.

Countries with several zones (US, Canada, Australia, Russia, Brazil, Mexico...) map to their most-used zone;
pick a city under "All time zones" for the others.
