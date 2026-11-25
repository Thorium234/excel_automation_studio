package com.excelstudio.programming;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Random;

import com.excelstudio.model.TaskDifficulty;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class ProgrammingRunnerTest {

    @TempDir
    Path workspace;

    private final ProgrammingExerciseGenerator generator =
            new ProgrammingExerciseGenerator(new Random(123));
    private final ProgrammingRunner runner = new ProgrammingRunner();

    @ParameterizedTest
    @EnumSource(Language.class)
    void generatedExercisePassesWhenToolchainIsAvailable(Language language) {
        assumeTrue(ProgrammingToolchain.isAvailable(language),
                () -> "Toolchain not installed: " + ProgrammingToolchain.status(language));

        ProgrammingExercise exercise = generator.generate(language, TaskDifficulty.INTERMEDIATE);
        ProgrammingResult result = runner.execute(exercise, workspace);

        assertTrue(result.passed(), result::summary);
        assertTrue(result.compiled());
        assertEquals(exercise.testCases().size(), result.passedCases());
        assertTrue(Files.isRegularFile(result.sourceFile()));
        assertTrue(result.directory().startsWith(workspace.toAbsolutePath()));
    }

    @Test
    void javaExercisesPassForEveryDifficulty() {
        assumeTrue(ProgrammingToolchain.isAvailable(Language.JAVA));
        for (TaskDifficulty difficulty : TaskDifficulty.values()) {
            ProgrammingExercise exercise = generator.generate(Language.JAVA, difficulty);
            ProgrammingResult result = runner.execute(exercise, workspace);

            assertTrue(result.passed(), difficulty + ": " + result.summary());
        }
    }

    @Test
    void aWrongOutputFailsItsTestCase() {
        ProgrammingExercise exercise = exercise(Language.JAVA, """
                public class Main {
                    public static void main(String[] args) {
                        System.out.println(0);
                    }
                }
                """, "", "5");

        ProgrammingResult result = runner.execute(exercise, workspace);

        assertFalse(result.passed());
        assertTrue(result.compiled());
        assertEquals(1, result.cases().size());
        assertFalse(result.cases().get(0).passed());
    }

    @Test
    void aCompileErrorIsReportedAsAFailure() {
        ProgrammingExercise exercise = exercise(Language.JAVA, """
                public class Main {
                    public static void main(String[] args) {
                        this is not valid java
                    }
                }
                """, "", "anything");

        ProgrammingResult result = runner.execute(exercise, workspace);

        assertFalse(result.passed());
        assertFalse(result.compiled());
        assertFalse(result.compilerOutput().isBlank());
    }

    @Test
    void anInfiniteLoopIsStoppedByTheCaseTimeout() {
        ProgrammingExercise exercise = exercise(Language.JAVA, """
                public class Main {
                    public static void main(String[] args) throws Exception {
                        while (true) {
                            Thread.sleep(100);
                        }
                    }
                }
                """, "", "never");
        ProgrammingRunner fast = new ProgrammingRunner(new ProcessRunner(),
                Duration.ofSeconds(10), Duration.ofMillis(800));

        ProgrammingResult result = fast.execute(exercise, workspace);

        assertFalse(result.passed());
        assertTrue(result.cases().get(0).timedOut());
    }

    @Test
    void everyRunUsesAFreshWorkspace() {
        assumeTrue(ProgrammingToolchain.isAvailable(Language.JAVA));
        ProgrammingExercise exercise = generator.generate(Language.JAVA, TaskDifficulty.BASIC);

        ProgrammingResult first = runner.execute(exercise, workspace);
        ProgrammingResult second = runner.execute(exercise, workspace);

        assertNotEquals(first.directory(), second.directory());
        assertTrue(Files.isRegularFile(first.sourceFile()));
        assertTrue(Files.isRegularFile(second.sourceFile()));
    }

    @Test
    void rejectsInvalidTimeouts() {
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> new ProgrammingRunner(new ProcessRunner(), Duration.ZERO, Duration.ofSeconds(1)));
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> new ProgrammingRunner(new ProcessRunner(), Duration.ofSeconds(1), Duration.ZERO));
    }

    private static ProgrammingExercise exercise(Language language, String source,
                                                String input, String expected) {
        return new ProgrammingExercise("PROG-TEST", "Test exercise", "Test description",
                List.of("Write the program."), language, TaskDifficulty.BASIC, language.fileName(),
                source, List.of(new ProgrammingTestCase("single case", input, expected)));
    }
}
