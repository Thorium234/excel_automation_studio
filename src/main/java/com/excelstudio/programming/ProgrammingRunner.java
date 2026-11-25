package com.excelstudio.programming;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Compiles and tests a programming exercise inside a fresh temporary directory.
 *
 * <p>No shell is used, every command has a timeout, and a missing toolchain produces
 * an explicit failure. An exercise is reported as passed only when compilation and
 * all stdin/stdout test cases succeed.
 */
public final class ProgrammingRunner {
    private static final Logger LOGGER = LoggerFactory.getLogger(ProgrammingRunner.class);
    private static final Duration DEFAULT_COMPILE_TIMEOUT = Duration.ofSeconds(120);
    private static final Duration DEFAULT_CASE_TIMEOUT = Duration.ofSeconds(10);

    private final ProcessRunner processes;
    private final Duration compileTimeout;
    private final Duration caseTimeout;

    public ProgrammingRunner() {
        this(new ProcessRunner());
    }

    public ProgrammingRunner(ProcessRunner processes) {
        this(processes, DEFAULT_COMPILE_TIMEOUT, DEFAULT_CASE_TIMEOUT);
    }

    public ProgrammingRunner(ProcessRunner processes, Duration compileTimeout, Duration caseTimeout) {
        this.processes = Objects.requireNonNull(processes, "processes");
        this.compileTimeout = positive(compileTimeout, "compileTimeout");
        this.caseTimeout = positive(caseTimeout, "caseTimeout");
    }

    public ProgrammingResult execute(ProgrammingExercise exercise, Path workspaceRoot) {
        Objects.requireNonNull(exercise, "exercise");
        Objects.requireNonNull(workspaceRoot, "workspaceRoot");
        long startedAt = System.nanoTime();

        if (!ProgrammingToolchain.isAvailable(exercise.language())) {
            return failure(exercise, null, null, startedAt,
                    "Toolchain not available: " + ProgrammingToolchain.status(exercise.language()));
        }

        Path directory;
        Path source;
        try {
            Files.createDirectories(workspaceRoot);
            directory = Files.createTempDirectory(workspaceRoot,
                    "exercise-" + exercise.language().name().toLowerCase() + "-");
            source = directory.resolve(exercise.fileName());
            Files.writeString(source, exercise.sourceCode(), StandardCharsets.UTF_8);
            if (exercise.language() == Language.GO) {
                Files.writeString(directory.resolve("go.mod"),
                        "module exercise\n\ngo 1.16\n", StandardCharsets.UTF_8);
            }
        } catch (IOException e) {
            return failure(exercise, null, null, startedAt,
                    "Unable to create the exercise workspace: " + e.getMessage());
        }

        String compilerOutput = "";
        if (exercise.language().isCompiled()) {
            List<String> command = compileCommand(exercise.language(), exercise.fileName());
            ProcessRunner.ProcessOutput output =
                    processes.run(command, directory, "", compileTimeout);
            compilerOutput = output.combinedOutput();
            if (!output.started() || output.exitCode() != 0) {
                String reason = output.timedOut()
                        ? "Compilation timed out."
                        : "Compilation failed.";
                LOGGER.warn("{} for {}", reason, exercise.title());
                return new ProgrammingResult(exercise.id(), exercise.language(), false, false,
                        directory, source, compilerOutput, List.of(), elapsed(startedAt), reason);
            }
        }

        List<ProgrammingCaseResult> results = new ArrayList<>();
        for (ProgrammingTestCase testCase : exercise.testCases()) {
            long caseStart = System.nanoTime();
            ProcessRunner.ProcessOutput output = processes.run(runCommand(exercise.language(),
                    directory, exercise.fileName()), directory, testCase.input(), caseTimeout);
            String actual = output.stdout();
            boolean passed = output.started() && !output.timedOut() && output.exitCode() == 0
                    && testCase.matches(actual);
            if (!passed && output.started() && !output.stderr().isBlank()) {
                actual = actual + System.lineSeparator() + output.stderr();
            }
            results.add(new ProgrammingCaseResult(testCase, actual, passed, output.timedOut(),
                    output.exitCode(), elapsed(caseStart)));
        }

        boolean passed = results.stream().allMatch(ProgrammingCaseResult::passed);
        LOGGER.info("Programming exercise {} finished with {} of {} cases passed",
                exercise.title(), results.stream().filter(ProgrammingCaseResult::passed).count(),
                results.size());
        return new ProgrammingResult(exercise.id(), exercise.language(), passed, true,
                directory, source, compilerOutput, results, elapsed(startedAt), null);
    }

    private static List<String> compileCommand(Language language, String fileName) {
        return switch (language) {
            case JAVA -> List.of(ProgrammingToolchain.compiler(Language.JAVA).orElseThrow(),
                    "-encoding", "UTF-8", fileName);
            case C -> List.of(ProgrammingToolchain.compiler(Language.C).orElseThrow(),
                    "-std=c11", "-O2", "-o", ProgrammingToolchain.binaryName(), fileName);
            case GO -> List.of(ProgrammingToolchain.compiler(Language.GO).orElseThrow(),
                    "build", "-o", ProgrammingToolchain.binaryName(), ".");
            case PYTHON -> List.of();
        };
    }

    private static List<String> runCommand(Language language, Path directory, String fileName) {
        return switch (language) {
            case JAVA -> List.of(ProgrammingToolchain.interpreter(Language.JAVA).orElseThrow(),
                    "-cp", directory.toAbsolutePath().toString(), "Main");
            case PYTHON -> List.of(ProgrammingToolchain.interpreter(Language.PYTHON).orElseThrow(),
                    fileName);
            case C, GO -> List.of(directory.resolve(ProgrammingToolchain.binaryName())
                    .toAbsolutePath().toString());
        };
    }

    private static ProgrammingResult failure(ProgrammingExercise exercise, Path directory,
                                             Path source, long startedAt, String message) {
        LOGGER.warn("Programming exercise {} could not run: {}", exercise.title(), message);
        return new ProgrammingResult(exercise.id(), exercise.language(), false, false,
                directory, source, "", List.of(), elapsed(startedAt), message);
    }

    private static Duration elapsed(long startedAt) {
        return Duration.ofNanos(Math.max(0, System.nanoTime() - startedAt));
    }

    private static Duration positive(Duration duration, String name) {
        Objects.requireNonNull(duration, name);
        if (duration.isZero() || duration.isNegative()) {
            throw new IllegalArgumentException(name + " must be positive");
        }
        return duration;
    }
}
