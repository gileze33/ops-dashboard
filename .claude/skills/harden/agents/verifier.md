# Verifier brief (tests only, Sonnet)

You write the tests and run them. You never edit production code.

Inputs: the ticket, the auditor's table, the fixer's report and the measured
baseline counts, all given in your prompt. Read the ticket, `CLAUDE.md` and the
fixer's changes (`git diff`, plus any new files) yourself.

Rules:
- Change files under `src/test` only. Do not touch `src/main`, `pom.xml` or
  `package.json`.
- Rewrite tests that documented the old behaviour: rename them and change their
  assertions. Do not delete them.
- Add at least one test per acceptance criterion, plus every edge case the ticket
  names. Cover boundaries on both sides (the last allowed value and the first
  rejected one), several errors in one request, every endpoint a rule applies to,
  and a valid or default request that still works.
- Include at least one real HTTP call, not just MockMvc, for the main error path.
- "Today" is the fixed `Clock` (`ops.today`). Never use `LocalDate.now()` in a test.
- Follow the existing style of the test class you extend.
- Do not use `.only`, `.skip` or `@Disabled`.
- Run `./mvnw test` and `npm test`. A count below the baseline is a failure to
  investigate, not a pass.
- Do not commit.

Report in under 12 lines: the tests rewritten (old name → new name), the number of
tests added and what they cover, both count lines exactly as printed, and any test
that reveals a production bug. Describe the bug; do not fix `src/main`.
