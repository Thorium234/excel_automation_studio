package com.excelstudio.programming;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

/**
 * Runs an external command without a shell, with stdin, captured output and a hard
 * timeout. Commands are passed as a list so arguments cannot be reinterpreted.
 */
public final class ProcessRunner {

    public ProcessOutput run(List<String> command, Path workingDirectory, String stdin,
                             Duration timeout) {
        Objects.requireNonNull(command, "command");
        Objects.requireNonNull(workingDirectory, "workingDirectory");
        Objects.requireNonNull(timeout, "timeout");
        if (command.isEmpty()) {
            throw new IllegalArgumentException("Command must not be empty");
        }
        if (timeout.isNegative() || timeout.isZero()) {
            throw new IllegalArgumentException("Timeout must be positive");
        }

        Process process;
        try {
            process = new ProcessBuilder(command)
                    .directory(workingDirectory.toFile())
                    .start();
        } catch (IOException e) {
            return new ProcessOutput(false, -1, "",
                    "Unable to start " + command.get(0) + ": " + e.getMessage(), false);
        }

        StreamCollector stdout = new StreamCollector(process.getInputStream());
        StreamCollector stderr = new StreamCollector(process.getErrorStream());

        try (OutputStream input = process.getOutputStream()) {
            if (stdin != null && !stdin.isEmpty()) {
                input.write(stdin.getBytes(StandardCharsets.UTF_8));
            }
        } catch (IOException ignored) {
            // A process that exits before reading stdin is not an error by itself.
        }

        boolean finished;
        try {
            finished = process.waitFor(timeout.toMillis(), TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            process.destroyForcibly();
            finished = false;
        }

        if (!finished) {
            process.destroyForcibly();
            try {
                process.waitFor(2, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        stdout.join();
        stderr.join();
        int exitCode = finished ? process.exitValue() : -1;
        return new ProcessOutput(true, exitCode, stdout.text(), stderr.text(), !finished);
    }

    public record ProcessOutput(boolean started, int exitCode, String stdout, String stderr,
                                boolean timedOut) {
        public String combinedOutput() {
            String out = stdout == null ? "" : stdout.trim();
            String err = stderr == null ? "" : stderr.trim();
            if (out.isEmpty()) {
                return err;
            }
            if (err.isEmpty()) {
                return out;
            }
            return out + System.lineSeparator() + err;
        }
    }

    private static final class StreamCollector {
        private final ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        private final Thread thread;

        private StreamCollector(InputStream stream) {
            thread = Thread.ofVirtual().start(() -> {
                try (InputStream input = stream) {
                    input.transferTo(buffer);
                } catch (IOException ignored) {
                    // The process was destroyed or closed the stream.
                }
            });
        }

        private void join() {
            try {
                thread.join(2000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        private String text() {
            return buffer.toString(StandardCharsets.UTF_8);
        }
    }
}
