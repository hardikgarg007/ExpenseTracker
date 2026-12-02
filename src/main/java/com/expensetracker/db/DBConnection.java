package com.expensetracker.db;

import com.expensetracker.exception.DataAccessException;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Creates JDBC connections.
 * Connection settings are read from the configuration file src/main/resources/db.properties,
 * so the database can be changed (e.g. SQLite -> MySQL) without touching Java code.
 */
public final class DBConnection {

    private static final Logger LOG = Logger.getLogger(DBConnection.class.getName());
    private static final String CONFIG_FILE = "/db.properties";
    private static final Properties PROPS = new Properties();

    private static final String CREATE_TABLE_SQL =
            "CREATE TABLE IF NOT EXISTS expenses ("
            + " id INTEGER PRIMARY KEY AUTOINCREMENT,"
            + " expense_date TEXT NOT NULL,"            // stored as ISO text: YYYY-MM-DD
            + " category TEXT NOT NULL,"
            + " amount REAL NOT NULL CHECK (amount > 0),"
            + " payment_method TEXT NOT NULL,"
            + " description TEXT,"
            + " recurring INTEGER NOT NULL DEFAULT 0"   // 0 = false, 1 = true
            + ")";

    // static block runs once, when the class is first used
    static {
        try (InputStream in = DBConnection.class.getResourceAsStream(CONFIG_FILE)) {
            if (in != null) {
                PROPS.load(in);
                LOG.info("Loaded database settings from db.properties");
            } else {
                LOG.warning("db.properties not found - using default SQLite settings");
            }
        } catch (IOException e) {
            LOG.log(Level.WARNING, "Could not read db.properties - using defaults", e);
        }

        // Step 1 of JDBC: load/register the driver class
        String driver = PROPS.getProperty("db.driver", "org.sqlite.JDBC");
        try {
            Class.forName(driver);
        } catch (ClassNotFoundException e) {
            LOG.severe("JDBC driver not found: " + driver + " (check the dependency in pom.xml)");
        }
    }

    private DBConnection() {
    }

    public static String getUrl() {
        return PROPS.getProperty("db.url", "jdbc:sqlite:expense_tracker.db");
    }

    /** Step 2 of JDBC: open a connection using DriverManager. Caller must close it (try-with-resources). */
    public static Connection getConnection() throws SQLException {
        String user = PROPS.getProperty("db.user", "");
        if (user.isBlank()) {
            return DriverManager.getConnection(getUrl());
        }
        return DriverManager.getConnection(getUrl(), user, PROPS.getProperty("db.password", ""));
    }

    /** Creates the expenses table if it does not exist yet. Called once from MainApp.init(). */
    public static void initializeDatabase() {
        try (Connection con = getConnection();
             Statement st = con.createStatement()) {
            st.execute(CREATE_TABLE_SQL);
            LOG.info("Database ready at " + getUrl());
        } catch (SQLException e) {
            throw new DataAccessException("Could not create/open the database (" + getUrl() + "): " + e.getMessage(), e);
        }
    }
}
