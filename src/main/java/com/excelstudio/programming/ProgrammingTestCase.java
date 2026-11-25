package com.excelstudio.programming;

/**
 * One stdin/stdout test case for a programming exercise.
 */
public record ProgrammingTestCase(String description, String input, String expectedOutput) {
    public ProgrammingTestCase {
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("Test description must not be blank");
        }
        input = input == null ? "" : input;
        if (expectedOutput == null) {
            throw new IllegalArgumentException("Expected output must not be null");
        }
    }

    /**
     * Output comparison ignores surrounding whitespace and line-ending style.
     */
    public boolean matches(String actual) {
        return normalize(actual).equals(normalize(expectedOutput));
    }

    public static String normalize(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("\r\n", "\n").replace('\r', '\n').trim();
    }
}
