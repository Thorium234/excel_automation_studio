package com.excelstudio.programming;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Resolves the compiler and interpreter for a language without assuming that it is
 * installed.
 *
 * <p>Lookup only inspects the file system. It deliberately does not launch tools to
 * probe them: on Windows the Microsoft Store Python aliases can block on start, and
 * starting an arbitrary executable just to check it is unnecessary.
 */
public final class ProgrammingToolchain {
    private static final boolean WINDOWS =
            System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");

    private ProgrammingToolchain() {
    }

    public static boolean isAvailable(Language language) {
        return switch (language) {
            case JAVA -> javaTool("javac").isPresent() && javaTool("java").isPresent();
            case PYTHON -> python().isPresent();
            case C -> firstOnPath(List.of("gcc", "cc", "clang")).isPresent();
            case GO -> firstOnPath(List.of("go")).isPresent();
        };
    }

    /**
     * Compiler command, empty for interpreted languages.
     */
    public static Optional<String> compiler(Language language) {
        return switch (language) {
            case JAVA -> javaTool("javac");
            case C -> firstOnPath(List.of("gcc", "cc", "clang"));
            case GO -> firstOnPath(List.of("go"));
            case PYTHON -> Optional.empty();
        };
    }

    /**
     * Interpreter command, empty for compiled languages whose binary is run directly.
     */
    public static Optional<String> interpreter(Language language) {
        return switch (language) {
            case JAVA -> javaTool("java");
            case PYTHON -> python();
            case C, GO -> Optional.empty();
        };
    }

    public static String status(Language language) {
        return switch (language) {
            case JAVA -> isAvailable(Language.JAVA)
                    ? "Java compiler and runtime found"
                    : "Java toolchain not found";
            case PYTHON -> python()
                    .map(command -> "Python interpreter found: " + command)
                    .orElse("Python not found (install python3 or python)");
            case C -> compiler(Language.C)
                    .map(command -> "C compiler found: " + command)
                    .orElse("C compiler not found (install gcc, cc or clang)");
            case GO -> compiler(Language.GO)
                    .map(command -> "Go toolchain found: " + command)
                    .orElse("Go not found (install the Go toolchain)");
        };
    }

    public static String binaryName() {
        return WINDOWS ? "program.exe" : "program";
    }

    private static Optional<String> python() {
        List<String> candidates = WINDOWS
                ? List.of("python", "py", "python3")
                : List.of("python3", "python");
        return firstOnPath(candidates);
    }

    private static Optional<String> javaTool(String name) {
        Path candidate = Path.of(System.getProperty("java.home"), "bin",
                name + (WINDOWS ? ".exe" : ""));
        if (Files.isRegularFile(candidate)) {
            return Optional.of(candidate.toAbsolutePath().toString());
        }
        return firstOnPath(List.of(name));
    }

    private static Optional<String> firstOnPath(List<String> commands) {
        for (String command : commands) {
            Path located = onPath(command);
            if (located != null) {
                return Optional.of(located.toString());
            }
        }
        return Optional.empty();
    }

    private static Path onPath(String command) {
        Path direct = Path.of(command);
        if (direct.isAbsolute() && Files.isRegularFile(direct)) {
            return direct;
        }

        String pathValue = System.getenv("PATH");
        if (pathValue == null || pathValue.isBlank()) {
            return null;
        }
        for (String entry : pathValue.split(java.io.File.pathSeparator)) {
            String cleaned = entry.trim().replace("\"", "");
            if (cleaned.isEmpty()) {
                continue;
            }
            Path directory;
            try {
                directory = Path.of(cleaned);
            } catch (RuntimeException e) {
                continue;
            }
            for (String extension : extensions()) {
                Path candidate = directory.resolve(command + extension);
                if (isUsable(candidate)) {
                    return candidate.toAbsolutePath();
                }
            }
        }
        return null;
    }

    private static boolean isUsable(Path candidate) {
        if (!Files.isRegularFile(candidate)) {
            return false;
        }
        if (WINDOWS) {
            String normalized = candidate.toString().toLowerCase(Locale.ROOT);
            return !normalized.contains("\\windowsapps\\");
        }
        return Files.isExecutable(candidate);
    }

    private static String[] extensions() {
        return WINDOWS
                ? new String[]{"", ".exe", ".cmd", ".bat", ".com"}
                : new String[]{""};
    }
}
