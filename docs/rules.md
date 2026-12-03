# Migration Rules Reference

Every finding emitted by `spring-boot-2to3-migration` carries a stable rule ID (`SK036-R01` through `SK036-R08`).

## SK036-R01 — Migratable `javax.*` to `jakarta.*` Imports

- **What**: Detects `import javax.*` statements belonging to Jakarta EE specifications (`javax.persistence`, `javax.servlet`, `javax.validation`, `javax.annotation`, `javax.transaction`, `javax.inject`, `javax.ws.rs`, `javax.mail`, `javax.jms`, `javax.xml.bind`, `javax.websocket`).
- **Why**: Spring Boot 3 is built on Jakarta EE 9/10, which relocated enterprise APIs from `javax.*` to `jakarta.*`.
- **Fix**: Replace the `javax.` prefix with `jakarta.` and ensure `jakarta.*` starter dependencies are on the classpath.
- **Heuristic caveat**: Only explicit `import` lines are matched; fully qualified inline class references inside method bodies should be reviewed during compilation.

## SK036-R02 — Spring Security 6 `WebSecurityConfigurerAdapter` and `antMatchers`

- **What**: Detects `WebSecurityConfigurerAdapter`, `@EnableGlobalMethodSecurity`, `authorizeRequests`, `antMatchers`, `mvcMatchers`, and `regexMatchers`.
- **Why**: Spring Security 6 removed `WebSecurityConfigurerAdapter` and the legacy matcher/authorization chain APIs.
- **Fix**: Expose a `@Bean SecurityFilterChain` method, use `@EnableMethodSecurity`, and replace `authorizeRequests().antMatchers(...)` with `authorizeHttpRequests(auth -> auth.requestMatchers(...))`.
- **Heuristic caveat**: Matches identifier tokens on non-comment source lines; custom helper methods named `antMatchers` may also match.

## SK036-R03 — Renamed or Removed Configuration Properties

- **What**: Detects deprecated or removed Spring Boot 2 properties such as `spring.redis.*`, `spring.metrics.*`, `spring.jpa.hibernate.use-new-id-generator-mappings`, `server.max-http-header-size`, and `management.metrics.export.*`.
- **Why**: Spring Boot 3 reorganized data and observability namespaces (for example moving Redis under `spring.data.redis.*` and metrics export under `management.<system>.metrics.export.*`).
- **Fix**: Update keys in `application.properties` and `application.yml` to their Spring Boot 3 equivalents (`spring.data.redis.host`, `server.max-http-request-header-size`, etc.).
- **Heuristic caveat**: Checks standard key assignments and YAML `spring.redis` blocks; dynamically constructed property keys are not evaluated.

## SK036-R04 — Dependencies Without a Spring Boot 3 Compatible Version

- **What**: Detects dependencies known to lack Spring Boot 3 / Jakarta EE 9+ support, such as `io.springfox` / `springfox-boot-starter` / `springfox-swagger2` and `spring-cloud-starter-sleuth`.
- **Why**: These libraries compile against `javax.servlet` or retired Spring Boot 2 internals and fail at runtime on Boot 3.
- **Fix**: Migrate Springfox to `org.springdoc:springdoc-openapi-starter-webmvc-ui:2.x` and Spring Cloud Sleuth to Micrometer Tracing (`micrometer-tracing-bridge-brave` or `otel`).
- **Heuristic caveat**: Inspects `pom.xml` and `build.gradle` files for artifact coordinates; transitive dependencies brought by internal BOMs require `mvn dependency:tree` verification.

## SK036-R05 — Java Version Below 17 in Build Configuration

- **What**: Detects `<java.version>`, `<maven.compiler.source>`, `<maven.compiler.target>`, `<maven.compiler.release>`, or Gradle `sourceCompatibility`/`targetCompatibility` set below `17`, as well as pre-2.7 Spring Boot 2.x parent declarations.
- **Why**: Spring Framework 6 and Spring Boot 3 compiled class files require a minimum Java 17 JVM baseline.
- **Fix**: Configure Java 17 or Java 21 in `pom.xml` or `build.gradle` and verify the build under JDK 17+ before bumping Spring Boot to 3.x.
- **Heuristic caveat**: Evaluates literal versions in build files; versions interpolated from parent POM properties outside the repository are not resolved.

## SK036-R06 — JDK `javax.*` Packages That Must NOT Change

- **What**: Detects `import javax.*` statements that belong to the JDK standard library (`javax.crypto`, `javax.sql`, `javax.naming`, `javax.net`, `javax.security.auth`, `javax.xml.crypto`, `javax.management`, `javax.imageio`, `javax.swing`, `javax.transaction.xa`, etc.).
- **Why**: Blind search-and-replace from `javax.` to `jakarta.` breaks JDK classes because `jakarta.crypto` or `jakarta.sql` do not exist.
- **Fix**: Keep these imports as `javax.*`; never rewrite them to `jakarta.*`.
- **Heuristic caveat**: Reported with severity `info` as an audit safeguard when scanning legacy codebases prior to namespace refactoring.

## SK036-R07 — Hibernate 6 Dialect, `@Type`, and ID Generator Changes

- **What**: Detects numbered Hibernate 5 dialects (`PostgreSQL10Dialect`, `MySQL57Dialect`, `MySQL8Dialect`, `Oracle12cDialect`, `SQLServer2012Dialect`) and String-based `@Type(type = ...)` / `@TypeDef` / `@TypeDefs` annotations.
- **Why**: Hibernate ORM 6.x removed versioned dialect classes and replaced String-based `@TypeDef` registrations with `@JdbcTypeCode` and `UserType` implementations.
- **Fix**: Use the unversioned dialect (`org.hibernate.dialect.PostgreSQLDialect`, `MySQLDialect`) or let Spring Boot auto-detect it, and migrate custom types to `@JdbcTypeCode(SqlTypes.JSON)` or Hibernate 6 `UserType<T>`.
- **Heuristic caveat**: Sequence default increment semantics in Hibernate 6 (`allocationSize = 50`) should also be checked against existing database sequences.

## SK036-R08 — Legacy `META-INF/spring.factories` Auto-Configuration

- **What**: Detects `org.springframework.boot.autoconfigure.EnableAutoConfiguration` entries inside `META-INF/spring.factories`.
- **Why**: Spring Boot 3 removed support for loading auto-configurations via `EnableAutoConfiguration` in `spring.factories`.
- **Fix**: Register auto-configuration classes one per line in `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` and annotate them with `@AutoConfiguration`.
- **Heuristic caveat**: Other SPI keys in `spring.factories` (such as `ApplicationListener`) remain valid in Spring Boot 3; only `EnableAutoConfiguration` is flagged.
