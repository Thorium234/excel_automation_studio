package com.excelstudio.programming;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

/**
 * Result of compiling and testing a generated exercise.
 *
 * <p>{@link #passed()} is true only when compilation succeeded and every test case
 * matched. A compile failure or a timeout can never be reported as a pass.
 */
public record ProgrammingResult(String exerciseId, Language language, boolean passed,
                                boolean compiled, Path directory, Path sourceFile,
                                String compilerOutput, List<ProgrammingCaseResult> cases,
                                Duration duration, String error) {

    public ProgrammingResult {
        cases = cases == null ? List.of() : List.copyOf(cases);
        compilerOutput = compilerOutput == null ? "" : compilerOutput;
    }

    public long passedCases() {
        return cases.stream().filter(ProgrammingCaseResult::passed).count();
    }

    public String summary() {
        StringBuilder text = new StringBuilder();
        text.append(passed ? "PASSED" : "FAILED")
                .append(" - ").append(passedCases()).append('/').append(cases.size())
                .append(" test case(s) passed");
        if (!compiled) {
            text.append(System.lineSeparator()).append("Compilation did not succeed.");
        }
        if (error != null && !error.isBlank()) {
            text.append(System.lineSeparator()).append(error);
        }
        if (!compilerOutput.isBlank()) {
            text.append(System.lineSeparator()).append("Compiler output:")
                    .append(System.lineSeparator()).append(compilerOutput.trim());
        }
        for (ProgrammingCaseResult result : cases) {
            text.append(System.lineSeparator())
                    .append(result.passed() ? "[ok]   " : "[fail] ")
                    .append(result.testCase().description());
            if (!result.passed()) {
                text.append(System.lineSeparator()).append("       expected: ")
                        .append(ProgrammingTestCase.normalize(result.testCase().expectedOutput()));
                text.append(System.lineSeparator()).append("       actual:   ")
                        .append(ProgrammingTestCase.normalize(result.actualOutput()));
                if (result.timedOut()) {
                    text.append(System.lineSeparator()).append("       timed out");
                }
            }
        }
        return text.toString();
    }
}
