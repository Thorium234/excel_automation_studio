package com.excelstudio.programming;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Random;

import com.excelstudio.model.TaskDifficulty;

/**
 * Generates small, self-contained stdin/stdout exercises in each supported language.
 *
 * <p>Expected outputs are derived from the same values that are placed in the test
 * input, so an exercise can never expect output that its own input cannot produce.
 */
public final class ProgrammingExerciseGenerator {
    private static final String[] WORDS = {
            "level", "river", "planet", "coding", "excel", "window",
            "garden", "pencil", "orange", "silver", "banana", "keyboard"
    };

    private final Random random;

    public ProgrammingExerciseGenerator() {
        this(new Random());
    }

    public ProgrammingExerciseGenerator(Random random) {
        this.random = Objects.requireNonNull(random, "random");
    }

    public ProgrammingExercise generate(Language language, TaskDifficulty difficulty) {
        Objects.requireNonNull(language, "language");
        Objects.requireNonNull(difficulty, "difficulty");

        ExerciseKind kind = switch (difficulty) {
            case BASIC -> random.nextBoolean() ? ExerciseKind.SUM : ExerciseKind.PARITY;
            case INTERMEDIATE -> ExerciseKind.REVERSE;
            case ADVANCED -> ExerciseKind.VOWELS;
        };

        List<ProgrammingTestCase> tests = tests(kind, difficulty);
        String title = title(kind);
        String description = description(kind);
        List<String> instructions = List.of(
                "Write a complete program in " + language.displayName() + ".",
                "Read the required value(s) from standard input.",
                "Print only the requested result to standard output.",
                "Save the program as " + language.fileName() + ".");

        return new ProgrammingExercise(null, title, description, instructions, language,
                difficulty, language.fileName(), source(kind, language), tests);
    }

    private static String title(ExerciseKind kind) {
        return switch (kind) {
            case SUM -> "Sum two numbers";
            case PARITY -> "Even or odd";
            case REVERSE -> "Reverse a word";
            case VOWELS -> "Count vowels";
        };
    }

    private static String description(ExerciseKind kind) {
        return switch (kind) {
            case SUM -> "Read two integers on one line and print their sum.";
            case PARITY -> "Read one integer and print \"even\" or \"odd\".";
            case REVERSE -> "Read one word and print it backwards.";
            case VOWELS -> "Read one lowercase word and print how many vowels it contains.";
        };
    }

    private List<ProgrammingTestCase> tests(ExerciseKind kind, TaskDifficulty difficulty) {
        int cases = difficulty == TaskDifficulty.BASIC ? 2 : 3;
        List<ProgrammingTestCase> tests = new ArrayList<>(cases);
        switch (kind) {
            case SUM -> {
                for (int i = 0; i < cases; i++) {
                    int a = 1 + random.nextInt(90);
                    int b = 1 + random.nextInt(90);
                    tests.add(new ProgrammingTestCase("sum of " + a + " and " + b,
                            a + " " + b, Integer.toString(a + b)));
                }
            }
            case PARITY -> {
                int even = 2 * (1 + random.nextInt(40));
                int odd = 2 * random.nextInt(40) + 1;
                tests.add(new ProgrammingTestCase("even number " + even,
                        Integer.toString(even), "even"));
                tests.add(new ProgrammingTestCase("odd number " + odd,
                        Integer.toString(odd), "odd"));
                if (cases > 2) {
                    int value = 1 + random.nextInt(200);
                    tests.add(new ProgrammingTestCase("value " + value, Integer.toString(value),
                            value % 2 == 0 ? "even" : "odd"));
                }
            }
            case REVERSE -> {
                List<String> words = pickWords(cases);
                for (String word : words) {
                    tests.add(new ProgrammingTestCase("reverse '" + word + "'", word,
                            new StringBuilder(word).reverse().toString()));
                }
            }
            case VOWELS -> {
                List<String> words = pickWords(cases);
                for (String word : words) {
                    tests.add(new ProgrammingTestCase("vowels in '" + word + "'", word,
                            Integer.toString(countVowels(word))));
                }
            }
        }
        return tests;
    }

    private List<String> pickWords(int count) {
        List<String> words = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            words.add(WORDS[random.nextInt(WORDS.length)].toLowerCase(Locale.ROOT));
        }
        if (count > 1 && words.stream().distinct().count() == 1) {
            words.set(count - 1, "palindrome".equals(words.get(0)) ? "excel" : "level");
        }
        return words;
    }

    private static int countVowels(String word) {
        int count = 0;
        for (char character : word.toCharArray()) {
            if ("aeiou".indexOf(character) >= 0) {
                count++;
            }
        }
        return count;
    }

    private static String source(ExerciseKind kind, Language language) {
        return switch (language) {
            case JAVA -> javaSource(kind);
            case PYTHON -> pythonSource(kind);
            case C -> cSource(kind);
            case GO -> goSource(kind);
        };
    }

    private static String javaSource(ExerciseKind kind) {
        String body = switch (kind) {
            case SUM -> """
                    int a = scanner.nextInt();
                    int b = scanner.nextInt();
                    System.out.println(a + b);""";
            case PARITY -> """
                    int number = scanner.nextInt();
                    System.out.println(number % 2 == 0 ? "even" : "odd");""";
            case REVERSE -> """
                    String word = scanner.next();
                    System.out.println(new StringBuilder(word).reverse().toString());""";
            case VOWELS -> """
                    String word = scanner.next();
                    int count = 0;
                    for (char character : word.toCharArray()) {
                        if ("aeiou".indexOf(character) >= 0) {
                            count++;
                        }
                    }
                    System.out.println(count);""";
        };

        return """
                import java.util.Scanner;

                public class Main {
                    public static void main(String[] args) {
                        Scanner scanner = new Scanner(System.in);
                %s
                    }
                }
                """.formatted(indent(body, "        "));
    }

    private static String pythonSource(ExerciseKind kind) {
        String body = switch (kind) {
            case SUM -> """
                    data = sys.stdin.read().split()
                    print(int(data[0]) + int(data[1]))""";
            case PARITY -> """
                    data = sys.stdin.read().split()
                    print("even" if int(data[0]) % 2 == 0 else "odd")""";
            case REVERSE -> """
                    data = sys.stdin.read().split()
                    print(data[0][::-1])""";
            case VOWELS -> """
                    data = sys.stdin.read().split()
                    print(sum(1 for character in data[0] if character in "aeiou"))""";
        };

        return """
                import sys


                def main():
                %s


                if __name__ == "__main__":
                    main()
                """.formatted(indent(body, "    "));
    }

    private static String cSource(ExerciseKind kind) {
        String includes = kind == ExerciseKind.SUM || kind == ExerciseKind.PARITY
                ? "#include <stdio.h>"
                : "#include <stdio.h>\n#include <string.h>";
        String body = switch (kind) {
            case SUM -> """
                    int a;
                    int b;
                    if (scanf("%d %d", &a, &b) != 2) {
                        return 1;
                    }
                    printf("%d\\n", a + b);""";
            case PARITY -> """
                    int number;
                    if (scanf("%d", &number) != 1) {
                        return 1;
                    }
                    printf("%s\\n", number % 2 == 0 ? "even" : "odd");""";
            case REVERSE -> """
                    char word[128];
                    if (scanf("%127s", word) != 1) {
                        return 1;
                    }
                    size_t length = strlen(word);
                    for (size_t index = length; index > 0; index--) {
                        putchar(word[index - 1]);
                    }
                    putchar('\\n');""";
            case VOWELS -> """
                    char word[128];
                    if (scanf("%127s", word) != 1) {
                        return 1;
                    }
                    int count = 0;
                    for (size_t index = 0; word[index] != '\\0'; index++) {
                        char character = word[index];
                        if (character == 'a' || character == 'e' || character == 'i'
                                || character == 'o' || character == 'u') {
                            count++;
                        }
                    }
                    printf("%d\\n", count);""";
        };

        return """
                %s

                int main(void) {
                %s
                    return 0;
                }
                """.formatted(includes, indent(body, "    "));
    }

    private static String goSource(ExerciseKind kind) {
        String body = switch (kind) {
            case SUM -> """
                    var a int
                    var b int
                    fmt.Fscan(reader, &a, &b)
                    fmt.Println(a + b)""";
            case PARITY -> """
                    var number int
                    fmt.Fscan(reader, &number)
                    if number%2 == 0 {
                        fmt.Println("even")
                    } else {
                        fmt.Println("odd")
                    }""";
            case REVERSE -> """
                    var word string
                    fmt.Fscan(reader, &word)
                    runes := []rune(word)
                    for i, j := 0, len(runes)-1; i < j; i, j = i+1, j-1 {
                        runes[i], runes[j] = runes[j], runes[i]
                    }
                    fmt.Println(string(runes))""";
            case VOWELS -> """
                    var word string
                    fmt.Fscan(reader, &word)
                    count := 0
                    for _, character := range word {
                        switch character {
                        case 'a', 'e', 'i', 'o', 'u':
                            count++
                        }
                    }
                    fmt.Println(count)""";
        };

        return """
                package main

                import (
                    "bufio"
                    "fmt"
                    "os"
                )

                func main() {
                    reader := bufio.NewReader(os.Stdin)
                %s
                }
                """.formatted(indent(body, "    "));
    }

    private static String indent(String text, String prefix) {
        return text.lines()
                .map(line -> line.isEmpty() ? line : prefix + line)
                .reduce((left, right) -> left + "\n" + right)
                .orElse("");
    }

    private enum ExerciseKind {
        SUM, PARITY, REVERSE, VOWELS
    }
}
