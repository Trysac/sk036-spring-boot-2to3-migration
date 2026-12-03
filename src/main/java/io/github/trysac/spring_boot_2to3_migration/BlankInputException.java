package io.github.trysac.spring_boot_2to3_migration;

/** Thrown when a text input is empty or contains only whitespace. */
public final class BlankInputException extends MigrationException {

  private static final long serialVersionUID = 1L;

  /** Creates a new exception for a blank input. */
  public BlankInputException() {
    super("BLANK_INPUT", "input is blank");
  }
}
