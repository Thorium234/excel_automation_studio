package com.excelstudio.programming;

/**
 * Test helper: stays alive long enough to exercise process timeouts.
 */
public final class SleepMain {
    public static void main(String[] args) throws Exception {
        Thread.sleep(30_000);
    }
}
