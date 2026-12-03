package io.github.trysac.spring_boot_2to3_migration;

import java.util.List;
import java.util.Objects;

/**
 * Represents one ordered phase of the Spring Boot 2 to 3 migration plan.
 *
 * @param order 1-based phase sequence number
 * @param id stable phase identifier
 * @param title human-readable title
 * @param status {@code "PENDING"} when findings exist for this phase, {@code "READY"} otherwise
 * @param pendingCount number of findings mapped to this phase
 * @param rules rule IDs verified in this phase
 * @param steps ordered action steps for the phase
 * @param exitCriteria verification gate required before moving to the next phase
 */
public record MigrationPhase(
    int order,
    String id,
    String title,
    String status,
    int pendingCount,
    List<String> rules,
    List<String> steps,
    String exitCriteria) {

  /** Compact constructor ensuring immutability and non-null components. */
  public MigrationPhase {
    if (order < 1) {
      throw new MigrationException("INVALID_PHASE_ORDER", "order must be >= 1");
    }
    Objects.requireNonNull(id, "id");
    Objects.requireNonNull(title, "title");
    Objects.requireNonNull(status, "status");
    rules = List.copyOf(Objects.requireNonNull(rules, "rules"));
    steps = List.copyOf(Objects.requireNonNull(steps, "steps"));
    Objects.requireNonNull(exitCriteria, "exitCriteria");
  }
}
