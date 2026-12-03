package io.github.trysac.spring_boot_2to3_migration;

import java.util.Comparator;
import java.util.Objects;

/**
 * An individual migration finding detected in a file.
 *
 * @param ruleId rule identifier
 * @param severity severity string ({@code "error"} or {@code "info"})
 * @param file relative POSIX path of the inspected file
 * @param line 1-based line number
 * @param message actionable explanation and remediation guidance
 * @param snippet trimmed source line snippet
 */
public record Finding(
    String ruleId, String severity, String file, int line, String message, String snippet)
    implements Comparable<Finding> {

  private static final Comparator<Finding> COMPARATOR =
      Comparator.comparing(Finding::file)
          .thenComparingInt(Finding::line)
          .thenComparing(Finding::ruleId)
          .thenComparing(Finding::message);

  /** Compact constructor validating non-null fields and line bounds. */
  public Finding {
    Objects.requireNonNull(ruleId, "ruleId");
    Objects.requireNonNull(severity, "severity");
    Objects.requireNonNull(file, "file");
    Objects.requireNonNull(message, "message");
    Objects.requireNonNull(snippet, "snippet");
    if (line < 1) {
      throw new MigrationException("INVALID_LINE", "line must be >= 1");
    }
  }

  @Override
  public int compareTo(Finding other) {
    return COMPARATOR.compare(this, other);
  }
}
