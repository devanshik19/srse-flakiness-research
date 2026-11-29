# Claude (Opus 5.5) agent — prompt-condition variants (A / F / FC / FCV)

mini-swe-agent + Claude Opus 5.5 generating tests for 10 focal methods (the stateful/flaky
ones from the condition-A run on the 53), 3 runs each, across 4 prompt conditions:

- **A**  — baseline: just generate a test for the focal method.
- **F**  — A + read the project's existing tests first.
- **FC** — F + save/restore any static field, singleton, or reflected field in @After.
- **FCV**— FC + don't assume shared state is clean; set up needed state in @Before.

**Generation:** 120/120 generated, 0 build failures. Cost: A $4.38, F $4.23, FC $4.58, FCV $4.67 (total $17.86).

## In this folder
- `out_A/` .. `out_FCV/` — per-condition: `generation_results.csv` + `runs/row_XXX/tests/` (the generated test classes).
- `manifest.csv` — the 30 (focal x run) rows setup built.
- `focal_rows.txt` — the 10 focal methods and why each was chosen (incl. wildfly victim row 67).
- `agent_*.log` — the agent run logs per condition.

Flakiness checks (iDFlakies/NIO/NonDex/rerun) run separately; results land in `out_checks_<cond>/` when done.
