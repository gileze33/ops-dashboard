# ops-dashboard: rules and invariants
- The server owns every number: counts, sums and rates come from SQL in `DashboardRepository`. `app.js` only formats, scales bars and renders, and never aggregates or filters rows. Two existing exceptions, the 95% `warn` line and the renewal-due check in `app.js`, should move server-side; don't add more.
- Metric definitions are fixed. Deliveries are counted by `delivered_date`, so in-transit parcels never count. On time means `delivered_date <= promised_date`. Orders are counted by `ordered_at`, revenue excludes `cancelled`, and tickets are counted by `opened_at`. Date ranges include both ends.
- "Today" is the pinned `Clock` bean (`ops.today`), and the client reads it from `/api/health`. Never use `LocalDate.now()` without the clock, or `new Date()` for today in JS.
- Before every push, run `npm test` and `./mvnw test`; both must pass.
