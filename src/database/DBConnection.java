package database;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Properties;
import java.util.Set;

/**
 * Centralized JDBC connection manager for ExpenseMate.
 * Reads configuration from config/db.properties (if present),
 * then environment variables, and finally beginner-friendly defaults.
 * Credentials are never hardcoded across DAO or GUI classes and are never logged.
 */
public final class DBConnection {

    private static final String DEFAULT_HOST = "localhost";
    private static final String DEFAULT_PORT = "3306";
    private static final String DEFAULT_DB_NAME = "expense_tracker";
    private static final String DEFAULT_USER = "root";
    private static final String DEFAULT_PASSWORD = "";
    private static final String DEFAULT_PARAMS =
            "useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Kolkata";

    private static final Path CONFIG_FILE = Paths.get("config", "db.properties");
    private static final String MYSQL_DRIVER = "com.mysql.cj.jdbc.Driver";
    private static final String[] REQUIRED_TABLES = {
            "categories", "expenses", "receivables", "receivable_payments"
    };

    private static String host = DEFAULT_HOST;
    private static String port = DEFAULT_PORT;
    private static String dbName = DEFAULT_DB_NAME;
    private static String user = DEFAULT_USER;
    private static String password = DEFAULT_PASSWORD;
    private static String params = DEFAULT_PARAMS;

    static {
        loadConfiguration();
    }

    private DBConnection() {
        // Utility class
    }

    /**
     * Loads MySQL connection parameters from file/environment/defaults.
     */
    public static synchronized void loadConfiguration() {
        Properties props = new Properties();
        if (Files.exists(CONFIG_FILE)) {
            try (InputStream in = Files.newInputStream(CONFIG_FILE)) {
                props.load(in);
            } catch (IOException ignored) {
                // Fall back to environment variables and defaults if file cannot be read.
            }
        }

        host = resolveSetting(props, "db.host", "EXPENSEMATE_DB_HOST", DEFAULT_HOST);
        port = resolveSetting(props, "db.port", "EXPENSEMATE_DB_PORT", DEFAULT_PORT);
        dbName = resolveSetting(props, "db.name", "EXPENSEMATE_DB_NAME", DEFAULT_DB_NAME);
        user = resolveSetting(props, "db.user", "EXPENSEMATE_DB_USER", DEFAULT_USER);
        password = resolveSetting(props, "db.password", "EXPENSEMATE_DB_PASSWORD", DEFAULT_PASSWORD);
        params = resolveSetting(props, "db.params", "EXPENSEMATE_DB_PARAMS", DEFAULT_PARAMS);
    }

    private static String resolveSetting(Properties props, String propKey, String envKey, String fallback) {
        String value = props.getProperty(propKey);
        if (value != null && !value.trim().isEmpty()) {
            return propKey.equals("db.password") ? value : value.trim();
        }
        String env = System.getenv(envKey);
        if (env != null && !env.isEmpty()) {
            return propKey.equals("db.password") ? env : env.trim();
        }
        if (value != null) {
            return propKey.equals("db.password") ? value : value.trim();
        }
        return fallback;
    }

    /**
     * Updates runtime credentials and optionally persists them to config/db.properties.
     */
    public static synchronized void saveConfiguration(String newHost, String newPort, String newDbName,
                                                      String newUser, String newPassword, boolean persistToFile)
            throws IOException {
        host = (newHost == null || newHost.trim().isEmpty()) ? DEFAULT_HOST : newHost.trim();
        port = (newPort == null || newPort.trim().isEmpty()) ? DEFAULT_PORT : newPort.trim();
        dbName = (newDbName == null || newDbName.trim().isEmpty()) ? DEFAULT_DB_NAME : newDbName.trim();
        user = (newUser == null || newUser.trim().isEmpty()) ? DEFAULT_USER : newUser.trim();
        password = (newPassword == null) ? "" : newPassword;

        if (persistToFile) {
            Files.createDirectories(CONFIG_FILE.getParent());
            Properties props = new Properties();
            props.setProperty("db.host", host);
            props.setProperty("db.port", port);
            props.setProperty("db.name", dbName);
            props.setProperty("db.user", user);
            props.setProperty("db.password", password);
            props.setProperty("db.params", params);
            try (OutputStream out = Files.newOutputStream(CONFIG_FILE)) {
                props.store(out, "ExpenseMate Local MySQL Configuration");
            }
        }
    }

    /**
     * Opens and returns a new JDBC Connection to the configured MySQL database.
     *
     * @throws SQLException if the MySQL driver is missing or connection fails
     */
    public static Connection getConnection() throws SQLException {
        try {
            Class.forName(MYSQL_DRIVER);
        } catch (ClassNotFoundException ex) {
            throw new SQLException(
                    "MySQL Connector/J JDBC driver not found on classpath. "
                            + "Please place mysql-connector-j-*.jar inside the lib/ folder "
                            + "and run with -cp \"out:lib/*\" (macOS/Linux) or -cp \"out;lib/*\" (Windows).",
                    "08001", ex);
        }

        DriverManager.setLoginTimeout(5);
        return DriverManager.getConnection(buildJdbcUrl(), user, password);
    }

    /**
     * Tests candidate credentials WITHOUT mutating the active runtime configuration.
     *
     * @return null if connection succeeds, or a user-friendly error message if it fails
     */
    public static String testConnection(String candHost, String candPort, String candDbName,
                                        String candUser, String candPassword) {
        try {
            Class.forName(MYSQL_DRIVER);
        } catch (ClassNotFoundException ex) {
            return "MySQL Connector/J JDBC driver not found on classpath. "
                    + "Please place mysql-connector-j-*.jar inside the lib/ folder "
                    + "and run with -cp \"out:lib/*\" (macOS/Linux) or -cp \"out;lib/*\" (Windows).";
        }
        String h = (candHost == null || candHost.trim().isEmpty()) ? DEFAULT_HOST : candHost.trim();
        String p = (candPort == null || candPort.trim().isEmpty()) ? DEFAULT_PORT : candPort.trim();
        String d = (candDbName == null || candDbName.trim().isEmpty()) ? DEFAULT_DB_NAME : candDbName.trim();
        String u = (candUser == null || candUser.trim().isEmpty()) ? DEFAULT_USER : candUser.trim();
        String pw = (candPassword == null) ? "" : candPassword;
        String url = "jdbc:mysql://" + h + ":" + p + "/" + d
                + ((params != null && !params.isBlank()) ? ("?" + params) : "");

        DriverManager.setLoginTimeout(5);
        try (Connection conn = DriverManager.getConnection(url, u, pw)) {
            return conn.isValid(3) ? null : "Connection established, but database validation failed.";
        } catch (SQLException ex) {
            return formatSqlError(ex, u, h, p, d);
        } catch (Exception ex) {
            return "Unexpected database error: " + ex.getMessage();
        }
    }

    /**
     * Checks which required ExpenseMate tables exist using a static, parameter-free
     * JDBC Statement (safe because no user input is included in the SQL).
     *
     * @return list of missing required table names (empty when schema is complete)
     */
    public static List<String> getMissingTables() throws SQLException {
        Set<String> existing = new HashSet<>();
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SHOW TABLES")) {
            while (rs.next()) {
                existing.add(rs.getString(1).toLowerCase());
            }
        }
        List<String> missing = new ArrayList<>();
        for (String table : REQUIRED_TABLES) {
            if (!existing.contains(table)) {
                missing.add(table);
            }
        }
        return missing;
    }

    /**
     * Tests the current configuration without crashing.
     *
     * @return null if connection succeeds, or a user-friendly error message if it fails
     */
    public static String testConnection() {
        return testConnection(host, port, dbName, user, password);
    }

    /**
     * Builds the full JDBC connection URL without embedding credentials.
     */
    private static String buildJdbcUrl() {
        String base = "jdbc:mysql://" + host + ":" + port + "/" + dbName;
        if (params != null && !params.isBlank()) {
            return base + "?" + params;
        }
        return base;
    }

    /**
     * Returns a sanitized JDBC URL suitable for UI labels and error messages.
     */
    public static String getDisplayUrl() {
        return "jdbc:mysql://" + host + ":" + port + "/" + dbName;
    }

    public static String getHost() {
        return host;
    }

    public static String getPort() {
        return port;
    }

    public static String getDbName() {
        return dbName;
    }

    public static String getUser() {
        return user;
    }

    public static boolean hasPasswordConfigured() {
        return password != null && !password.isEmpty();
    }

    /**
     * Package-private accessor used solely by DatabaseConfigDialog when the user
     * chooses to keep the existing configured password while editing host/port/user.
     */
    static String getConfiguredPasswordForInternalUse() {
        return password;
    }

    /**
     * Converts raw SQLException details into clear, credential-safe messages for users.
     */
    public static String formatSqlError(SQLException ex) {
        return formatSqlError(ex, user, host, port, dbName);
    }

    private static String formatSqlError(SQLException ex, String targetUser,
                                         String targetHost, String targetPort, String targetDb) {
        if (ex == null) {
            return "Unknown database error.";
        }
        String rawMsg = (ex.getMessage() == null) ? "" : ex.getMessage();
        String lower = rawMsg.toLowerCase();

        if (rawMsg.contains("Connector/J JDBC driver not found")) {
            return rawMsg;
        }
        if (ex.getErrorCode() == 1045 || lower.contains("access denied")) {
            return "MySQL access denied for user '" + targetUser
                    + "'. Please verify your username and password in DB Settings.";
        }
        if (ex.getErrorCode() == 1049 || lower.contains("unknown database")) {
            return "Database '" + targetDb + "' does not exist. "
                    + "Please run database/expense_tracker.sql in MySQL first.";
        }
        if (ex.getErrorCode() == 1146 || lower.contains("doesn't exist")) {
            return "A required table is missing in '" + targetDb + "'. "
                    + "Please run database/expense_tracker.sql or database/migrate_v1_to_v2.sql (safe for existing data).";
        }
        if (ex.getErrorCode() == 3819 || lower.contains("check constraint")) {
            return "Data rejected by database validation rule: please verify amounts, text fields, and dates.";
        }
        if (lower.contains("communications link failure")
                || lower.contains("connection refused")
                || "08S01".equals(ex.getSQLState())) {
            return "Could not reach MySQL server at " + targetHost + ":" + targetPort
                    + ". Ensure the MySQL service is running and try again.";
        }
        return "Database error (Code " + ex.getErrorCode() + "): " + rawMsg;
    }
}
