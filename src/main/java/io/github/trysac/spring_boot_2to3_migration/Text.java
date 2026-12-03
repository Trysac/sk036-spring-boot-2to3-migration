package io.github.trysac.spring_boot_2to3_migration;

import java.util.Locale;
import java.util.Objects;

/** Text helpers of this library. */
public final class Text {

  /** Maximum input length accepted by text normalization. */
  public static final int MAX_TEXT_LENGTH = 65_536;

  private Text() {}

  /**
   * Trims surrounding whitespace and lower-cases the text.
   *
   * @param input the text to normalize
   * @return the trimmed, lower-cased text
   * @throws BlankInputException when nothing is left after trimming, instead of an empty string
   * @throws MigrationException when input exceeds {@link #MAX_TEXT_LENGTH}
   * @throws NullPointerException when {@code input} is null
   */
  public static String normalize(String input) {
    Objects.requireNonNull(input, "input");
    if (input.length() > MAX_TEXT_LENGTH) {
      throw new MigrationException("INPUT_TOO_LARGE", "input exceeds maximum length");
    }
    String trimmed = input.strip();
    if (trimmed.isEmpty()) {
      throw new BlankInputException();
    }
    return trimmed.toLowerCase(Locale.ROOT);
  }
}
