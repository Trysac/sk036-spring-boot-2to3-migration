package io.github.trysac.spring_boot_2to3_migration;

import java.util.List;
import java.util.Objects;

/**
 * Immutable result of scanning or planning a Spring Boot repository.
 *
 * @param mode command mode ({@code "scan"} or {@code "plan"})
 * @param findings deterministically sorted list of findings
 * @param phases ordered list of migration phases with exit criteria
 */
public record AnalysisResult(String mode, List<Finding> findings, List<MigrationPhase> phases) {

  /** Compact constructor copying lists defensively. */
  public AnalysisResult {
    Objects.requireNonNull(mode, "mode");
    findings = List.copyOf(Objects.requireNonNull(findings, "findings"));
    phases = List.copyOf(Objects.requireNonNull(phases, "phases"));
  }

  /**
   * Returns whether any findings were detected.
   *
   * @return true if at least one finding is present
   */
  public boolean hasFindings() {
    return !findings.isEmpty();
  }
}
