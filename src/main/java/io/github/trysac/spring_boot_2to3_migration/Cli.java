package io.github.trysac.spring_boot_2to3_migration;

import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Objects;

/**
 * Command-line interface for {@code spring-boot-2to3-migration}.
 *
 * <p>Supports commands {@code scan <path> [--format json|md]} and {@code plan <path> [--format
 * json|md]}.
 *
 * <ul>
 *   <li>Exit code {@code 0}: no findings.
 *   <li>Exit code {@code 1}: findings detected.
 *   <li>Exit code {@code 2}: CLI usage or input error.
 * </ul>
 */
public final class Cli {

  private Cli() {}

  /**
   * Main entry point.
   *
   * @param args command-line arguments
   */
  public static void main(String[] args) {
    PrintWriter out = new PrintWriter(System.out, true, StandardCharsets.UTF_8);
    PrintWriter err = new PrintWriter(System.err, true, StandardCharsets.UTF_8);
    int code = execute(args, out, err);
    out.flush();
    err.flush();
    if (code != 0) {
      System.exit(code);
    }
  }

  /**
   * Executes the CLI with injected output streams for deterministic testing.
   *
   * @param args CLI arguments
   * @param out standard output writer
   * @param err standard error writer
   * @return exit status code ({@code 0}, {@code 1}, or {@code 2})
   */
  public static int execute(String[] args, PrintWriter out, PrintWriter err) {
    Objects.requireNonNull(args, "args");
    Objects.requireNonNull(out, "out");
    Objects.requireNonNull(err, "err");

    if (args.length < 2) {
      printUsage(err);
      return 2;
    }

    String command = args[0];
    if (!"scan".equals(command) && !"plan".equals(command)) {
      err.println("Error: unknown command '" + command + "'. Expected 'scan' or 'plan'.");
      printUsage(err);
      return 2;
    }

    String targetPath = null;
    String format = "md";
    int i = 1;
    while (i < args.length) {
      String arg = args[i];
      if ("--format".equals(arg)) {
        if (i + 1 >= args.length) {
          err.println("Error: missing value for --format (expected json or md).");
          return 2;
        }
        format = args[i + 1];
        i += 2;
      } else if (arg.startsWith("--format=")) {
        format = arg.substring("--format=".length());
        i++;
      } else if (arg.startsWith("-")) {
        err.println("Error: unknown option '" + arg + "'.");
        printUsage(err);
        return 2;
      } else if (targetPath == null) {
        targetPath = arg;
        i++;
      } else {
        err.println("Error: unexpected extra argument '" + arg + "'.");
        printUsage(err);
        return 2;
      }
    }

    if (targetPath == null || targetPath.isBlank()) {
      err.println("Error: target path is required.");
      printUsage(err);
      return 2;
    }

    if (!"json".equals(format) && !"md".equals(format)) {
      err.println("Error: unsupported format '" + format + "' (expected json or md).");
      return 2;
    }

    try {
      MigrationScanner scanner = new MigrationScanner();
      AnalysisResult result = scanner.analyze(Path.of(targetPath), command);
      String rendered = ReportFormatter.format(result, format);
      out.print(rendered);
      out.flush();
      return result.hasFindings() ? 1 : 0;
    } catch (MigrationException e) {
      err.println("Error [" + e.code() + "]: " + e.getMessage());
      return 2;
    }
  }

  private static void printUsage(PrintWriter err) {
    err.println("Usage: spring-boot-2to3-migration <scan|plan> <path> [--format json|md]");
  }
}
