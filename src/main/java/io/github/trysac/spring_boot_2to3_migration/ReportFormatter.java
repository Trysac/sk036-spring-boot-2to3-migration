package io.github.trysac.spring_boot_2to3_migration;

import java.util.List;
import java.util.Objects;

/**
 * Formats {@link AnalysisResult} instances deterministically into JSON or Markdown.
 *
 * <p>Uses only LF ({@code \n}) line endings to guarantee byte-identical output across platforms and
 * runs.
 */
public final class ReportFormatter {

  private ReportFormatter() {}

  /**
   * Formats the analysis result in the requested output format.
   *
   * @param result the analysis result
   * @param format {@code "json"} or {@code "md"}
   * @return formatted string ending with a newline
   * @throws MigrationException when {@code format} is not {@code "json"} or {@code "md"}
   */
  public static String format(AnalysisResult result, String format) {
    Objects.requireNonNull(result, "result");
    Objects.requireNonNull(format, "format");
    return switch (format) {
      case "json" -> formatJson(result);
      case "md" -> formatMarkdown(result);
      default ->
          throw new MigrationException(
              "INVALID_FORMAT", "unsupported format: " + format + " (expected json or md)");
    };
  }

  /**
   * Formats the analysis result as deterministic JSON.
   *
   * @param result the analysis result
   * @return JSON string
   */
  public static String formatJson(AnalysisResult result) {
    Objects.requireNonNull(result, "result");
    StringBuilder sb = new StringBuilder(512);
    sb.append("{\n");
    sb.append("  \"mode\": \"").append(escapeJson(result.mode())).append("\",\n");
    sb.append("  \"totalFindings\": ").append(result.findings().size()).append(",\n");
    sb.append("  \"findings\": [");
    List<Finding> findings = result.findings();
    if (!findings.isEmpty()) {
      sb.append("\n");
      for (int i = 0; i < findings.size(); i++) {
        Finding f = findings.get(i);
        sb.append("    {\n");
        sb.append("      \"ruleId\": \"").append(escapeJson(f.ruleId())).append("\",\n");
        sb.append("      \"severity\": \"").append(escapeJson(f.severity())).append("\",\n");
        sb.append("      \"file\": \"").append(escapeJson(f.file())).append("\",\n");
        sb.append("      \"line\": ").append(f.line()).append(",\n");
        sb.append("      \"message\": \"").append(escapeJson(f.message())).append("\",\n");
        sb.append("      \"snippet\": \"").append(escapeJson(f.snippet())).append("\"\n");
        sb.append("    }");
        if (i + 1 < findings.size()) {
          sb.append(",");
        }
        sb.append("\n");
      }
      sb.append("  ");
    }
    sb.append("],\n");
    sb.append("  \"phases\": [\n");
    List<MigrationPhase> phases = result.phases();
    for (int i = 0; i < phases.size(); i++) {
      MigrationPhase p = phases.get(i);
      sb.append("    {\n");
      sb.append("      \"order\": ").append(p.order()).append(",\n");
      sb.append("      \"id\": \"").append(escapeJson(p.id())).append("\",\n");
      sb.append("      \"title\": \"").append(escapeJson(p.title())).append("\",\n");
      sb.append("      \"status\": \"").append(escapeJson(p.status())).append("\",\n");
      sb.append("      \"pendingCount\": ").append(p.pendingCount()).append(",\n");
      sb.append("      \"rules\": [").append(joinJsonStrings(p.rules())).append("],\n");
      sb.append("      \"steps\": [").append(joinJsonStrings(p.steps())).append("],\n");
      sb.append("      \"exitCriteria\": \"").append(escapeJson(p.exitCriteria())).append("\"\n");
      sb.append("    }");
      if (i + 1 < phases.size()) {
        sb.append(",");
      }
      sb.append("\n");
    }
    sb.append("  ]\n");
    sb.append("}\n");
    return sb.toString();
  }

  /**
   * Formats the analysis result as deterministic Markdown.
   *
   * @param result the analysis result
   * @return Markdown string
   */
  public static String formatMarkdown(AnalysisResult result) {
    Objects.requireNonNull(result, "result");
    StringBuilder sb = new StringBuilder(512);
    sb.append("# Spring Boot 2 to 3 Migration Report (").append(result.mode()).append(")\n\n");
    sb.append("Total findings: ").append(result.findings().size()).append("\n\n");

    if ("plan".equals(result.mode()) || !result.phases().isEmpty()) {
      sb.append("## Phased Migration Plan\n\n");
      for (MigrationPhase p : result.phases()) {
        sb.append("### ")
            .append(p.title())
            .append(" [")
            .append(p.status())
            .append(" - ")
            .append(p.pendingCount())
            .append(" item(s)]\n");
        sb.append("- **Rules**: ").append(String.join(", ", p.rules())).append("\n");
        for (String step : p.steps()) {
          sb.append("- ").append(step).append("\n");
        }
        sb.append("- **Exit criteria**: ").append(p.exitCriteria()).append("\n\n");
      }
    }

    sb.append("## Findings\n\n");
    if (result.findings().isEmpty()) {
      sb.append("No findings detected.\n");
    } else {
      for (Finding f : result.findings()) {
        sb.append("- `").append(f.file()).append(":").append(f.line()).append("` ");
        sb.append("**").append(f.ruleId()).append("** (").append(f.severity()).append("): ");
        sb.append(f.message()).append("\n");
      }
    }
    return sb.toString();
  }

  private static String joinJsonStrings(List<String> items) {
    StringBuilder sb = new StringBuilder();
    for (int i = 0; i < items.size(); i++) {
      if (i > 0) {
        sb.append(", ");
      }
      sb.append('"').append(escapeJson(items.get(i))).append('"');
    }
    return sb.toString();
  }

  private static String escapeJson(String value) {
    StringBuilder sb = new StringBuilder(value.length());
    for (int i = 0; i < value.length(); i++) {
      char c = value.charAt(i);
      switch (c) {
        case '"' -> sb.append("\\\"");
        case '\\' -> sb.append("\\\\");
        case '\n' -> sb.append("\\n");
        case '\r' -> sb.append("\\r");
        case '\t' -> sb.append("\\t");
        default -> {
          if (c < 0x20) {
            sb.append(String.format("\\u%04x", (int) c));
          } else {
            sb.append(c);
          }
        }
      }
    }
    return sb.toString();
  }
}
