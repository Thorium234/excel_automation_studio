package com.excelstudio.programming;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.excelstudio.model.TaskDifficulty;

/**
 * Immutable programming exercise. It is pure data: no process, file or JavaFX code.
 */
public record ProgrammingExercise(String id, String title, String description,
                                  List<String> instructions, Language language,
                                  TaskDifficulty difficulty, String fileName,
                                  String sourceCode, List<ProgrammingTestCase> testCases) {

    public ProgrammingExercise {
        id = id == null || id.isBlank() ? "PROG-" + UUID.randomUUID() : id;
        title = requireText(title, "title");
        description = requireText(description, "description");
        instructions = instructions == null ? List.of() : List.copyOf(instructions);
        language = Objects.requireNonNull(language, "language");
        difficulty = Objects.requireNonNull(difficulty, "difficulty");
        fileName = requireText(fileName, "fileName");
        sourceCode = requireText(sourceCode, "sourceCode");
        testCases = testCases == null ? List.of() : List.copyOf(testCases);
        if (testCases.isEmpty()) {
            throw new IllegalArgumentException("A programming exercise needs at least one test case");
        }
    }

    public String displayName() {
        return title + " (" + language.displayName() + ", " + difficulty.displayName() + ")";
    }

    private static String requireText(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
        return value;
    }
}
