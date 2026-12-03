# Architecture

## Overview

`spring-boot-2to3-migration` is structured as an immutable, zero-dependency Java 21 static analysis library and CLI tool paired with agent skill definitions (`skill/` for Lite, `pro/` for Pro).

## Core Components

- `RuleId`: Enumerates rules `SK036-R01` through `SK036-R08`, their severities, and their target migration phase.
- `Finding`: Immutable record representing a single rule match with natural deterministic ordering `(file, line, ruleId, message)`.
- `MigrationPhase`: Immutable record representing one of the 6 ordered migration phases, including its calculated status (`READY` or `PENDING`), matched rules, action steps, and exit criteria.
- `MigrationScanner`: Walks a target file or directory up to bounded depth (`MAX_DEPTH = 32`), file count (`MAX_FILES = 5000`), and file size (`MAX_FILE_BYTES = 2 MiB`), applying regex-based static rules without executing code or reading environment variables.
- `ReportFormatter`: Renders `AnalysisResult` into deterministic JSON or Markdown with normalized LF line endings.
- `Cli`: Parses `scan` and `plan` commands and `--format json|md` flags, mapping results to exit codes `0`, `1`, and `2`.
