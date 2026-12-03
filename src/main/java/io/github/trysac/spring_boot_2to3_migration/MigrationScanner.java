package io.github.trysac.spring_boot_2to3_migration;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Deterministic static analyzer for Spring Boot 2 to 3 migration blockers and advisories.
 *
 * <p>Enforces strict bounds on file size, directory recursion depth, and total scanned files.
 */
public final class MigrationScanner {

  /** Maximum size in bytes of any single file to inspect (2 MiB). */
  public static final long MAX_FILE_BYTES = 2L * 1024L * 1024L;

  /** Maximum directory traversal depth. */
  public static final int MAX_DEPTH = 32;

  /** Maximum number of files inspected in a single scan. */
  public static final int MAX_FILES = 5_000;

  private static final Set<String> MIGRATABLE_JAVAX_PREFIXES =
      Set.of(
          "javax.persistence",
          "javax.servlet",
          "javax.validation",
          "javax.annotation",
          "javax.transaction",
          "javax.inject",
          "javax.ws.rs",
          "javax.mail",
          "javax.jms",
          "javax.xml.bind",
          "javax.jws",
          "javax.activation",
          "javax.Batch",
          "javax.decorator",
          "javax.el",
          "javax.enterprise",
          "javax.faces",
          "javax.interceptor",
          "javax.json",
          "javax.security.auth.message",
          "javax.security.enterprise",
          "javax.security.jacc",
          "javax.websocket");

  private static final Set<String> JDK_JAVAX_PREFIXES =
      Set.of(
          "javax.crypto",
          "javax.sql",
          "javax.naming",
          "javax.net",
          "javax.security.auth",
          "javax.security.cert",
          "javax.security.sasl",
          "javax.xml.crypto",
          "javax.xml.datatype",
          "javax.xml.namespace",
          "javax.xml.parsers",
          "javax.xml.stream",
          "javax.xml.transform",
          "javax.xml.validation",
          "javax.xml.xpath",
          "javax.management",
          "javax.imageio",
          "javax.print",
          "javax.rmi",
          "javax.script",
          "javax.sound",
          "javax.swing",
          "javax.tools",
          "javax.accessibility",
          "javax.lang.model",
          "javax.transaction.xa");

  private static final Pattern IMPORT_JAVAX_PATTERN =
      Pattern.compile("^\\s*import\\s+(?:static\\s+)?(javax\\.[a-zA-Z0-9_.]+?)\\s*(?:;|\\s|$)");

  private static final Pattern R02_SECURITY_PATTERN =
      Pattern.compile(
          "\\b(WebSecurityConfigurerAdapter|EnableGlobalMethodSecurity|antMatchers|mvcMatchers|regexMatchers|authorizeRequests)\\b");

  private static final Pattern R03_PROP_LINE_PATTERN =
      Pattern.compile(
          "^\\s*(spring\\.redis\\.[a-zA-Z0-9_.-]+"
              + "|spring\\.metrics\\.[a-zA-Z0-9_.-]+"
              + "|spring\\.jpa\\.hibernate\\.use-new-id-generator-mappings"
              + "|server\\.max-http-header-size"
              + "|spring\\.Mandrill\\.[a-zA-Z0-9_.-]+"
              + "|management\\.metrics\\.export\\.[a-zA-Z0-9_.-]+)"
              + "\\s*[:=]");

  private static final Pattern R04_INCOMPATIBLE_DEP_PATTERN =
      Pattern.compile(
          "(io\\.springfox|springfox-boot-starter|springfox-swagger2"
              + "|org\\.apache\\.johnzon"
              + "|ehcache\\s*<\\s*/artifactId>"
              + "|<artifactId>\\s*spring-cloud-starter-sleuth\\s*</artifactId>"
              + "|spring-cloud-starter-sleuth)");

  private static final Pattern R05_MAVEN_JAVA_VERSION =
      Pattern.compile(
          "<(?:java\\.version|maven\\.compiler\\.source|maven\\.compiler\\.target|maven\\.compiler\\.release)>"
              + "\\s*(1\\.[5-8]|[5-9]|1[0-6])\\s*</");

  private static final Pattern R05_GRADLE_JAVA_VERSION =
      Pattern.compile(
          "(?:sourceCompatibility|targetCompatibility|JavaVersion\\.VERSION_)"
              + "\\s*[=:]?\\s*['\"]?(1_[5-8]|1\\.[5-8]|[89]|1[0-6])['\"]?\\b");

  private static final Pattern R05_SPRING_BOOT_2_PARENT =
      Pattern.compile("spring-boot-starter-parent.*2\\.[0-6]\\.[0-9]+");

  private static final Pattern R07_HIBERNATE_DIALECT =
      Pattern.compile(
          "\\b(PostgreSQL(?:81|82|9|91|92|93|94|95|10)Dialect"
              + "|MySQL(?:5|55|57|8)Dialect"
              + "|MySQL5InnoDBDialect"
              + "|Oracle(?:8i|9i|10g|12c)Dialect"
              + "|SQLServer(?:2005|2008|2012|2016)Dialect"
              + "|H2Dialect\\b.*use-new-id-generator-mappings)");

  private static final Pattern R07_HIBERNATE_TYPE =
      Pattern.compile(
          "(@TypeDefs?|@Type\\s*\\(\\s*type\\s*=|org\\.hibernate\\.annotations\\.TypeDef)");

  private static final Pattern R08_SPRING_FACTORIES_AUTOCONFIG =
      Pattern.compile("org\\.springframework\\.boot\\.autoconfigure\\.EnableAutoConfiguration");

  /** Creates a new scanner instance. */
  public MigrationScanner() {}

  /**
   * Scans a file or directory tree and builds both findings and the phased migration plan.
   *
   * @param root path to a file or directory
   * @param mode {@code "scan"} or {@code "plan"}
   * @return deterministic analysis result
   * @throws MigrationException if the path does not exist, cannot be read, or exceeds limits
   */
  public AnalysisResult analyze(Path root, String mode) {
    Objects.requireNonNull(root, "root");
    Objects.requireNonNull(mode, "mode");
    if (!"scan".equals(mode) && !"plan".equals(mode)) {
      throw new MigrationException("INVALID_MODE", "mode must be 'scan' or 'plan'");
    }
    if (!Files.exists(root)) {
      throw new MigrationException("PATH_NOT_FOUND", "path does not exist: " + root);
    }

    List<Path> files = collectFiles(root);
    List<Finding> findings = new ArrayList<>();
    for (Path file : files) {
      String relPath = relativePosixPath(root, file);
      inspectFile(file, relPath, findings);
    }
    Collections.sort(findings);
    List<MigrationPhase> phases = buildPhases(findings);
    return new AnalysisResult(mode, findings, phases);
  }

  private List<Path> collectFiles(Path root) {
    if (Files.isRegularFile(root)) {
      return List.of(root);
    }
    List<Path> collected = new ArrayList<>();
    try (Stream<Path> stream = Files.walk(root, MAX_DEPTH)) {
      stream
          .filter(Files::isRegularFile)
          .filter(p -> !isIgnoredPath(root, p))
          .forEach(collected::add);
    } catch (IOException e) {
      throw new MigrationException("IO_ERROR", "failed to walk path: " + e.getMessage(), e);
    }
    if (collected.size() > MAX_FILES) {
      throw new MigrationException(
          "TOO_MANY_FILES", "directory exceeds maximum file count of " + MAX_FILES);
    }
    collected.sort((a, b) -> relativePosixPath(root, a).compareTo(relativePosixPath(root, b)));
    return collected;
  }

  private static boolean isIgnoredPath(Path root, Path file) {
    Path rel = root.equals(file) ? file.getFileName() : root.relativize(file);
    for (Path part : rel) {
      String name = part.toString();
      if (".git".equals(name)
          || "target".equals(name)
          || "build".equals(name)
          || "node_modules".equals(name)
          || ".gradle".equals(name)) {
        return true;
      }
    }
    return false;
  }

  private static String relativePosixPath(Path root, Path file) {
    if (root.equals(file)) {
      Path fileName = file.getFileName();
      return fileName == null ? file.toString().replace('\\', '/') : fileName.toString();
    }
    return root.relativize(file).toString().replace('\\', '/');
  }

  private void inspectFile(Path file, String relPath, List<Finding> findings) {
    long size;
    try {
      size = Files.size(file);
    } catch (IOException e) {
      throw new MigrationException("IO_ERROR", "cannot stat file: " + relPath, e);
    }
    if (size > MAX_FILE_BYTES) {
      throw new MigrationException("FILE_TOO_LARGE", "file exceeds maximum size limit: " + relPath);
    }
    String lowerName = relPath.toLowerCase(Locale.ROOT);
    if (!isSupportedFile(lowerName)) {
      return;
    }
    List<String> lines;
    try {
      lines = Files.readAllLines(file, StandardCharsets.UTF_8);
    } catch (IOException e) {
      return;
    }

    if (lowerName.endsWith(".java") || lowerName.endsWith(".kt")) {
      inspectJavaOrKotlin(relPath, lines, findings);
    } else if (isBuildFile(lowerName)) {
      inspectBuildFile(relPath, lines, findings);
    } else if (isPropertiesOrYamlFile(lowerName)) {
      inspectPropertiesOrYaml(relPath, lines, findings);
    } else if (lowerName.endsWith("spring.factories")
        || lowerName.endsWith("spring.factories.txt")) {
      inspectSpringFactories(relPath, lines, findings);
    }
  }

  private static boolean isSupportedFile(String lowerName) {
    return lowerName.endsWith(".java")
        || lowerName.endsWith(".kt")
        || isBuildFile(lowerName)
        || isPropertiesOrYamlFile(lowerName)
        || lowerName.endsWith("spring.factories")
        || lowerName.endsWith("spring.factories.txt");
  }

  private static boolean isBuildFile(String lowerName) {
    return lowerName.endsWith("pom.xml")
        || lowerName.endsWith("pom.xml.txt")
        || lowerName.endsWith("build.gradle")
        || lowerName.endsWith("build.gradle.txt")
        || lowerName.endsWith("build.gradle.kts")
        || lowerName.endsWith("build.gradle.kts.txt");
  }

  private static boolean isPropertiesOrYamlFile(String lowerName) {
    return lowerName.endsWith(".properties")
        || lowerName.endsWith(".yml")
        || lowerName.endsWith(".yaml");
  }

  private void inspectJavaOrKotlin(String relPath, List<String> lines, List<Finding> findings) {
    for (int i = 0; i < lines.size(); i++) {
      int lineNum = i + 1;
      String line = lines.get(i);
      String trimmed = line.strip();
      if (trimmed.startsWith("//") || trimmed.startsWith("*") || trimmed.startsWith("/*")) {
        continue;
      }

      Matcher importMatcher = IMPORT_JAVAX_PATTERN.matcher(line);
      if (importMatcher.find()) {
        String imported = importMatcher.group(1);
        if (matchesAnyPrefix(imported, JDK_JAVAX_PREFIXES)) {
          findings.add(
              new Finding(
                  RuleId.SK036_R06.id(),
                  RuleId.SK036_R06.severity(),
                  relPath,
                  lineNum,
                  "JDK package '" + imported + "' belongs to Java SE; do NOT migrate to jakarta.*",
                  truncateSnippet(trimmed)));
        } else if (matchesAnyPrefix(imported, MIGRATABLE_JAVAX_PREFIXES)) {
          String jakartaTarget = "jakarta." + imported.substring("javax.".length());
          findings.add(
              new Finding(
                  RuleId.SK036_R01.id(),
                  RuleId.SK036_R01.severity(),
                  relPath,
                  lineNum,
                  "Replace '" + imported + "' with '" + jakartaTarget + "' for Spring Boot 3",
                  truncateSnippet(trimmed)));
        }
      }

      Matcher secMatcher = R02_SECURITY_PATTERN.matcher(line);
      if (secMatcher.find()) {
        String token = secMatcher.group(1);
        findings.add(
            new Finding(
                RuleId.SK036_R02.id(),
                RuleId.SK036_R02.severity(),
                relPath,
                lineNum,
                "Spring Security 6 removed or replaced '"
                    + token
                    + "'; use SecurityFilterChain bean, @EnableMethodSecurity, and requestMatchers",
                truncateSnippet(trimmed)));
      }

      Matcher hibDialect = R07_HIBERNATE_DIALECT.matcher(line);
      if (hibDialect.find()) {
        findings.add(
            new Finding(
                RuleId.SK036_R07.id(),
                RuleId.SK036_R07.severity(),
                relPath,
                lineNum,
                "Hibernate 6 removed version-specific dialect '"
                    + hibDialect.group(1)
                    + "'; use generic dialect (e.g. PostgreSQLDialect, MySQLDialect)",
                truncateSnippet(trimmed)));
      }

      Matcher hibType = R07_HIBERNATE_TYPE.matcher(line);
      if (hibType.find()) {
        findings.add(
            new Finding(
                RuleId.SK036_R07.id(),
                RuleId.SK036_R07.severity(),
                relPath,
                lineNum,
                "Hibernate 6 removed String-based @Type/@TypeDef; use @JdbcTypeCode or UserType class",
                truncateSnippet(trimmed)));
      }
    }
  }

  private void inspectBuildFile(String relPath, List<String> lines, List<Finding> findings) {
    for (int i = 0; i < lines.size(); i++) {
      int lineNum = i + 1;
      String line = lines.get(i);
      String trimmed = line.strip();

      Matcher mavenJava = R05_MAVEN_JAVA_VERSION.matcher(line);
      if (mavenJava.find()) {
        String ver = mavenJava.group(1);
        findings.add(
            new Finding(
                RuleId.SK036_R05.id(),
                RuleId.SK036_R05.severity(),
                relPath,
                lineNum,
                "Spring Boot 3 requires Java 17 or higher (found Java " + ver + ")",
                truncateSnippet(trimmed)));
      }

      Matcher gradleJava = R05_GRADLE_JAVA_VERSION.matcher(line);
      if (gradleJava.find()) {
        String ver = gradleJava.group(1);
        findings.add(
            new Finding(
                RuleId.SK036_R05.id(),
                RuleId.SK036_R05.severity(),
                relPath,
                lineNum,
                "Spring Boot 3 requires Java 17 or higher (found Java " + ver + ")",
                truncateSnippet(trimmed)));
      }

      Matcher boot2Parent = R05_SPRING_BOOT_2_PARENT.matcher(line);
      if (boot2Parent.find()) {
        findings.add(
            new Finding(
                RuleId.SK036_R05.id(),
                RuleId.SK036_R05.severity(),
                relPath,
                lineNum,
                "Upgrade to Spring Boot 2.7.x bridge first, then 3.x with Java 17+ baseline",
                truncateSnippet(trimmed)));
      }

      Matcher depMatcher = R04_INCOMPATIBLE_DEP_PATTERN.matcher(line);
      if (depMatcher.find()) {
        String dep = depMatcher.group(1).strip();
        findings.add(
            new Finding(
                RuleId.SK036_R04.id(),
                RuleId.SK036_R04.severity(),
                relPath,
                lineNum,
                "Dependency '"
                    + dep
                    + "' is incompatible with Spring Boot 3; migrate to a Jakarta EE 9+ replacement (e.g. springdoc-openapi-starter-webmvc-ui or Micrometer Tracing)",
                truncateSnippet(trimmed)));
      }
    }
  }

  private void inspectPropertiesOrYaml(String relPath, List<String> lines, List<Finding> findings) {
    boolean inSpringBlock = false;
    boolean inRedisUnderSpring = false;
    for (int i = 0; i < lines.size(); i++) {
      int lineNum = i + 1;
      String line = lines.get(i);
      String trimmed = line.strip();
      if (trimmed.isEmpty() || trimmed.startsWith("#")) {
        continue;
      }

      Matcher propMatcher = R03_PROP_LINE_PATTERN.matcher(line);
      if (propMatcher.find()) {
        String key = propMatcher.group(1);
        findings.add(
            new Finding(
                RuleId.SK036_R03.id(),
                RuleId.SK036_R03.severity(),
                relPath,
                lineNum,
                "Property '"
                    + key
                    + "' was renamed or removed in Spring Boot 3 (e.g. use 'spring.data.redis.*' or 'server.max-http-request-header-size')",
                truncateSnippet(trimmed)));
      }

      if (relPath.endsWith(".yml") || relPath.endsWith(".yaml")) {
        if (line.matches("^spring:\\s*$")) {
          inSpringBlock = true;
          inRedisUnderSpring = false;
        } else if (line.matches("^[a-zA-Z0-9_-]+:\\s*$") && !line.startsWith(" ")) {
          inSpringBlock = false;
          inRedisUnderSpring = false;
        } else if (inSpringBlock && line.matches("^\\s{2}redis:\\s*$")) {
          inRedisUnderSpring = true;
          findings.add(
              new Finding(
                  RuleId.SK036_R03.id(),
                  RuleId.SK036_R03.severity(),
                  relPath,
                  lineNum,
                  "YAML section 'spring.redis' moved to 'spring.data.redis' in Spring Boot 3",
                  truncateSnippet(trimmed)));
        } else if (inRedisUnderSpring && line.matches("^\\s{2}[a-zA-Z0-9_-]+:\\s*$")) {
          inRedisUnderSpring = false;
        }
      }

      Matcher hibMatcher = R07_HIBERNATE_DIALECT.matcher(line);
      if (hibMatcher.find()) {
        findings.add(
            new Finding(
                RuleId.SK036_R07.id(),
                RuleId.SK036_R07.severity(),
                relPath,
                lineNum,
                "Hibernate 6 removed version-specific dialect '"
                    + hibMatcher.group(1)
                    + "'; use generic dialect (e.g. org.hibernate.dialect.PostgreSQLDialect)",
                truncateSnippet(trimmed)));
      }
    }
  }

  private void inspectSpringFactories(String relPath, List<String> lines, List<Finding> findings) {
    for (int i = 0; i < lines.size(); i++) {
      int lineNum = i + 1;
      String line = lines.get(i);
      String trimmed = line.strip();
      if (trimmed.isEmpty() || trimmed.startsWith("#")) {
        continue;
      }
      if (R08_SPRING_FACTORIES_AUTOCONFIG.matcher(line).find()) {
        findings.add(
            new Finding(
                RuleId.SK036_R08.id(),
                RuleId.SK036_R08.severity(),
                relPath,
                lineNum,
                "Spring Boot 3 removed EnableAutoConfiguration from META-INF/spring.factories; migrate to META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports",
                truncateSnippet(trimmed)));
      }
    }
  }

  private static boolean matchesAnyPrefix(String imported, Set<String> prefixes) {
    for (String prefix : prefixes) {
      if (imported.equals(prefix) || imported.startsWith(prefix + ".")) {
        return true;
      }
    }
    return false;
  }

  private static String truncateSnippet(String snippet) {
    if (snippet.length() <= 120) {
      return snippet;
    }
    return snippet.substring(0, 120);
  }

  private static List<MigrationPhase> buildPhases(List<Finding> findings) {
    int r05 = countByRule(findings, RuleId.SK036_R05.id());
    int r08 = countByRule(findings, RuleId.SK036_R08.id());
    int r03And04 =
        countByRule(findings, RuleId.SK036_R03.id()) + countByRule(findings, RuleId.SK036_R04.id());
    int r01And06 =
        countByRule(findings, RuleId.SK036_R01.id()) + countByRule(findings, RuleId.SK036_R06.id());
    int r02 = countByRule(findings, RuleId.SK036_R02.id());
    int r07 = countByRule(findings, RuleId.SK036_R07.id());

    return List.of(
        new MigrationPhase(
            1,
            "PHASE-1-JAVA17",
            "Phase 1: Java 17 Baseline",
            r05 > 0 ? "PENDING" : "READY",
            r05,
            List.of("SK036-R05"),
            List.of(
                "Set java.version / maven.compiler.release or Gradle toolchain to 17 or 21.",
                "Run the full build and test suite under JDK 17+ while still on Spring Boot 2.x."),
            "Build and tests pass on JDK 17+ with zero SK036-R05 findings."),
        new MigrationPhase(
            2,
            "PHASE-2-BOOT27-BRIDGE",
            "Phase 2: Spring Boot 2.7 Bridge & AutoConfiguration",
            r08 > 0 ? "PENDING" : "READY",
            r08,
            List.of("SK036-R08"),
            List.of(
                "Upgrade to Spring Boot 2.7.x latest patch first if on 2.0-2.6.",
                "Move EnableAutoConfiguration entries from META-INF/spring.factories to META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports."),
            "Application starts cleanly on Boot 2.7+ with zero SK036-R08 findings."),
        new MigrationPhase(
            3,
            "PHASE-3-DEPS-AND-PROPS",
            "Phase 3: Configuration & Third-Party Dependencies",
            r03And04 > 0 ? "PENDING" : "READY",
            r03And04,
            List.of("SK036-R03", "SK036-R04"),
            List.of(
                "Replace Springfox with springdoc-openapi-starter-webmvc-ui 2.x and Sleuth with Micrometer Tracing.",
                "Rename deprecated properties (e.g. spring.redis.* to spring.data.redis.*)."),
            "All third-party dependencies resolve Jakarta-compatible versions and zero SK036-R03/SK036-R04 findings remain."),
        new MigrationPhase(
            4,
            "PHASE-4-JAKARTA-NAMESPACE",
            "Phase 4: Jakarta EE 9/10 Namespace",
            r01And06 > 0 ? "PENDING" : "READY",
            r01And06,
            List.of("SK036-R01", "SK036-R06"),
            List.of(
                "Bump spring-boot-starter-parent / plugin to 3.x.",
                "Migrate Jakarta EE imports (javax.persistence, javax.servlet, javax.validation, etc.) to jakarta.*.",
                "Preserve JDK-owned javax.* packages (javax.crypto, javax.sql, javax.naming, etc.) untouched."),
            "Zero SK036-R01 findings and all SK036-R06 JDK imports verified intact."),
        new MigrationPhase(
            5,
            "PHASE-5-SPRING-SECURITY-6",
            "Phase 5: Spring Security 6",
            r02 > 0 ? "PENDING" : "READY",
            r02,
            List.of("SK036-R02"),
            List.of(
                "Replace WebSecurityConfigurerAdapter subclasses with @Bean SecurityFilterChain and AuthenticationManager.",
                "Replace authorizeRequests()/antMatchers()/mvcMatchers() with authorizeHttpRequests() and requestMatchers().",
                "Replace @EnableGlobalMethodSecurity with @EnableMethodSecurity."),
            "Security configuration compiles and integration tests pass with zero SK036-R02 findings."),
        new MigrationPhase(
            6,
            "PHASE-6-HIBERNATE-6",
            "Phase 6: Hibernate 6 & Persistence",
            r07 > 0 ? "PENDING" : "READY",
            r07,
            List.of("SK036-R07"),
            List.of(
                "Remove numbered Hibernate dialects or replace with unversioned dialects (PostgreSQLDialect, MySQLDialect).",
                "Replace String-based @Type and @TypeDef annotations with @JdbcTypeCode or UserType classes.",
                "Verify sequence allocation size and ID generator mappings against existing database schemas."),
            "JPA schema validation and persistence tests pass with zero SK036-R07 findings."));
  }

  private static int countByRule(List<Finding> findings, String ruleId) {
    int count = 0;
    for (Finding f : findings) {
      if (f.ruleId().equals(ruleId)) {
        count++;
      }
    }
    return count;
  }
}
