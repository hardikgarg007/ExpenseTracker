package com.expensetracker;

import javafx.application.Application;

/**
 * Entry point. RUN THIS CLASS.
 *
 * Why a separate launcher? When JavaFX jars are on the normal classpath (as with Maven in VS Code /
 * IntelliJ), starting a class that itself extends Application fails with
 * "JavaFX runtime components are missing". Starting from a plain class avoids that.
 */
public final class Launcher {

    private Launcher() {
    }

    public static void main(String[] args) {
        Application.launch(MainApp.class, args);
    }
}
