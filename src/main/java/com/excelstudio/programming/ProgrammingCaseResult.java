package com.excelstudio.programming;

import java.time.Duration;

/**
 * Outcome of running one test case.
 */
public record ProgrammingCaseResult(ProgrammingTestCase testCase, String actualOutput,
                                    boolean passed, boolean timedOut, int exitCode,
                                    Duration duration) {
}
