package com.excelstudio.programming;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProcessRunnerTest {

    @TempDir
    Path workspace;

    private final ProcessRunner runner = new ProcessRunner();

    @Test
    void capturesStandardOutputAndExitCode() {
        ProcessRunner.ProcessOutput output = runner.run(
                List.of(javaCommand(), "-version"), workspace, "", Duration.ofSeconds(10));

        assertTrue(output.started());
        assertFalse(output.timedOut());
        assertEquals(0, output.exitCode());
        assertTrue((output.stdout() + output.stderr()).toLowerCase().contains("version"));
    }

    @Test
    void sendsStandardInputToTheProcess() {
        ProcessRunner.ProcessOutput output = runner.run(
                List.of(javaCommand(), "-cp", classpath(), EchoMain.class.getName()),
                workspace, "hello from stdin\n", Duration.ofSeconds(10));

        assertTrue(output.started());
        assertEquals(0, output.exitCode());
        assertTrue(output.stdout().contains("hello from stdin"));
    }

    @Test
    void killsAProcessThatExceedsTheTimeout() {
        long started = System.nanoTime();
        ProcessRunner.ProcessOutput output = runner.run(
                List.of(javaCommand(), "-cp", classpath(), SleepMain.class.getName()),
                workspace, "", Duration.ofMillis(700));
        long elapsedMillis = (System.nanoTime() - started) / 1_000_000;

        assertTrue(output.started());
        assertTrue(output.timedOut());
        assertEquals(-1, output.exitCode());
        assertTrue(elapsedMillis < 10_000, "timeout should stop the process quickly");
    }

    @Test
    void reportsAMissingExecutableWithoutThrowing() {
        ProcessRunner.ProcessOutput output = runner.run(
                List.of("excel-studio-missing-command-xyz"), workspace, "", Duration.ofSeconds(2));

        assertFalse(output.started());
        assertFalse(output.timedOut());
        assertTrue(output.stderr().contains("Unable to start"));
    }

    @Test
    void rejectsInvalidArguments() {
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> runner.run(List.of(), workspace, "", Duration.ofSeconds(1)));
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> runner.run(List.of(javaCommand()), workspace, "", Duration.ZERO));
    }

    private static String javaCommand() {
        return ProgrammingToolchain.interpreter(Language.JAVA).orElseThrow();
    }

    private static String classpath() {
        return System.getProperty("java.class.path");
    }
}
