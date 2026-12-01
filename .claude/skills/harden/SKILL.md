---
name: harden
description: Implement a hardening or validation ticket from docs/tickets/ with four subagents in order (auditor on Haiku, fixer on Opus, then verifier on Sonnet and a security reviewer on Fable in parallel), triage the security findings, run definition-of-done, then commit and push. Use when the user runs /harden <ticket path> or asks to harden a ticket the same way TODO-232 was done.
argument-hint: <path to ticket, e.g. docs/tickets/TODO-232.md>
---

# /harden <ticket>

Ticket: `$ARGUMENTS`. If no path was given, or the file does not exist, ask for it
and stop.

You orchestrate. The subagents do the work and send back short summaries; never
paste their transcripts into the conversation. Each agent's brief is in `agents/`
next to this file: read it, then put it and the inputs listed below in that agent's
prompt. A subagent knows only what its prompt gives it, so pass on anything
earlier agents found that it needs.

| Step | Agent | Model | `subagent_type` | Runs | Writes to |
|---|---|---|---|---|---|
| 2 | auditor | `haiku` | `Explore` | foreground | nothing |
| 3 | fixer | `opus` | `general-purpose` | foreground | `src/main` only |
| 4 | verifier | `sonnet` | `general-purpose` | background, in parallel with 4b | `src/test` only |
| 4b | security-reviewer | `fable` | `general-purpose` | background, in parallel with 4 | nothing |

Pass the model explicitly with each Agent call. If a model is not offered in this
session, use the closest one available and say which you used.

## 1. Prepare

- Read the ticket and `CLAUDE.md`. Note the acceptance criteria, the fences (frozen
  files, no frontend changes, etc.) and the ticket's own definition of done.
- Work on the session's development branch. If that branch's PR has already
  merged, restart the branch from the latest `origin/main` first.
- Get the baseline test counts. Take them from
  `.claude/skills/definition-of-done/SKILL.md`, then confirm by running
  `./mvnw test` and `npm test` (run `npm ci` first if `node_modules/` is missing).
  If the documented and measured counts differ, use the measured ones and say so.

## 2. Auditor (Haiku)

Inputs: the ticket path and `agents/auditor.md`. It returns a table of entry points
and what each does with bad input today. Read the table before moving on, and
check it against the endpoints the ticket names.

## 3. Fixer (Opus)

Inputs: the ticket's acceptance criteria and fences, the auditor's full table, and
`agents/fixer.md`. Pass on anything the auditor found that the ticket doesn't
mention, such as a framework default that returns a different error shape. Once
it reports back, run `git status --short` and `git diff --stat` to see what
actually changed.

## 4. Verifier (Sonnet) and security reviewer (Fable), in parallel

Start both in one message, in the background.

- **Verifier.** Inputs: the ticket, the auditor's table, the fixer's report (files,
  exact error messages, any rules it chose, tests it expects to fail), the
  measured baseline and `agents/verifier.md`.
- **Security reviewer.** Inputs: the ticket path, the area the ticket changes, and
  `agents/security-reviewer.md`. Give it the code to look at, not your conclusions,
  so its review stays independent. Tell it the verifier is editing `src/test` at
  the same time, and to probe the app on a spare port (8099), not 8080.

While they run, do not edit `src/main` or `src/test`.

## 5. Triage the security findings

- **Fix it yourself** when a finding is low cost, inside the ticket's scope and
  has an obvious right answer (e.g. an error path that returns 500 instead of 400,
  or a parser that accepts non-canonical input). Add or adjust a test for each fix.
- **Leave it to the user** when it is a policy choice, or when it needs a change
  outside the ticket's fences. List these for the user. Do not fix them.
- Re-run both suites after any fix.

## 6. Definition of done

Run the `definition-of-done` skill. If the test count went up, raise its baseline
as that skill says. Then carry out the ticket's own definition of done, such as
the `curl` it asks for. In a cloud session, start the app with
`SPRING_PROFILES_ACTIVE=demo` (there is no Postgres), and stop it afterwards.

## 7. Commit and push

Only when both suites pass: commit with the message `<TICKET-ID>: <ticket title>`
and a body summarising the rules, the tests and the security follow-ups, then push
to the development branch. Do not open a PR unless the user asks for one.

## 8. Report to the user

- Each agent's summary in two to four lines, naming its model.
- Test counts against the baseline, for both suites.
- Security findings: the ones you fixed, and the ones left for the user to decide.
- The definition-of-done verdict and the ticket's own check, such as the `curl`
  result.
