# Deterministic Six-Phase Static Scanner and Planner for Spring Boot 2 to 3 Migration

Status: accepted (generated, pending human review)

## Context

Teams migrating from Spring Boot 2.x to 3.x face simultaneous breaking changes across Java 17+, Jakarta EE 9/10 package renames, Spring Security 6, Hibernate 6, configuration properties, and auto-configuration imports. Bulk search-and-replace often corrupts JDK javax.* imports (such as javax.crypto) and causes cascading build failures.

## Decision

Implement a zero-dependency Java 21 static analyzer (MigrationScanner) and CLI (Cli) paired with POSIX awk scripts for Lite and Pro skill packs. Enforce explicit separation between migratable Jakarta javax.* packages (SK036-R01) and JDK-owned javax.* packages (SK036-R06), and group all 8 rules (SK036-R01..SK036-R08) into 6 ordered migration phases with explicit exit criteria and byte-identical JSON/Markdown output.

## Consequences

Users and coding agents can run either the zero-build POSIX awk scanner or the Java CLI to obtain deterministic findings and an incremental 6-phase plan, avoiding false positives on JDK javax.* classes and keeping every phase verifiable.
