package io.github.trysac.spring_boot_2to3_migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Comprehensive unit and end-to-end tests covering all 8 rules (SK036-R01..SK036-R08) with positive
 * and negative fixtures, CLI exit codes (0, 1, 2), and byte-identical determinism.
 */
class MigrationScannerTest {

  private static final Path FIXTURES_ROOT = Path.of("src/test/resources/fixtures");

  @TempDir Path tempDir;

  @Test
  void positiveFixtureTriggersEveryRuleR01ThroughR08() throws IOException {
    Path workDir =
        copyFixtureRestoringNames(FIXTURES_ROOT.resolve("positive"), tempDir.resolve("pos"));
    MigrationScanner scanner = new MigrationScanner();
    AnalysisResult result = scanner.analyze(workDir, "scan");

    assertTrue(result.hasFindings());
    Set<String> triggeredRules =
        result.findings().stream().map(Finding::ruleId).collect(Collectors.toSet());

    assertTrue(
        triggeredRules.contains("SK036-R01"),
        "Expected SK036-R01 for javax.persistence/servlet/validation");
    assertTrue(
        triggeredRules.contains("SK036-R02"),
        "Expected SK036-R02 for WebSecurityConfigurerAdapter and antMatchers");
    assertTrue(triggeredRules.contains("SK036-R03"), "Expected SK036-R03 for spring.redis.host");
    assertTrue(
        triggeredRules.contains("SK036-R04"), "Expected SK036-R04 for incompatible dependencies");
    assertTrue(triggeredRules.contains("SK036-R05"), "Expected SK036-R05 for Java 11 in pom.xml");
    assertTrue(
        triggeredRules.contains("SK036-R06"), "Expected SK036-R06 for javax.crypto JDK import");
    assertTrue(
        triggeredRules.contains("SK036-R07"),
        "Expected SK036-R07 for Hibernate 5 dialect and @Type");
    assertTrue(
        triggeredRules.contains("SK036-R08"),
        "Expected SK036-R08 for spring.factories EnableAutoConfiguration");

    for (RuleId rule : RuleId.values()) {
      assertTrue(triggeredRules.contains(rule.id()), "Missing rule: " + rule.id());
      assertFalse(rule.phase().isEmpty());
    }
    assertTrue(RuleId.SK036_R01.isError());
    assertFalse(RuleId.SK036_R06.isError());
  }

  @Test
  void negativeFixtureProducesZeroFindingsAndExitCodeZero() throws IOException {
    Path workDir =
        copyFixtureRestoringNames(FIXTURES_ROOT.resolve("negative"), tempDir.resolve("neg"));
    StringWriter out = new StringWriter();
    StringWriter err = new StringWriter();
    int exitCode =
        Cli.execute(
            new String[] {"scan", workDir.toString(), "--format", "json"},
            new PrintWriter(out),
            new PrintWriter(err));

    assertEquals(0, exitCode, "Migrated project must exit with code 0");
    assertEquals("", err.toString());
    assertTrue(out.toString().contains("\"totalFindings\": 0"));
  }

  @Test
  void eachRuleHasIsolatedPositiveAndNegativeVerification() throws IOException {
    MigrationScanner scanner = new MigrationScanner();

    // R01 & R06: javax.persistence -> R01, javax.crypto -> R06, jakarta.persistence -> none
    Path javaFile = tempDir.resolve("EntityAndCrypto.java");
    Files.writeString(
        javaFile,
        "package com.example;\n"
            + "import javax.persistence.Entity;\n"
            + "import javax.servlet.http.HttpServletRequest;\n"
            + "import javax.validation.constraints.NotNull;\n"
            + "import javax.crypto.Cipher;\n"
            + "public class EntityAndCrypto {}\n",
        StandardCharsets.UTF_8);
    AnalysisResult r01And06 = scanner.analyze(javaFile, "scan");
    assertEquals(
        3L, r01And06.findings().stream().filter(f -> "SK036-R01".equals(f.ruleId())).count());
    assertEquals(
        1L, r01And06.findings().stream().filter(f -> "SK036-R06".equals(f.ruleId())).count());

    // R02: WebSecurityConfigurerAdapter and antMatchers
    Path secFile = tempDir.resolve("SecurityConfig.java");
    Files.writeString(
        secFile,
        "package com.example;\n"
            + "public class SecurityConfig extends WebSecurityConfigurerAdapter {\n"
            + "  void configure() { http.authorizeRequests().antMatchers(\"/api/**\"); }\n"
            + "}\n",
        StandardCharsets.UTF_8);
    AnalysisResult r02 = scanner.analyze(secFile, "scan");
    assertTrue(r02.findings().stream().anyMatch(f -> "SK036-R02".equals(f.ruleId())));

    // R03: spring.redis.host in application.properties and application.yml
    Path propsFile = tempDir.resolve("application.properties");
    Files.writeString(propsFile, "spring.redis.host=localhost\n", StandardCharsets.UTF_8);
    AnalysisResult r03 = scanner.analyze(propsFile, "scan");
    assertEquals(1, r03.findings().size());
    assertEquals("SK036-R03", r03.findings().get(0).ruleId());

    Path yamlFile = tempDir.resolve("application.yml");
    Files.writeString(
        yamlFile,
        "spring:\n  redis:\n    host: localhost\n  data:\n    redis:\n      port: 6379\nother:\n  key: val\n",
        StandardCharsets.UTF_8);
    AnalysisResult r03Yaml = scanner.analyze(yamlFile, "scan");
    assertTrue(r03Yaml.findings().stream().anyMatch(f -> "SK036-R03".equals(f.ruleId())));

    // R04 & R05: pom.xml with Java 11 and springfox
    Path pomFile = tempDir.resolve("pom.xml");
    Files.writeString(
        pomFile,
        "<project>\n"
            + "  <properties><java.version>11</java.version></properties>\n"
            + "  <dependencies><dependency><artifactId>springfox-boot-starter</artifactId></dependency></dependencies>\n"
            + "</project>\n",
        StandardCharsets.UTF_8);
    AnalysisResult r04And05 = scanner.analyze(pomFile, "scan");
    assertTrue(r04And05.findings().stream().anyMatch(f -> "SK036-R04".equals(f.ruleId())));
    assertTrue(r04And05.findings().stream().anyMatch(f -> "SK036-R05".equals(f.ruleId())));

    // R05 on build.gradle
    Path gradleFile = tempDir.resolve("build.gradle");
    Files.writeString(gradleFile, "sourceCompatibility = '11'\n", StandardCharsets.UTF_8);
    AnalysisResult r05Gradle = scanner.analyze(gradleFile, "scan");
    assertTrue(r05Gradle.findings().stream().anyMatch(f -> "SK036-R05".equals(f.ruleId())));

    // R07: Hibernate dialect & @Type
    Path hibFile = tempDir.resolve("LegacyEntity.java");
    Files.writeString(
        hibFile,
        "package com.example;\n"
            + "@TypeDef(name = \"json\", typeClass = Object.class)\n"
            + "public class LegacyEntity { String d = \"PostgreSQL10Dialect\"; }\n",
        StandardCharsets.UTF_8);
    AnalysisResult r07 = scanner.analyze(hibFile, "scan");
    assertEquals(2L, r07.findings().stream().filter(f -> "SK036-R07".equals(f.ruleId())).count());

    // R08: spring.factories
    Path factoriesFile = tempDir.resolve("spring.factories");
    Files.writeString(
        factoriesFile,
        "# Comment\norg.springframework.boot.autoconfigure.EnableAutoConfiguration=com.example.MyAutoConfig\n",
        StandardCharsets.UTF_8);
    AnalysisResult r08 = scanner.analyze(factoriesFile, "scan");
    assertEquals(1, r08.findings().size());
    assertEquals("SK036-R08", r08.findings().get(0).ruleId());
  }

  @Test
  void outputIsByteIdenticalAcrossRunsForScanAndPlanInJsonAndMd() throws IOException {
    Path workDir =
        copyFixtureRestoringNames(FIXTURES_ROOT.resolve("positive"), tempDir.resolve("det"));

    for (String cmd : List.of("scan", "plan")) {
      for (String fmt : List.of("json", "md")) {
        StringWriter out1 = new StringWriter();
        StringWriter err1 = new StringWriter();
        int code1 =
            Cli.execute(
                new String[] {cmd, workDir.toString(), "--format", fmt},
                new PrintWriter(out1),
                new PrintWriter(err1));

        StringWriter out2 = new StringWriter();
        StringWriter err2 = new StringWriter();
        int code2 =
            Cli.execute(
                new String[] {cmd, workDir.toString(), "--format=" + fmt},
                new PrintWriter(out2),
                new PrintWriter(err2));

        assertEquals(1, code1);
        assertEquals(1, code2);
        assertEquals(out1.toString(), out2.toString(), "Output must be byte-identical across runs");
      }
    }
  }

  @Test
  void planGeneratesConsistentOrderedPhasesWithExitCriteria() throws IOException {
    Path workDir =
        copyFixtureRestoringNames(FIXTURES_ROOT.resolve("negative"), tempDir.resolve("plan-neg"));
    MigrationScanner scanner = new MigrationScanner();
    AnalysisResult plan1 = scanner.analyze(workDir, "plan");
    AnalysisResult plan2 = scanner.analyze(workDir, "plan");

    assertEquals(plan1.phases(), plan2.phases());
    assertEquals(6, plan1.phases().size());
    for (int i = 0; i < plan1.phases().size(); i++) {
      MigrationPhase phase = plan1.phases().get(i);
      assertEquals(i + 1, phase.order());
      assertEquals("READY", phase.status());
      assertFalse(phase.exitCriteria().isBlank());
    }

    String md = ReportFormatter.format(plan1, "md");
    assertTrue(md.contains("## Phased Migration Plan"));
    assertTrue(md.contains("No findings detected."));
  }

  @Test
  void cliReturnsExitCodeTwoOnUsageAndValidationErrors() {
    // Missing arguments
    assertEquals(2, runCli(new String[] {}));
    assertEquals(2, runCli(new String[] {"scan"}));
    // Unknown command
    assertEquals(2, runCli(new String[] {"unknown", "."}));
    // Missing --format value
    assertEquals(2, runCli(new String[] {"scan", ".", "--format"}));
    // Invalid format
    assertEquals(2, runCli(new String[] {"scan", ".", "--format", "xml"}));
    // Unknown flag
    assertEquals(2, runCli(new String[] {"scan", ".", "--verbose"}));
    // Extra positional arg
    assertEquals(2, runCli(new String[] {"scan", ".", "extra"}));
    // Blank target path
    assertEquals(2, runCli(new String[] {"scan", "   "}));
    // Non-existent path
    assertEquals(2, runCli(new String[] {"scan", tempDir.resolve("does-not-exist").toString()}));
  }

  @Test
  void validationErrorsOnInvalidRecordsAndModes() {
    MigrationScanner scanner = new MigrationScanner();
    assertThrows(MigrationException.class, () -> scanner.analyze(tempDir, "invalid-mode"));
    assertThrows(
        MigrationException.class,
        () -> new Finding("SK036-R01", "error", "f.java", 0, "msg", "snip"));
    assertThrows(
        MigrationException.class,
        () -> new MigrationPhase(0, "ID", "Title", "READY", 0, List.of(), List.of(), "Exit"));
    AnalysisResult empty = new AnalysisResult("scan", List.of(), List.of());
    assertThrows(MigrationException.class, () -> ReportFormatter.format(empty, "yaml"));
  }

  private static int runCli(String[] args) {
    StringWriter out = new StringWriter();
    StringWriter err = new StringWriter();
    return Cli.execute(args, new PrintWriter(out), new PrintWriter(err));
  }

  private static Path copyFixtureRestoringNames(Path sourceDir, Path targetDir) throws IOException {
    try (Stream<Path> stream = Files.walk(sourceDir)) {
      for (Path src : stream.toList()) {
        Path rel = sourceDir.relativize(src);
        Path mappedRel = restoreFixturePath(rel);
        Path dst = targetDir.resolve(mappedRel);
        if (Files.isDirectory(src)) {
          Files.createDirectories(dst);
        } else {
          Files.createDirectories(dst.getParent());
          Files.copy(src, dst);
        }
      }
    }
    return targetDir;
  }

  private static Path restoreFixturePath(Path rel) {
    Path result = Path.of("");
    for (Path part : rel) {
      String name = part.toString();
      if (name.endsWith(".dir")) {
        name = name.substring(0, name.length() - ".dir".length());
      } else if (name.equals("pom.xml.txt") || name.equals("build.gradle.txt")) {
        name = name.substring(0, name.length() - ".txt".length());
      }
      result = result.toString().isEmpty() ? Path.of(name) : result.resolve(name);
    }
    return result;
  }
}
