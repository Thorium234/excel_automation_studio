package com.excelstudio.programming;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import com.excelstudio.model.TaskDifficulty;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProgrammingExerciseGeneratorTest {

    private final ProgrammingExerciseGenerator generator =
            new ProgrammingExerciseGenerator(new Random(42));

    @Test
    void generatesEveryLanguageAndDifficulty() {
        for (Language language : Language.values()) {
            for (TaskDifficulty difficulty : TaskDifficulty.values()) {
                ProgrammingExercise exercise = generator.generate(language, difficulty);

                assertNotNull(exercise.id());
                assertFalse(exercise.title().isBlank(), language.name());
                assertFalse(exercise.description().isBlank(), language.name());
                assertFalse(exercise.instructions().isEmpty(), language.name());
                assertFalse(exercise.sourceCode().isBlank(), language.name());
                assertFalse(exercise.testCases().isEmpty(), language.name());
                assertEquals(language, exercise.language());
                assertEquals(difficulty, exercise.difficulty());
                assertEquals(language.fileName(), exercise.fileName());
                assertTrue(exercise.testCases().stream()
                        .allMatch(test -> !test.input().isBlank()));
            }
        }
    }

    @Test
    void difficultySelectsTheMatchingExerciseKind() {
        Set<String> basic = Set.of("Sum two numbers", "Even or odd");

        for (Language language : Language.values()) {
            assertTrue(basic.contains(generator.generate(language, TaskDifficulty.BASIC).title()));
            assertEquals("Reverse a word",
                    generator.generate(language, TaskDifficulty.INTERMEDIATE).title());
            assertEquals("Count vowels",
                    generator.generate(language, TaskDifficulty.ADVANCED).title());
        }
    }

    @Test
    void sourceUsesTheLanguageEntryPoint() {
        for (Language language : Language.values()) {
            String source = generator.generate(language, TaskDifficulty.BASIC).sourceCode();
            switch (language) {
                case JAVA -> assertTrue(source.contains("public class Main"));
                case PYTHON -> assertTrue(source.contains("def main"));
                case C -> assertTrue(source.contains("int main(void)"));
                case GO -> assertTrue(source.contains("package main"));
            }
        }
    }

    @Test
    void expectedOutputsFollowFromTheInputValues() {
        ProgrammingExercise sum = generator.generate(Language.JAVA, TaskDifficulty.BASIC);
        if (sum.title().equals("Sum two numbers")) {
            for (ProgrammingTestCase test : sum.testCases()) {
                String[] parts = test.input().trim().split("\\s+");
                int expected = Integer.parseInt(parts[0]) + Integer.parseInt(parts[1]);
                assertEquals(Integer.toString(expected),
                        ProgrammingTestCase.normalize(test.expectedOutput()));
            }
        }
    }

    @Test
    void isDeterministicForTheSameSeed() {
        ProgrammingExerciseGenerator first = new ProgrammingExerciseGenerator(new Random(7));
        ProgrammingExerciseGenerator second = new ProgrammingExerciseGenerator(new Random(7));

        ProgrammingExercise left = first.generate(Language.C, TaskDifficulty.INTERMEDIATE);
        ProgrammingExercise right = second.generate(Language.C, TaskDifficulty.INTERMEDIATE);

        assertEquals(left.title(), right.title());
        assertEquals(left.sourceCode(), right.sourceCode());
        assertEquals(left.testCases(), right.testCases());
    }

    @Test
    void idsAreUnique() {
        Set<String> ids = new HashSet<>();
        for (Language language : Language.values()) {
            assertTrue(ids.add(generator.generate(language, TaskDifficulty.BASIC).id()));
        }
    }

    @Test
    void instructionsMentionTheSourceFile() {
        ProgrammingExercise exercise = generator.generate(Language.GO, TaskDifficulty.BASIC);

        assertTrue(exercise.instructions().stream()
                .anyMatch(instruction -> instruction.contains("main.go")));
    }

    @Test
    void validatesLanguageAndDifficulty() {
        assertThrows(NullPointerException.class, () -> generator.generate(null, TaskDifficulty.BASIC));
        assertThrows(NullPointerException.class, () -> generator.generate(Language.JAVA, null));
    }

    @Test
    void exerciseRejectsMissingTestCases() {
        assertThrows(IllegalArgumentException.class, () -> new ProgrammingExercise(null,
                "title", "description", List.of(), Language.JAVA, TaskDifficulty.BASIC,
                "Main.java", "class Main {}", List.of()));
    }
}
