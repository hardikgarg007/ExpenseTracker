package com.expensetracker.service;

import com.expensetracker.exception.InvalidExpenseException;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.logging.Logger;

/**
 * Loads the bundled sample dataset (src/main/resources/sample_expenses.csv) into the database.
 * Runs automatically on the first start (empty database) and from File > Reload sample dataset.
 */
public final class DatasetLoader {

    private static final Logger LOG = Logger.getLogger(DatasetLoader.class.getName());
    private static final String SAMPLE_FILE = "/sample_expenses.csv";

    private DatasetLoader() {
    }

    /** Replaces all data with the sample dataset. Returns the number of rows loaded. */
    public static int loadSampleData(ExpenseService service) throws IOException, InvalidExpenseException {
        try (InputStream in = DatasetLoader.class.getResourceAsStream(SAMPLE_FILE)) {
            if (in == null) {
                throw new IOException("sample_expenses.csv not found in resources");
            }
            CsvService.ImportResult result = new CsvService().read(new InputStreamReader(in, StandardCharsets.UTF_8));
            result.getErrors().forEach(err -> LOG.warning("Sample data: " + err));
            service.replaceAll(result.getExpenses());
            LOG.info("Loaded " + result.getExpenses().size() + " sample expenses");
            return result.getExpenses().size();
        }
    }
}
