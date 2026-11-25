package com.excelstudio.programming;

import java.nio.charset.StandardCharsets;

/**
 * Test helper: echoes standard input to standard output.
 */
public final class EchoMain {
    public static void main(String[] args) throws Exception {
        String input = new String(System.in.readAllBytes(), StandardCharsets.UTF_8);
        System.out.print(input);
    }
}
