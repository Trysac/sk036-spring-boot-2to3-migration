# CLI Usage Guide

`spring-boot-2to3-migration` is a deterministic static analyzer and phased migration planner for Spring Boot 2.x to 3.x upgrades. It performs no network calls, reads no environment variables, and never executes inspected code.

## Commands

```text
spring-boot-2to3-migration scan <path> [--format json|md]
spring-boot-2to3-migration plan <path> [--format json|md]
```

- `scan <path>`: Inspects a file or directory for Spring Boot 2 to 3 migration blockers and advisories (`SK036-R01` through `SK036-R08`) and outputs both the phased summary and file/line findings.
- `plan <path>`: Evaluates the project and emits the ordered 6-phase migration roadmap with phase status (`READY` or `PENDING`), pending item counts, action steps, and verification exit criteria.

## Flags

| Flag | Values | Default | Description |
|---|---|---|---|
| `--format <fmt>` or `--format=<fmt>` | `json`, `md` | `md` | Selects deterministic JSON or Markdown output. |

## Exit Codes

| Exit Code | Condition |
|---|---|
| `0` | No findings were detected in `<path>`. |
| `1` | One or more migration findings were detected in `<path>`. |
| `2` | Invalid command, unknown flag, unsupported format, missing path, or file limit exceeded. |

## Safety Limits

- Maximum single file size: `2 MiB` (`2,097,152` bytes).
- Maximum directory depth: `32` levels.
- Maximum files per run: `5,000` files.
