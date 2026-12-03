# Spring Boot 2 to 3 Equivalence Checklist (Lite)

## 1. Namespace Migration (`SK036-R01` vs `SK036-R06`)

| Legacy Package (`javax.*`) | Spring Boot 3 Action | Target Package |
|---|---|---|
| `javax.persistence.*` | Migrate (`SK036-R01`) | `jakarta.persistence.*` |
| `javax.servlet.*` | Migrate (`SK036-R01`) | `jakarta.servlet.*` |
| `javax.validation.*` | Migrate (`SK036-R01`) | `jakarta.validation.*` |
| `javax.annotation.*` | Migrate (`SK036-R01`) | `jakarta.annotation.*` |
| `javax.transaction.*` (excluding `xa`) | Migrate (`SK036-R01`) | `jakarta.transaction.*` |
| `javax.inject.*` | Migrate (`SK036-R01`) | `jakarta.inject.*` |
| `javax.mail.*` | Migrate (`SK036-R01`) | `jakarta.mail.*` |
| `javax.jms.*` | Migrate (`SK036-R01`) | `jakarta.jms.*` |
| `javax.xml.bind.*` | Migrate (`SK036-R01`) | `jakarta.xml.bind.*` |
| `javax.crypto.*` | Keep JDK (`SK036-R06`) | `javax.crypto.*` (Do NOT change) |
| `javax.sql.*` | Keep JDK (`SK036-R06`) | `javax.sql.*` (Do NOT change) |
| `javax.naming.*` | Keep JDK (`SK036-R06`) | `javax.naming.*` (Do NOT change) |
| `javax.net.*` | Keep JDK (`SK036-R06`) | `javax.net.*` (Do NOT change) |
| `javax.transaction.xa.*` | Keep JDK (`SK036-R06`) | `javax.transaction.xa.*` (Do NOT change) |

## 2. Spring Security 6 Equivalences (`SK036-R02`)

| Spring Security 5 (Boot 2) | Spring Security 6 (Boot 3) |
|---|---|
| `extends WebSecurityConfigurerAdapter` | `@Bean public SecurityFilterChain filterChain(HttpSecurity http)` |
| `@EnableGlobalMethodSecurity(prePostEnabled = true)` | `@EnableMethodSecurity` |
| `http.authorizeRequests()` | `http.authorizeHttpRequests(auth -> ...)` |
| `.antMatchers("/api/**")` | `.requestMatchers("/api/**")` |
| `.mvcMatchers("/admin/**")` | `.requestMatchers("/admin/**")` |
| `.regexMatchers(".*")` | `.requestMatchers(RegexRequestMatcher.regexMatcher(".*"))` |
