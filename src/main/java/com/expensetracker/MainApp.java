package com.expensetracker;

import com.expensetracker.dao.ExpenseDAOImpl;
import com.expensetracker.db.DBConnection;
import com.expensetracker.service.DatasetLoader;
import com.expensetracker.service.ExpenseService;
import com.expensetracker.ui.Dialogs;
import com.expensetracker.ui.MainView;
import com.expensetracker.util.AppLogger;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.net.URL;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * JavaFX Application class. Shows the 3 lifecycle methods:
 *   init()  - runs first, on a background thread: prepare the database (no UI work here)
 *   start() - runs on the JavaFX Application Thread: build the Stage and Scene
 *   stop()  - runs when the window is closed
 */
public class MainApp extends Application {

    private static final Logger LOG = Logger.getLogger(MainApp.class.getName());

    private ExpenseService expenseService;
    private String startupError;

    @Override
    public void init() {
        AppLogger.setup();
        LOG.info("init(): starting Expense Tracker");
        try {
            DBConnection.initializeDatabase();
            ExpenseService service = new ExpenseService(new ExpenseDAOImpl());
            if (service.countExpenses() == 0) {
                try {
                    int loaded = DatasetLoader.loadSampleData(service);
                    LOG.info("init(): empty database, loaded " + loaded + " sample expenses");
                } catch (Exception ex) {
                    LOG.log(Level.WARNING, "Could not load the sample dataset", ex);
                }
            }
            expenseService = service;
        } catch (RuntimeException ex) {
            startupError = ex.getMessage();
            LOG.log(Level.SEVERE, "init(): could not open the database", ex);
        }
    }

    @Override
    public void start(Stage stage) {
        LOG.info("start(): building the user interface");
        if (expenseService == null) {
            Dialogs.showError("Startup error", "Could not open the database.\n\n" + startupError);
            Platform.exit();
            return;
        }

        MainView mainView = new MainView(stage, expenseService);
        Scene scene = new Scene(mainView.getRoot(), 1240, 760);
        URL css = getClass().getResource("/styles.css");
        if (css != null) {
            scene.getStylesheets().add(css.toExternalForm());
        }

        stage.setTitle("Expense Tracker - JavaFX + JDBC (SQLite)");
        stage.setMinWidth(1040);
        stage.setMinHeight(640);
        stage.setScene(scene);
        stage.show();
    }

    @Override
    public void stop() {
        LOG.info("stop(): application closed");
    }
}
