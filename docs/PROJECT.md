# Project record

## Objective

Plan and verify Spring Boot 2 to 3 migrations (javax to jakarta, Java 17, Spring Security 6, Hibernate 6, property renames) using a phased, verifiable approach.

## Scope

- Static analysis scanner for Java, Kotlin, Maven, Gradle, Properties, and YAML files.
- Rule-based detection of migration blockers (`SK036-R01` through `SK036-R08`).
- Phased migration plan generation with exit criteria per phase.
- Deterministic CLI for auditing and reporting.

## Out of Scope

- Automatic refactoring or code modification.
- Migration to Spring Boot 4 or higher.
- Deployment environment configuration or CI/CD pipelines.

## Timeline

| Date | Event |
|---|---|
| 2026 | Repository created from the factory utility template. |

## Effort metrics

| Metric | Value |
|---|---|
| Tokens (input / output) | 5076769 / 116641 |
| Hours (human) | pending measurement |
| Cost (USD) | 3.6129 |

## Factory run sk036 (measured from API usage)

| Date (UTC) | Phase | Model | Batch | Input | Output | Cache write | Cache read | Cost (USD) |
|---|---|---|---|---|---|---|---|---|
| 2026-12-03 | generation | google/gemini-4-argon | yes | 8945 | 33836 | 0 | 0 | 0.7125 |
| 2026-12-03 | fix-1 | google/gemini-3.8-flash | no | 290556 | 2073 | 0 | 951023 | 0.2970 |
| 2026-12-03 | fix-2 | google/gemini-3.8-flash | no | 271235 | 2463 | 0 | 760591 | 0.2697 |
| 2026-12-03 | fix-3 | google/gemini-3.8-flash | no | 232182 | 1690 | 0 | 1015050 | 0.2566 |
| 2026-12-03 | generation | google/gemini-4-argon | yes | 8945 | 41505 | 0 | 0 | 0.8659 |
| 2026-12-03 | fix-1 | google/gemini-3.8-flash | no | 125554 | 613 | 0 | 435473 | 0.1291 |
| 2026-12-03 | fix-2 | google/gemini-3.8-flash | no | 476657 | 819 | 0 | 465918 | 0.3955 |
| 2026-12-03 | generation | google/gemini-4-argon | yes | 8945 | 32104 | 0 | 0 | 0.6779 |
| 2026-12-03 | docs | google/gemini-3.1-flash-lite | no | 25695 | 1538 | 0 | 0 | 0.0087 |

Total: $3.6129. Prices: vertex line, as measured by its adapter. Providers serve the current version of each model id, so the date tells which version answered; versions, launch stages and price sources per line are in the factory's model register (docs/MODELS.md).
