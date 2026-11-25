package com.excelstudio.programming;

/**
 * Languages supported by the programming practice module.
 *
 * <p>Each language declares the source file it uses. Build and run commands are
 * resolved at execution time by {@link ProgrammingToolchain}; the module never
 * assumes that an optional toolchain is installed.
 */
public enum Language {
    JAVA("Java", "Main.java", true),
    PYTHON("Python", "main.py", false),
    C("C", "main.c", true),
    GO("Go", "main.go", true);

    private final String displayName;
    private final String fileName;
    private final boolean compiled;

    Language(String displayName, String fileName, boolean compiled) {
        this.displayName = displayName;
        this.fileName = fileName;
        this.compiled = compiled;
    }

    public String displayName() {
        return displayName;
    }

    public String fileName() {
        return fileName;
    }

    public boolean isCompiled() {
        return compiled;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
