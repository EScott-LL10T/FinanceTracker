package com.financetracker;


import com.financetracker.errors.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;

public class DatabaseHelper {
    private static final Logger log = LoggerFactory.getLogger(DatabaseHelper.class);

    // Stored in the user's fixed application data directory (e.g. %LOCALAPPDATA%\FinanceTracker\finance.db)
    private static String getDatabaseUrl() {
        return AppPaths.getDatabaseUrl();
    }

    public static Connection connect() throws SQLException {
        return DriverManager.getConnection(getDatabaseUrl());
    }

    /* All money columns (transaction amounts, profile debt and salary) are stored as INTEGER pence. */

    private static void setPence(PreparedStatement stmt, int index, BigDecimal amount) throws SQLException {
        stmt.setLong(index, Money.toPence(amount));
    }

    private static BigDecimal getPence(ResultSet rs, String column) throws SQLException {
        return Money.fromPence(rs.getLong(column));
    }

    public static boolean initializeDatabase() {

        // sql strings for creating the table if not already created normalized to 3NF/BCNF
        String createTableSQL = """
        CREATE TABLE IF NOT EXISTS transactions (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        profileId INTEGER NOT NULL,
        amountPence INTEGER NOT NULL, -- money in whole pence, e.g. 1250 = 12.50 pounds
        categoryId INTEGER NOT NULL,
        description TEXT NOT NULL,
        createdAt VARCHAR(255) NOT NULL,
        transactionTypeId INTEGER NOT NULL,
        FOREIGN KEY (profileId) REFERENCES profile(id),
        FOREIGN KEY (categoryId) REFERENCES categories(id),
        FOREIGN KEY (transactionTypeId) REFERENCES transactionType(id)
        );
        """;

        String createProfileTableSQL = """
        CREATE TABLE IF NOT EXISTS profile (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        name TEXT NOT NULL,
        roleId INTEGER NOT NULL,
        debtPence INTEGER NOT NULL DEFAULT 0, -- money in whole pence, e.g. 1250 = 12.50 pounds
        salaryPence INTEGER NOT NULL, -- money in whole pence, e.g. 3000000 = 30000.00 pounds
        createdAt VARCHAR(255) NOT NULL,
        FOREIGN KEY (roleId) REFERENCES roles(id)
        );
        """;

        String createCategoryTableSQL = """
        CREATE TABLE IF NOT EXISTS categories (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        name VARCHAR(255) NOT NULL UNIQUE
        );
        """;

        String createRoleTableSQL = """
        CREATE TABLE IF NOT EXISTS roles (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        name VARCHAR(255) NOT NULL UNIQUE
        );
        """;

        String createTransactionTypeSQL = """
        CREATE TABLE IF NOT EXISTS transactionType (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        name VARCHAR(255) NOT NULL UNIQUE
        );
        """;

        try (Connection conn = connect();
             Statement stmt = conn.createStatement()) {
            stmt.execute(createCategoryTableSQL);
            stmt.execute(createRoleTableSQL);
            stmt.execute(createProfileTableSQL);
            stmt.execute(createTableSQL);
            stmt.execute(createTransactionTypeSQL);
            insertDefaultRoles();
            insertDefaultTransactionTypes();
            log.info("Database initialized and tables verified.");
        } catch (SQLException e) {
            log.error("Database initialization failed", e);
            return false;
        } catch (IllegalSQLMethodException e) {
            log.error("Failed to seed default database lookup values", e);
            return false;
        }
        return true;
    }

    /* ************************************************************************************************************** */
    /*                                               Roles TABLE                                                      */
    /* ************************************************************************************************************** */

    public static void insertDefaultRoles() throws IllegalSQLMethodException {

        String sql = "INSERT OR IGNORE INTO roles (name) VALUES (?)";

        try (Connection conn = connect();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, "Student");
            stmt.executeUpdate();

            stmt.setString(1, "Employed");
            stmt.executeUpdate();

        } catch (SQLException e) {
            log.error("SQL error in insertDefaultRoles", e);
            throw new IllegalSQLMethodException("insertDefaultRoles", e);
        }
    }

    public static int getRoleId(String role) throws IllegalRoleArgumentException, IllegalSQLMethodException {
        String sql = "SELECT id FROM roles WHERE name = ?";

        try (Connection conn = connect();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, role);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("id");
                }
            }

        } catch (SQLException e) {
            log.error("SQL error in getRoleId for role={}", role, e);
            throw new IllegalSQLMethodException("getRoleId", e);
        }

        throw new IllegalRoleArgumentException();
    }

    /* ************************************************************************************************************** */
    /*                                               Category TABLE                                                   */
    /* ************************************************************************************************************** */

    public static int getCategoryId(String category) throws IllegalCategoryArgumentException,
            IllegalAddCategoryException, IllegalSQLMethodException {

        String sql = "SELECT id FROM categories WHERE name = ?";

        try (Connection conn = connect();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, category);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("id");
                }
            }

            return addCategory(category);

        } catch (SQLException e) {
            log.error("SQL error in getCategoryId for category={}", category, e);
            throw new IllegalSQLMethodException("getCategoryId", e);

        } catch (IllegalSQLMethodException e) {
            log.error("Failed to create missing category={}", category, e);
        }

        throw new IllegalCategoryArgumentException();
    }

    public static int addCategory(String category) throws IllegalAddCategoryException, IllegalSQLMethodException {

        String sql = "INSERT INTO categories (name) VALUES (?)";

        try (Connection conn = connect();
             PreparedStatement stmt = conn.prepareStatement(
                     sql,
                     Statement.RETURN_GENERATED_KEYS)) {

            stmt.setString(1, category);
            stmt.executeUpdate();

            try (ResultSet rs = stmt.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }

        } catch (SQLException e) {
            log.error("SQL error in addCategory for category={}", category, e);
            throw new IllegalSQLMethodException("addCategory", e);
        }

        throw new IllegalAddCategoryException();
    }

    /* ************************************************************************************************************** */
    /*                                          TransactionType TABLE                                                 */
    /* ************************************************************************************************************** */

    public static void insertDefaultTransactionTypes() throws IllegalSQLMethodException {

        String sql = "INSERT OR IGNORE INTO transactionType (name) VALUES (?)";

        try (Connection conn = connect();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, "Income");
            stmt.executeUpdate();

            stmt.setString(1, "Expense");
            stmt.executeUpdate();

        } catch (SQLException e) {
            log.error("SQL error in insertDefaultTransactionTypes", e);
            throw new IllegalSQLMethodException("insertDefaultTransactionTypes", e);
        }
    }

    public static int getTransactionTypeId(String type) throws IllegalTransactionTypeArgumentException,
            IllegalSQLMethodException {

        String sql = "SELECT id FROM transactionType WHERE name = ?";

        try (Connection conn = connect();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, type);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("id");
                }
            }

        } catch (SQLException e) {
            log.error("SQL error in getTransactionTypeId for type={}", type, e);
            throw new IllegalSQLMethodException("getTransactionTypeId", e);
        }
        throw new IllegalTransactionTypeArgumentException();
    }

    /* ************************************************************************************************************** */
    /*                                               PROFILE TABLE                                                    */
    /* ************************************************************************************************************** */

    public static void createNewUser(String name, String role, BigDecimal debt, BigDecimal salary) throws IllegalSQLMethodException {
        int roleId;
        try {
            roleId = getRoleId(role);
        } catch (IllegalRoleArgumentException e) {
            log.warn("Invalid role '{}' when creating user '{}'", role, name, e);
            return;
        } catch (IllegalSQLMethodException e) {
            log.error("Failed to look up role '{}' when creating user '{}'", role, name, e);
            return;
        }

        String sql = """
        INSERT INTO profile (name, roleId, debtPence, salaryPence, createdAt)
        VALUES (?, ?, ?, ?, ?)
        """;

        try (Connection conn = DatabaseHelper.connect();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, name);
            stmt.setInt(2, roleId);
            setPence(stmt, 3, debt);
            setPence(stmt, 4, salary);
            stmt.setString(5, LocalDateTime.now().toString());

            stmt.executeUpdate();

        } catch (SQLException e) {
            log.error("SQL error in createNewUser for name={}", name, e);
            throw new IllegalSQLMethodException("createNewUser", e);
        }
    }

    public static boolean newUser() throws IllegalSQLMethodException {
        String sql = "SELECT COUNT(1) FROM profile ";

        try (Connection conn = connect();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            if (rs.next()) {
                int rowCount = rs.getInt(1);
                return rowCount == 0;
            }

        } catch (SQLException e) {
            log.error("SQL error in newUser", e);
            throw new IllegalSQLMethodException("newUser", e);
        }
        return false;
    }

    public static Profile getProfile() throws IllegalSQLMethodException {
        String sql = """
            SELECT profile.*, roles.name AS role
            FROM profile
            JOIN roles ON profile.roleId = roles.id
            """;
        try (Connection conn = DatabaseHelper.connect();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            if (rs.next()) {
                String name = rs.getString("name");
                String role = rs.getString("role");
                BigDecimal debt = getPence(rs, "debtPence");
                BigDecimal salary = getPence(rs, "salaryPence");
                int id = rs.getInt("id");
                String createdAt = rs.getString("createdAt");
                return new Profile(name, role, debt, salary, createdAt, id);
            }

        } catch (SQLException e) {
            log.error("SQL error in getProfile", e);
            throw new IllegalSQLMethodException("getProfile", e);
        }
        return null;
    }

    public static void updateProfile(int id, String name, String role, BigDecimal debt, BigDecimal salary) throws
            IllegalSQLMethodException {

        int roleId;
        try {
            roleId = getRoleId(role);
        } catch (IllegalRoleArgumentException e) {
            log.warn("Invalid role '{}' when updating profile id={}", role, id, e);
            return;
        } catch (IllegalSQLMethodException e) {
            log.error("Failed to look up role '{}' when updating profile id={}", role, id, e);
            return;
        }

        String sql = "UPDATE profile SET name = ?, roleId = ?, debtPence = ?, salaryPence = ? WHERE id = ? ";

        try (Connection conn = connect();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, name);
            stmt.setInt(2, roleId);
            setPence(stmt, 3, debt);
            setPence(stmt, 4, salary);
            stmt.setInt(5, id);

            stmt.executeUpdate();

        } catch (SQLException e) {
            log.error("SQL error in updateProfile for id={}", id, e);
            throw new IllegalSQLMethodException("updateProfile", e);
        }
    }

    /** Adjusts a profile's stored debt by {@code delta} (negative to pay down, positive to restore), clamped at 0. */
    public static void adjustProfileDebt(int profileId, BigDecimal delta) throws IllegalSQLMethodException {
        long deltaPence = Money.toPence(delta);
        if (deltaPence == 0) {
            return;
        }

        String sql = "UPDATE profile SET debtPence = MAX(0, debtPence + ?) WHERE id = ?";

        try (Connection conn = connect();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setLong(1, deltaPence);
            stmt.setInt(2, profileId);
            stmt.executeUpdate();

        } catch (SQLException e) {
            log.error("SQL error in adjustProfileDebt for profileId={}", profileId, e);
            throw new IllegalSQLMethodException("adjustProfileDebt", e);
        }
    }

    /* ****************************************************************************************************************/
    /*                                         TRANSACTIONS TABLE                                                     */
    /* ****************************************************************************************************************/

    public static void addTransaction(BigDecimal amount, String category, String description, String createdAt,
                                      int profileId, String transactionType) throws IllegalSQLMethodException {

        int categoryId;
        try {
            categoryId = getCategoryId(category);
        } catch (IllegalCategoryArgumentException e) {
            log.warn("Invalid category '{}' when adding transaction for profileId={}", category, profileId, e);
            return;
        } catch (IllegalAddCategoryException e) {
            log.error("Failed to add category '{}' for profileId={}", category, profileId, e);
            return;
        } catch (IllegalSQLMethodException e) {
            log.error("SQL error resolving category '{}' for profileId={}", category, profileId, e);
            return;
        }

        int transactionId;
        try {
            transactionId = getTransactionTypeId(transactionType);
        } catch (IllegalTransactionTypeArgumentException e) {
            log.warn("Invalid transactionType '{}' for profileId={}", transactionType, profileId, e);
            return;
        } catch (IllegalSQLMethodException e) {
            log.error("SQL error resolving transactionType '{}' for profileId={}", transactionType, profileId, e);
            return;
        }

        String sql = """
        INSERT INTO transactions (profileId, amountPence, categoryId, description, createdAt, transactionTypeId)
        VALUES (?, ?, ?, ?, ?, ?)
        """;

        try (Connection conn = DatabaseHelper.connect();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, profileId);
            setPence(stmt, 2, amount);
            stmt.setInt(3, categoryId);
            stmt.setString(4, description);
            stmt.setString(5, createdAt);
            stmt.setInt(6, transactionId);

            stmt.executeUpdate();

        } catch (SQLException e) {
            log.error("SQL error in addTransaction for profileId={}", profileId, e);
            throw new IllegalSQLMethodException("addTransaction", e);
        }
    }

    public static ArrayList<Transaction> getTransactions(int profileId) throws IllegalSQLMethodException {
        ArrayList<Transaction> transactions = new ArrayList<>();
        String sql = """
        SELECT t.id,
               t.amountPence,
               c.name AS category,
               tt.name AS type,
               t.description,
               t.createdAt
        FROM transactions t
        JOIN categories c        ON t.categoryId = c.id
        JOIN transactionType tt  ON t.transactionTypeId = tt.id
        WHERE t.profileId = ?
        ORDER BY t.createdAt DESC;
        """;
        try (Connection conn = DatabaseHelper.connect();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, profileId);

            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                int id = rs.getInt("id");
                BigDecimal amount = getPence(rs, "amountPence");
                String category = rs.getString("category");
                String description = rs.getString("description");
                String createdAt = rs.getString("createdAt");
                String type = rs.getString("type");
                TransactionType transactionType = TransactionType.EXPENSE;
                if (type.equals("Income")) {
                    transactionType = TransactionType.INCOME;
                }
                transactions.add(new Transaction(id, amount, category, description, createdAt, transactionType));
            }

        } catch (SQLException e) {
            log.error("SQL error in getTransactions for profileId={}", profileId, e);
            throw new IllegalSQLMethodException("getTransactions", e);
        }
        return transactions;

    }

    public static void deleteTransaction(int id) throws IllegalSQLMethodException {
        String sql = "DELETE FROM transactions WHERE id = ?";

        try (Connection conn = connect();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            stmt.executeUpdate();
        } catch (SQLException e) {
            log.error("SQL error in deleteTransaction for id={}", id, e);
            throw new IllegalSQLMethodException("deleteTransaction", e);
        }
    }

    public static void deleteTransactions(int profileId) throws IllegalSQLMethodException {
        String sql = "DELETE FROM transactions WHERE profileId = ?";

        try (Connection conn = connect();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, profileId);
            stmt.executeUpdate();

        } catch (SQLException e) {
            log.error("SQL error in deleteTransactions for profileId={}", profileId, e);
            throw new IllegalSQLMethodException("deleteTransactions", e);
        }
    }

}
