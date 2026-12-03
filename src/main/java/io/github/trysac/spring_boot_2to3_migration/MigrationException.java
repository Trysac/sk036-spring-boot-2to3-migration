package io.github.trysac.spring_boot_2to3_migration;

import java.util.Objects;

/**
 * Base exception for the Spring Boot 2 to 3 migration scanner and planner.
 *
 * <p>Provides a stable machine-readable {@link #code()} and ensures error messages are bounded.
 */
public class MigrationException extends IllegalArgumentException {

  private static final long serialVersionUID = 1L;
  private static final int MAX_MESSAGE_LENGTH = 200;

  private final String code;

  /**
   * Creates a new migration exception.
   *
   * @param code stable machine-readable error code
   * @param message descriptive message (truncated to 200 characters if longer)
   */
  public MigrationException(String code, String message) {
    super(truncate(Objects.requireNonNull(message, "message")));
    this.code = Objects.requireNonNull(code, "code");
  }

  /**
   * Creates a new migration exception with a cause.
   *
   * @param code stable machine-readable error code
   * @param message descriptive message (truncated to 200 characters if longer)
   * @param cause underlying cause
   */
  public MigrationException(String code, String message, Throwable cause) {
    super(truncate(Objects.requireNonNull(message, "message")), cause);
    this.code = Objects.requireNonNull(code, "code");
  }

  /**
   * Returns the machine-readable error code.
   *
   * @return error code string
   */
  public String code() {
    return code;
  }

  private static String truncate(String msg) {
    if (msg.length() <= MAX_MESSAGE_LENGTH) {
      return msg;
    }
    return msg.substring(0, MAX_MESSAGE_LENGTH);
  }
}
