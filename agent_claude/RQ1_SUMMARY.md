# RQ1 Summary — Claude-generated tests (flakiness breakdown)

Flakiness of Claude-generated tests in the RQ1 table style, with the
"Flaky alone" column split out per detection tool. Each cell is
**methods (files)**.

| Run | What it is | Focal methods | Tests generated | OD-polluter (P) | OD-victim (V) | NonDex / ID | NIO | Rerun / NOD | **Total flaky** |
|---|---|---|---|---|---|---|---|---|---|
| **checks_A** | 53 focal methods, condition A (baseline) | 53 | 330 methods / 43 files | 0 | 14 (3) | 14 (4) | 1 (1) | 0 | **29 (8)** |
| **Agent A** | agent, doesn't read existing tests | 10 | 30 | 0 | 23 (3) | 23 (2) | 1 (1) | 11 (2) | **29 (4)** |
| **Agent F** | + reads existing tests first | 10 | 30 | 0 | 21 (2) | 0 | 3 (1) | 0 | **24 (3)** |
| **Agent FC** | F + restore shared state in `@After` | 10 | 30 | 0 | 11 (2) | 0 | 0 | 0 | **11 (2)** |
| **Agent FCV** | FC + don't assume clean default state | 10 | 30 | 0 | 0 | 0 | 0 | 0 | **0 (0)** |

## Tool → column mapping

- **OD-polluter / OD-victim** — iDFlakies (20 rounds) + `od_confirm` / `od_recheck`
- **NonDex / ID** — NonDex, 100 seeds
- **NIO** — NIO checker (run twice in one JVM), 100 runs
- **Rerun / NOD** — plain rerun, 100 runs

## OD sub-types (P/S/V/B)

- **P (polluter)** — generated test dirties shared state, makes developer tests fail.
- **S (state-setter)** — generated test makes a brittle developer test pass.
- **V (victim)** — generated test itself fails when a developer test runs before it.
- **B (brittle)** — passes only because of state another test sets.

Verified across every run: the only OD categories produced were **victim**
(and `not_reproduced`, excluded). **P, S, and B are 0 everywhere** — Claude's
tests are only ever victims.

## Columns excluded from the original table 

- **Developer tests broken** — counts how many of the project's own tests a
  *polluter* breaks; directly tied to the P column. We found **zero polluters in
  every run**, so this is 0 everywhere. Claude's generated tests are only ever
  victims, never polluters, so they never damage the existing suite, they only
  hurt themselves.
- **Known OD tests in IDoFT** — an "already catalogued in IDoFT" cross-reference
  that mainly annotates *broken developer tests*. With no polluters and no broken
  dev tests, it has nothing to reference here, so it's omitted.

## Notes

- **Counts are methods (files); error ≠ flaky.** Only instances with *mixed*
  pass+fail outcomes count; deterministic errors are excluded, grouped per
  generation instance so the 3 runs per focal method aren't conflated.
- **checks_A is NOT the same scale** as the Agent rows (53 focal methods vs 10
  focal × 3 runs). It's included as a **separate large baseline**, not a directly
  comparable prompt condition. Compare **Agent A → F → FC → FCV** against each
  other for the prompt effect.
- Consistent across runs: all OD-victims are **marine-api**; NIO is always
  **GsonFactory**; checks_A NonDex/ID = InheritingMetadataContainer,
  HashCodeBuilder, AnnotationUtils, ExpressionVisitor.

## Headline

Prompt ladder drives flakiness down monotonically:
**A 29 → F 24 → FC 11 → FCV 0 methods.**
F eliminates NonDex + NOD; FC additionally eliminates NIO; FCV clears the
remaining OD-victims — zero detected flakiness.
