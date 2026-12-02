package com.expensetracker.ui;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.layout.Region;
import javafx.stage.FileChooser;
import javafx.stage.Window;

import java.io.File;
import java.nio.file.Path;
import java.util.Optional;

/** Helper for alerts (user feedback), confirmations and file choosers. */
public final class Dialogs {

    private Dialogs() {
    }

    public static void showInfo(String title, String message) {
        show(Alert.AlertType.INFORMATION, title, message);
    }

    public static void showWarning(String title, String message) {
        show(Alert.AlertType.WARNING, title, message);
    }

    public static void showError(String title, String message) {
        show(Alert.AlertType.ERROR, title, message);
    }

    /** Returns true only if the user clicked "Yes". */
    public static boolean confirm(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, message, ButtonType.YES, ButtonType.NO);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
        Optional<ButtonType> answer = alert.showAndWait();
        return answer.isPresent() && answer.get() == ButtonType.YES;
    }

    public static Path chooseOpenFile(Window owner, String title, String filterName, String pattern) {
        FileChooser chooser = createChooser(title, filterName, pattern);
        File file = chooser.showOpenDialog(owner);
        return file == null ? null : file.toPath();
    }

    public static Path chooseSaveFile(Window owner, String title, String filterName, String pattern, String initialName) {
        FileChooser chooser = createChooser(title, filterName, pattern);
        chooser.setInitialFileName(initialName);
        File file = chooser.showSaveDialog(owner);
        return file == null ? null : file.toPath();
    }

    private static FileChooser createChooser(String title, String filterName, String pattern) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(title);
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(filterName, pattern));
        File dataFolder = new File("data").getAbsoluteFile();
        if (dataFolder.isDirectory()) {
            chooser.setInitialDirectory(dataFolder);    // open in the project's data/ folder
        }
        return chooser;
    }

    private static void show(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
        alert.showAndWait();
    }
}
