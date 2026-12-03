package io.github.trysac.spring_boot_2to3_migration;

/**
 * Rule identifiers for Spring Boot 2 to 3 migration checks.
 *
 * <ul>
 *   <li>{@link #SK036_R01}: javax.* imports migratable to jakarta.*
 *   <li>{@link #SK036_R02}: WebSecurityConfigurerAdapter and antMatchers
 *   <li>{@link #SK036_R03}: Renamed or removed properties (e.g. spring.redis.*)
 *   <li>{@link #SK036_R04}: Dependencies without a Spring Boot 3 compatible version
 *   <li>{@link #SK036_R05}: Java version below 17 in build configuration
 *   <li>{@link #SK036_R06}: JDK javax.* imports that must NOT be migrated to jakarta.*
 *   <li>{@link #SK036_R07}: Hibernate 6 dialect, @Type and sequence/id generator changes
 *   <li>{@link #SK036_R08}: Legacy spring.factories EnableAutoConfiguration registration
 * </ul>
 */
public enum RuleId {
  /** Imports from javax.* that moved to jakarta.* in Spring Boot 3 / Jakarta EE 9+. */
  SK036_R01("SK036-R01", "error", "Phase 4: Jakarta EE 9/10 Namespace"),

  /** Removed Spring Security 6 patterns such as WebSecurityConfigurerAdapter and antMatchers. */
  SK036_R02("SK036-R02", "error", "Phase 5: Spring Security 6"),

  /** Renamed or removed Spring Boot 3 configuration properties such as spring.redis.*. */
  SK036_R03("SK036-R03", "error", "Phase 3: Configuration & Third-Party Dependencies"),

  /** Third-party dependencies lacking a direct Spring Boot 3 compatible artifact. */
  SK036_R04("SK036-R04", "error", "Phase 3: Configuration & Third-Party Dependencies"),

  /** Build configuration targeting a Java version older than 17. */
  SK036_R05("SK036-R05", "error", "Phase 1: Java 17 Baseline"),

  /** JDK-bundled javax.* packages (e.g. javax.crypto) that must remain javax.*. */
  SK036_R06("SK036-R06", "info", "Phase 4: Jakarta EE 9/10 Namespace"),

  /** Hibernate 6 breaking usages: numbered dialects, String @Type, @TypeDef. */
  SK036_R07("SK036-R07", "error", "Phase 6: Hibernate 6 & Persistence"),

  /** Legacy META-INF/spring.factories using EnableAutoConfiguration. */
  SK036_R08("SK036-R08", "error", "Phase 2: Spring Boot 2.7 Bridge & AutoConfiguration");

  private final String id;
  private final String severity;
  private final String phase;

  RuleId(String id, String severity, String phase) {
    this.id = id;
    this.severity = severity;
    this.phase = phase;
  }

  /**
   * Returns the canonical hyphenated rule identifier (for example {@code "SK036-R01"}).
   *
   * @return rule identifier
   */
  public String id() {
    return id;
  }

  /**
   * Returns the severity level ({@code "error"} or {@code "info"}).
   *
   * @return severity string
   */
  public String severity() {
    return severity;
  }

  /**
   * Returns the migration phase associated with this rule.
   *
   * @return phase name
   */
  public String phase() {
    return phase;
  }

  /**
   * Returns whether a finding of this rule blocks migration completion (exits with status 1 when
   * present as an actionable migration item or audit finding).
   *
   * @return true if this rule is an error-level migration blocker
   */
  public boolean isError() {
    return "error".equals(severity);
  }
}
