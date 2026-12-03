package io.github.trysac.spring_boot_2to3_migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.constraints.AlphaChars;
import net.jqwik.api.constraints.IntRange;
import net.jqwik.api.constraints.StringLength;

/** Property-based tests for text normalization and deterministic report formatting. */
class TextPropertiesTest {

  @Property
  void normalizedTextIsIdempotent(
      @ForAll @AlphaChars @StringLength(min = 1, max = 100) String value) {
    String once = Text.normalize(value);
    String twice = Text.normalize(once);
    assertEquals(once, twice);
  }

  @Property
  void reportFormatterProducesDeterministicOutputAcrossRuns(
      @ForAll @AlphaChars @StringLength(min = 1, max = 30) String message,
      @ForAll @IntRange(min = 1, max = 500) int line) {
    Finding finding =
        new Finding("SK036-R01", "error", "src/App.java", line, message, "import javax.servlet.*;");
    MigrationPhase phase =
        new MigrationPhase(
            1,
            "PHASE-1",
            "Phase 1: Java 17 Baseline",
            "PENDING",
            1,
            List.of("SK036-R05"),
            List.of("Upgrade JDK"),
            "Build passes");
    AnalysisResult result = new AnalysisResult("scan", List.of(finding), List.of(phase));

    String json1 = ReportFormatter.format(result, "json");
    String json2 = ReportFormatter.format(result, "json");
    assertEquals(json1, json2);

    String md1 = ReportFormatter.format(result, "md");
    String md2 = ReportFormatter.format(result, "md");
    assertEquals(md1, md2);
    assertTrue(md1.contains("SK036-R01"));
  }
}
