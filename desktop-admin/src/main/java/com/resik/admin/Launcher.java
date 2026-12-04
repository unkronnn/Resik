package com.resik.admin;

/**
 * Non-Application entry point required when launching a shaded JavaFX JAR
 * (and Launch4j EXE) from the classpath without a separate JavaFX module path.
 */
public final class Launcher {

    private Launcher() { }

    public static void main(String[] args) {
        ResikDesktopApp.main(args);
    }
}
