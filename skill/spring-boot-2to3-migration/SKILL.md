---
name: spring-boot-2to3-migration
description: "Plan and verify Spring Boot 2 to 3 migrations: javax to jakarta, Java 17, Spring Security 6, Hibernate 6, property renames. Phased plan with checks after each phase. Use when upgrading a Spring Boot 2 application to Spring Boot 3."
metadata:
  version: "1.0.0"
---

# Spring Boot 2 to 3 Migration (Lite Skill)

## When to Use

Activate this skill when the user asks to:
- Migrate a Spring Boot 2.x project to Spring Boot 3.x.
- Replace `javax.persistence`, `javax.servlet`, or `javax.validation` imports with `jakarta.*` without breaking JDK `javax.*` packages.
- Refactor `WebSecurityConfigurerAdapter` or `antMatchers` to Spring Security 6 `SecurityFilterChain`.
- Upgrade a Maven (`pom.xml`) or Gradle (`build.gradle`) project from `spring-boot-starter-parent` 2.x.

## When NOT to use

- Applications already on Spring Boot 3: use spring-boot3-review.
- Language-level modernization without a framework upgrade: use java21-modernize.
- Several JVM services at once that need sequencing: the jvm-enterprise-pack router plans across them.
- Non-Spring Jakarta EE or plain Java EE servers: the property renames and checks target Spring Boot.
- Rewriting the app incrementally behind a facade: use strangler-refactor-plan.

## Agent Flow

1. **Inventory**: Check the current Spring Boot version, Java version, and key dependencies in `pom.xml` or `build.gradle`.
2. **Scan**: Run `scripts/scan-lite.sh <project-path>` to detect migratable `javax.*` imports (`SK036-R01`), JDK `javax.*` imports that must NOT change (`SK036-R06`), and Spring Security 6 blockers (`SK036-R02`).
3. **Consult Equivalences**: Read `references/equivalences.md` for the `javax` vs `jakarta` mapping table and Spring Security 6 replacement patterns.
4. **Execute Phased Changes**:
   - Phase 1: Ensure Java 17+ in the build configuration.
   - Phase 2: Move through Spring Boot 2.7 bridge if starting below 2.7.
   - Phase 3: Update `javax.*` imports listed under `SK036-R01` to `jakarta.*` while preserving all `SK036-R06` JDK imports.
   - Phase 4: Refactor `WebSecurityConfigurerAdapter` and `antMatchers` (`SK036-R02`).
5. **Verify**: Compile and run tests after each phase before proceeding.

## How to Run the Scripts

Run the POSIX scanner directly without compiling any Java code:

```sh
sh skill/spring-boot-2to3-migration/scripts/scan-lite.sh ./path/to/project
```

### Exit Codes

- `0`: No `SK036-R01` or `SK036-R02` findings detected.
- `1`: Findings detected (printed as `file:line: RULE message`).
- `2`: Usage error (missing or invalid path).
