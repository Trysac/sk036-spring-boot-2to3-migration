# spring-boot-2to3-migration

Deterministic CLI scanner and phased migration planner for upgrading projects from Spring Boot 2.x to Spring Boot 3.x (Java 17+, `javax.*` to `jakarta.*`, Spring Security 6, Hibernate 6, property renames, and auto-configuration imports).

## Install

Build the project with Maven using Java 21+:

```bash
mvn clean package
```

## Usage

Scan a project directory for migration blockers and generate a phased migration plan in `json` or `md` format:

```bash
java -cp target/spring-boot-2to3-migration-1.0-SNAPSHOT.jar \
  io.github.trysac.spring_boot_2to3_migration.Cli scan ./my-app --format md
```

## API Summary

- `MigrationScanner.analyze(Path, String)`: Runs static analysis with bounds: 2 MiB per file, 32 depth, 5,000 files.
- `Cli.execute(String[], PrintWriter, PrintWriter)`: Main entry point for commands `scan` and `plan`.
- Options: `--format json` or `--format md`.
- Errors: Throws `MigrationException` (codes: `INVALID_MODE`, `PATH_NOT_FOUND`, `IO_ERROR`, `TOO_MANY_FILES`, `FILE_TOO_LARGE`, `INVALID_FORMAT`, `INVALID_LINE`, `INVALID_PHASE_ORDER`).

## Exit codes

| Code | Meaning |
|---|---|
| `0` | Scan or plan completed with no findings (ready to migrate / already migrated). |
| `1` | Scan or plan completed with migration findings detected. |
| `2` | CLI usage error, invalid flag, or unreadable target path. |

## Why not automated rewriting?

Automated rewriting often breaks complex project structures or generates incorrect Jakarta EE namespace migrations. This utility provides a phased plan that enables teams to verify results after every architectural change.

See [docs/SECURITY.md](docs/SECURITY.md) for safety details.