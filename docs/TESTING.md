# Testing

## Running

```sh
mvn test                  # JUnit 5 and jqwik tests
```

## Coverage

- `MigrationScannerTest`: Integration tests covering rules `SK036-R01` through `SK036-R08`. Tests verify positive matches and negative cases (clean projects), CLI exit codes, and deterministic output formatting.
- `TextPropertiesTest`: Property-based tests using `jqwik` to verify text normalization idempotence and deterministic report generation across arbitrary inputs.
- `TextTest`: Unit tests for text normalization, exception handling, and truncation constraints.

## Policy

- Tests are deterministic: no network access, wall-clock usage, or ordering dependence.
- Every rule must have a verified positive and negative fixture in `src/test/resources/fixtures/`.
- Conformance tests (using fixtures) ensure consistent findings across different runs.