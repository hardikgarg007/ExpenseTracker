package com.expensetracker.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

/**
 * Configures java.util.logging (JUL) once at start-up.
 * Every class then just does: Logger.getLogger(MyClass.class.getName())
 * Log messages go to the console AND to logs/app.log.
 */
public final class AppLogger {

    private static boolean configured = false;

    private AppLogger() {
    }

    public static synchronized void setup() {
        if (configured) {
            return;
        }
        // Format: [2026-12-02 10:15:30] [INFO] com.expensetracker.dao.ExpenseDAOImpl - message
        System.setProperty("java.util.logging.SimpleFormatter.format",
                "[%1$tF %1$tT] [%4$s] %3$s - %5$s%6$s%n");
        try {
            Files.createDirectories(Path.of("logs"));
            FileHandler fileHandler = new FileHandler("logs/app.log", 1_000_000, 1, true);
            fileHandler.setFormatter(new SimpleFormatter());
            Logger root = Logger.getLogger("");
            root.addHandler(fileHandler);
            root.setLevel(Level.INFO);
            configured = true;
        } catch (IOException e) {
            Logger.getLogger(AppLogger.class.getName())
                  .log(Level.WARNING, "Could not create logs/app.log, logging to console only", e);
        }
    }
}
