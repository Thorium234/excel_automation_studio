package com.excelstudio.programming;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProgrammingToolchainTest {

    @Test
    void javaIsAvailableInTheTestEnvironment() {
        assertTrue(ProgrammingToolchain.isAvailable(Language.JAVA));
        assertTrue(ProgrammingToolchain.compiler(Language.JAVA).isPresent());
        assertTrue(ProgrammingToolchain.interpreter(Language.JAVA).isPresent());
    }

    @Test
    void reportsAStatusForEveryLanguage() {
        for (Language language : Language.values()) {
            String status = ProgrammingToolchain.status(language);
            assertNotNull(status);
            assertFalse(status.isBlank());
        }
    }

    @Test
    void interpretedLanguagesHaveNoCompilerCommand() {
        assertTrue(ProgrammingToolchain.compiler(Language.PYTHON).isEmpty());
    }

    @Test
    void binaryNameMatchesThePlatform() {
        String binary = ProgrammingToolchain.binaryName();
        if (System.getProperty("os.name", "").toLowerCase().contains("win")) {
            assertTrue(binary.endsWith(".exe"));
        } else {
            assertFalse(binary.endsWith(".exe"));
        }
    }
}
