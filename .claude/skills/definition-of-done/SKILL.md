---
name: definition-of-done
description: Checklist to run before saying a change is done, before committing or pushing, and before opening a PR. Runs both test suites against the baseline, checks the diff against the CLAUDE.md invariants, and smoke-tests the app. Reports only; never fixes.
---

# Definition of done

A change is done when every check below passes. Run them in order, then report
with the output format at the end. This skill only reports: if something fails,
say so and stop. Do not fix it inside this skill, and never edit, skip or delete
a test to make a check pass.

## 1. Tests, against the baseline

Baseline: **Java 46**, **Jest 65**.

- Run `./mvnw test` and capture the final `Tests run:` summary line (the one
  after the per-class lines).
- Run `npm test` and capture the `Tests:` line. If `node_modules/` is missing,
  run `npm install` first and say so.
- A count **below** baseline is a FAIL even if everything that ran passed.
- A count above baseline is fine if the change adds tests. Raise the baseline
  in this file as part of the same change.
- `grep -rnE '\b(it|test|describe)\.(only|skip)\b|\bx(it|describe)\(|@Disabled' src/test`
  must find nothing.

## 2. The diff respects the invariants

Look at everything not yet on `main`, including uncommitted work:
`git diff $(git merge-base HEAD origin/main)`.

- **Server owns every number.** No new counting, summing, filtering or rate
  calculation in `src/main/resources/static/app.js`. Formatting and bar
  scaling are fine.
- **Metric definitions unchanged.** Deliveries by `delivered_date`, on time is
  `delivered_date <= promised_date`, orders by `ordered_at`, revenue excludes
  `cancelled`, tickets by `opened_at`, date ranges include both ends.
- **Today comes from the clock.** No new `LocalDate.now()` without the `Clock`
  bean, and no `new Date()` used as "today" in JS.
- **pom.xml dependencies untouched** (they are frozen and need a CHG ticket).
- **New element ids** in `index.html` are registered in
  `src/test/javascript/setup/loadApp.js`.
- **Ticket covered.** If the work is for a ticket in `docs/tickets/`, each
  acceptance criterion has a test. Name the test for each one.
- **Clean diff.** No stray `console.log` or debug output, no commented-out
  code, no files unrelated to the change, no secrets.

## 3. The app starts

- Start it on the demo profile: `SPRING_PROFILES_ACTIVE=demo ./mvnw spring-boot:run`
  (in the background).
- `curl -s localhost:8080/api/health` returns `"status":"UP"` and
  `"today":"2026-09-21"`.
- If the change touched an endpoint, curl it once with the default range and
  check the response has the expected shape.
- Leave the app running at http://localhost:8080 so the user can click it, and
  say so. In a cloud session, stop it instead.

## Output format

```
Definition of done
  Java:   <n> run, <f> failures, <e> errors   (baseline 46)  PASS|FAIL
  Jest:   <n> passed, <t> total               (baseline 65)  PASS|FAIL
  Invariants:                                               PASS|FAIL
  App:    /api/health UP, today <date>                      PASS|FAIL
  Ticket: <criterion -> test, one per line, or "no ticket">
  Verdict: DONE | NOT DONE
  Notes: <one line per problem, or "none">
```
