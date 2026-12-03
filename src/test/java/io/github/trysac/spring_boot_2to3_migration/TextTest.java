package io.github.trysac.spring_boot_2to3_migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Tests of the text helper and base exception hierarchy. */
class TextTest {

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {"'  Hello World '|hello world", "ABC|abc", "'\tx\n'|x"})
  void trimsAndLowercases(String input, String want) {
    assertEquals(want, Text.normalize(input));
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "   ", "\t\n"})
  void rejectsBlankInput(String input) {
    BlankInputException error =
        assertThrows(BlankInputException.class, () -> Text.normalize(input));
    assertEquals("input is blank", error.getMessage());
    assertEquals("BLANK_INPUT", error.code());
  }

  @Test
  void rejectsNull() {
    assertThrows(NullPointerException.class, () -> Text.normalize(null));
  }

  @Test
  void rejectsOversizedInput() {
    String huge = "a".repeat(Text.MAX_TEXT_LENGTH + 1);
    MigrationException ex = assertThrows(MigrationException.class, () -> Text.normalize(huge));
    assertEquals("INPUT_TOO_LARGE", ex.code());
  }

  @Test
  void truncatesLongExceptionMessageAndPreservesCause() {
    String longMsg = "x".repeat(250);
    RuntimeException cause = new RuntimeException("root");
    MigrationException ex = new MigrationException("ERR_CODE", longMsg, cause);
    assertEquals(200, ex.getMessage().length());
    assertEquals("ERR_CODE", ex.code());
    assertNotNull(ex.getCause());
  }
}
