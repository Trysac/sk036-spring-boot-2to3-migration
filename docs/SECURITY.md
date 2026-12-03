# Security Model

## Threat Model

`spring-boot-2to3-migration` performs static analysis of source trees:

1. **No Code Execution**: Files are read only as text (UTF-8). Build tools and application classes are never executed.
2. **No External Access**: No network requests, environment variable reads, or file system writes are performed.
3. **Resource Bounds**:
   - `MigrationScanner.MAX_FILE_BYTES` (2 MiB): Prevents memory exhaustion on individual large files.
   - `MigrationScanner.MAX_DEPTH` (32) and `MigrationScanner.MAX_FILES` (5,000): Limits directory traversal scope.
   - `MigrationException`: Truncates diagnostic messages to 200 characters to prevent log injection or memory issues.