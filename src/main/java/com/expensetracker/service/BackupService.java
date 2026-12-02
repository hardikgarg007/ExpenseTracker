package com.expensetracker.service;

import com.expensetracker.model.Expense;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

/**
 * Backup / restore using Object Serialization (BYTE streams).
 * Serialization = converting objects into bytes (ObjectOutputStream).
 * Deserialization = rebuilding the objects from those bytes (ObjectInputStream).
 */
public class BackupService {

    private static final Logger LOG = Logger.getLogger(BackupService.class.getName());

    public void save(List<Expense> expenses, Path file) throws IOException {
        try (ObjectOutputStream out = new ObjectOutputStream(
                new BufferedOutputStream(Files.newOutputStream(file)))) {
            out.writeObject(new ArrayList<>(expenses));   // ArrayList and Expense are both Serializable
        }
        LOG.info("Serialized " + expenses.size() + " expenses to " + file);
    }

    public List<Expense> load(Path file) throws IOException, ClassNotFoundException {
        try (ObjectInputStream in = new ObjectInputStream(
                new BufferedInputStream(Files.newInputStream(file)))) {
            Object obj = in.readObject();
            if (!(obj instanceof List<?>)) {
                throw new IOException("This file is not an Expense Tracker backup");
            }
            List<Expense> expenses = new ArrayList<>();
            for (Object item : (List<?>) obj) {
                if (!(item instanceof Expense)) {
                    throw new IOException("This file is not an Expense Tracker backup");
                }
                expenses.add((Expense) item);
            }
            LOG.info("Deserialized " + expenses.size() + " expenses from " + file);
            return expenses;
        }
    }
}
