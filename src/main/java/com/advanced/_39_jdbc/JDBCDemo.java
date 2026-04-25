package com.advanced._39_jdbc;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * ============================================================
 * TOPIC: JDBC — Java Database Connectivity
 * ============================================================
 *
 * THEORY:
 * -------
 * JDBC is the standard Java API for interacting with relational
 * databases. It provides a vendor-neutral interface; each database
 * ships its own JDBC driver that implements the standard interfaces.
 *
 * JDBC ARCHITECTURE:
 *   Application → JDBC API → JDBC Driver → Database
 *
 * KEY INTERFACES (java.sql):
 * ┌────────────────────┬──────────────────────────────────────────────────┐
 * │ Interface          │ Purpose                                          │
 * ├────────────────────┼──────────────────────────────────────────────────┤
 * │ Connection         │ Represents a database connection                 │
 * │ Statement          │ Execute static SQL (no parameters)               │
 * │ PreparedStatement  │ Pre-compiled SQL with parameters (preferred)     │
 * │ CallableStatement  │ Execute stored procedures                        │
 * │ ResultSet          │ Cursor over query results (row by row)           │
 * │ DatabaseMetaData   │ Info about the database (tables, capabilities)   │
 * │ ResultSetMetaData  │ Info about a ResultSet (column names, types)     │
 * └────────────────────┴──────────────────────────────────────────────────┘
 *
 * Statement vs PreparedStatement vs CallableStatement:
 * ┌───────────────────┬──────────┬────────────┬─────────────────────────┐
 * │                   │Statement │PreparedStmt│ CallableStatement       │
 * ├───────────────────┼──────────┼────────────┼─────────────────────────┤
 * │ SQL injection safe│    ✗     │     ✓      │ ✓                       │
 * │ Pre-compiled      │    ✗     │     ✓      │ ✓                       │
 * │ Reusable          │    ✗     │     ✓      │ ✓                       │
 * │ Stored procedures │    ✗     │     ✗      │ ✓                       │
 * │ Best for          │ DDL only │ DML/SELECT │ Procedures              │
 * └───────────────────┴──────────┴────────────┴─────────────────────────┘
 *
 * TRANSACTION CONTROL:
 *   conn.setAutoCommit(false)  → manual transaction mode
 *   conn.commit()              → persist changes
 *   conn.rollback()            → undo all changes since last commit
 *   conn.setSavepoint("sp1")   → create a rollback point within a tx
 *   conn.rollback(savepoint)   → roll back to a specific savepoint
 *
 * ISOLATION LEVELS (higher = more consistent, less concurrent):
 *   READ_UNCOMMITTED → dirty reads possible
 *   READ_COMMITTED   → no dirty reads, phantom reads possible (default in most DBs)
 *   REPEATABLE_READ  → no phantom reads except inserts
 *   SERIALIZABLE     → fully isolated, lowest throughput
 *
 * CONNECTION POOLING:
 *   Opening a DB connection is expensive (~100ms). Pools keep a set
 *   of connections open and reuse them. Popular pool libraries:
 *     - HikariCP (fastest, recommended)
 *     - Apache DBCP2
 *     - c3p0
 *
 * Key concepts covered:
 *   1. Connection setup (H2 in-memory)
 *   2. DDL with Statement (CREATE TABLE)
 *   3. DML with PreparedStatement (INSERT, UPDATE, DELETE)
 *   4. Queries with ResultSet
 *   5. Transactions with commit/rollback
 *   6. Savepoints
 *   7. Batch operations
 *   8. DatabaseMetaData inspection
 *   9. Connection pool concept (HikariCP pattern)
 * ============================================================
 */
public class JDBCDemo {

    // H2 in-memory DB URL — no external server needed
    // "DB_CLOSE_DELAY=-1" keeps the DB alive while JVM runs
    private static final String URL      = "jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1";
    private static final String USER     = "sa";
    private static final String PASSWORD = "";

    // =========================================================
    // DOMAIN OBJECT
    // =========================================================
    record Employee(int id, String name, String department, double salary) {}

    // =========================================================
    // MAIN
    // =========================================================
    public static void main(String[] args) throws SQLException {
        System.out.println("====================================");
        System.out.println("  JDBC — JAVA DATABASE CONNECTIVITY");
        System.out.println("====================================\n");

        demo1_connectionAndDDL();
        demo2_preparedStatementInsert();
        demo3_queryWithResultSet();
        demo4_updateAndDelete();
        demo5_transactions();
        demo6_savepoints();
        demo7_batchOperations();
        demo8_databaseMetaData();
        demo9_connectionPoolConcept();
    }

    // =========================================================
    // 1. CONNECTION SETUP AND DDL
    // =========================================================
    static void demo1_connectionAndDDL() throws SQLException {
        System.out.println("--- 1. Connection Setup & DDL ---");

        // DriverManager.getConnection() opens a new connection
        // In production, use a connection pool instead
        try (Connection conn = DriverManager.getConnection(URL, USER, PASSWORD)) {

            System.out.println("  Connected to: " + conn.getMetaData().getURL());
            System.out.println("  DB product  : " + conn.getMetaData().getDatabaseProductName()
                + " " + conn.getMetaData().getDatabaseProductVersion());

            // Statement for DDL (no parameters needed)
            try (Statement stmt = conn.createStatement()) {

                // DROP IF EXISTS for idempotency
                stmt.execute("DROP TABLE IF EXISTS employees");

                // CREATE TABLE
                stmt.execute("""
                    CREATE TABLE employees (
                        id         INTEGER PRIMARY KEY AUTO_INCREMENT,
                        name       VARCHAR(100) NOT NULL,
                        department VARCHAR(50),
                        salary     DECIMAL(10, 2),
                        created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
                    )
                    """);
                System.out.println("  Table 'employees' created");

                // Create an index
                stmt.execute("CREATE INDEX idx_dept ON employees(department)");
                System.out.println("  Index 'idx_dept' created");
            }
        }
        System.out.println();
    }

    // =========================================================
    // 2. PREPAREDSTATEMENT INSERT
    // =========================================================
    static void demo2_preparedStatementInsert() throws SQLException {
        System.out.println("--- 2. PreparedStatement INSERT ---");

        // PreparedStatement uses ? placeholders — NEVER string-concatenate SQL!
        // SQL Injection prevention: setXxx() properly escapes values
        String sql = "INSERT INTO employees (name, department, salary) VALUES (?, ?, ?)";

        try (Connection conn = DriverManager.getConnection(URL, USER, PASSWORD);
             // RETURN_GENERATED_KEYS → lets us read the auto-generated ID
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            Object[][] data = {
                { "Alice Johnson",  "Engineering",  95000.00 },
                { "Bob Martinez",   "Marketing",    72000.00 },
                { "Carol White",    "Engineering",  88000.00 },
                { "David Chen",     "HR",           65000.00 },
                { "Eve Thompson",   "Engineering", 102000.00 },
            };

            for (Object[] row : data) {
                pstmt.setString(1, (String) row[0]);   // name
                pstmt.setString(2, (String) row[1]);   // department
                pstmt.setDouble(3, (Double) row[2]);   // salary
                pstmt.executeUpdate();

                // Read the auto-generated PK
                try (ResultSet keys = pstmt.getGeneratedKeys()) {
                    if (keys.next()) {
                        System.out.printf("  Inserted: %-18s dept=%-15s id=%d%n",
                            row[0], row[1], keys.getInt(1));
                    }
                }
            }
        }
        System.out.println();
    }

    // =========================================================
    // 3. QUERY WITH RESULTSET
    // =========================================================
    static void demo3_queryWithResultSet() throws SQLException {
        System.out.println("--- 3. Query with ResultSet ---");

        try (Connection conn = DriverManager.getConnection(URL, USER, PASSWORD)) {

            // Basic SELECT
            String sql = "SELECT id, name, department, salary FROM employees ORDER BY salary DESC";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);
                 ResultSet rs = pstmt.executeQuery()) {

                System.out.println("  All employees (sorted by salary):");
                System.out.printf("  %-4s %-18s %-15s %10s%n", "ID", "Name", "Dept", "Salary");
                System.out.println("  " + "-".repeat(52));

                while (rs.next()) {
                    // Access columns by name (clearer) or by index (1-based)
                    int    id     = rs.getInt("id");
                    String name   = rs.getString("name");
                    String dept   = rs.getString("department");
                    double salary = rs.getDouble("salary");

                    System.out.printf("  %-4d %-18s %-15s %10.2f%n", id, name, dept, salary);
                }
            }
            System.out.println();

            // Parameterized query — filter by department
            String deptSql = "SELECT name, salary FROM employees WHERE department = ? ORDER BY salary DESC";
            try (PreparedStatement pstmt = conn.prepareStatement(deptSql)) {
                pstmt.setString(1, "Engineering");
                try (ResultSet rs = pstmt.executeQuery()) {
                    System.out.println("  Engineering team:");
                    double total = 0;
                    while (rs.next()) {
                        double salary = rs.getDouble("salary");
                        total += salary;
                        System.out.printf("    %-18s %.2f%n", rs.getString("name"), salary);
                    }
                    System.out.printf("    Total payroll: %.2f%n", total);
                }
            }
            System.out.println();

            // Aggregate query
            String aggSql = """
                SELECT department,
                       COUNT(*) as headcount,
                       AVG(salary) as avg_salary,
                       MAX(salary) as max_salary
                FROM employees
                GROUP BY department
                ORDER BY avg_salary DESC
                """;
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(aggSql)) {

                System.out.println("  Department summary:");
                System.out.printf("  %-15s %9s %11s %11s%n", "Department", "Headcount", "Avg Salary", "Max Salary");
                System.out.println("  " + "-".repeat(50));
                while (rs.next()) {
                    System.out.printf("  %-15s %9d %11.2f %11.2f%n",
                        rs.getString("department"),
                        rs.getInt("headcount"),
                        rs.getDouble("avg_salary"),
                        rs.getDouble("max_salary"));
                }
            }
        }
        System.out.println();
    }

    // =========================================================
    // 4. UPDATE AND DELETE
    // =========================================================
    static void demo4_updateAndDelete() throws SQLException {
        System.out.println("--- 4. UPDATE and DELETE ---");

        try (Connection conn = DriverManager.getConnection(URL, USER, PASSWORD)) {

            // UPDATE — give Engineering a 10% raise
            String updateSql = "UPDATE employees SET salary = salary * 1.10 WHERE department = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(updateSql)) {
                pstmt.setString(1, "Engineering");
                int rowsAffected = pstmt.executeUpdate(); // returns count of modified rows
                System.out.println("  Updated " + rowsAffected + " Engineering employees (+10% salary)");
            }

            // Verify
            try (PreparedStatement pstmt = conn.prepareStatement(
                    "SELECT name, salary FROM employees WHERE department = 'Engineering'");
                 ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    System.out.printf("    %-18s → %.2f%n", rs.getString("name"), rs.getDouble("salary"));
                }
            }

            // DELETE
            String deleteSql = "DELETE FROM employees WHERE department = ? AND salary < ?";
            try (PreparedStatement pstmt = conn.prepareStatement(deleteSql)) {
                pstmt.setString(1, "HR");
                pstmt.setDouble(2, 70000.0);
                int deleted = pstmt.executeUpdate();
                System.out.println("  Deleted " + deleted + " HR employees with salary < 70000");
            }
        }
        System.out.println();
    }

    // =========================================================
    // 5. TRANSACTIONS
    // =========================================================
    static void demo5_transactions() throws SQLException {
        System.out.println("--- 5. Transactions (commit/rollback) ---");

        try (Connection conn = DriverManager.getConnection(URL, USER, PASSWORD)) {
            // Disable auto-commit to control transactions manually
            conn.setAutoCommit(false);

            // Set isolation level (optional — default is READ_COMMITTED for most DBs)
            conn.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);

            try {
                // Transfer 5000 from Alice to Bob (simulated salary adjustment)
                try (PreparedStatement debit = conn.prepareStatement(
                        "UPDATE employees SET salary = salary - ? WHERE name = ?");
                     PreparedStatement credit = conn.prepareStatement(
                        "UPDATE employees SET salary = salary + ? WHERE name = ?")) {

                    debit.setDouble(1, 5000);
                    debit.setString(2, "Alice Johnson");
                    debit.executeUpdate();

                    // Simulate partial failure to show rollback
                    boolean simulateError = false;
                    if (simulateError) {
                        throw new SQLException("Simulated DB error mid-transaction");
                    }

                    credit.setDouble(1, 5000);
                    credit.setString(2, "Bob Martinez");
                    credit.executeUpdate();
                }

                conn.commit(); // Persist both changes atomically
                System.out.println("  Transaction committed: salary transfer complete");

            } catch (SQLException e) {
                conn.rollback(); // Undo ALL changes since last commit
                System.out.println("  Transaction rolled back: " + e.getMessage());
            } finally {
                conn.setAutoCommit(true); // Restore default
            }
        }
        System.out.println();
    }

    // =========================================================
    // 6. SAVEPOINTS
    // =========================================================
    static void demo6_savepoints() throws SQLException {
        System.out.println("--- 6. Savepoints ---");

        try (Connection conn = DriverManager.getConnection(URL, USER, PASSWORD)) {
            conn.setAutoCommit(false);

            try {
                // Step 1 — insert a new employee
                try (PreparedStatement pstmt = conn.prepareStatement(
                        "INSERT INTO employees (name, department, salary) VALUES (?, ?, ?)")) {
                    pstmt.setString(1, "Frank Green");
                    pstmt.setString(2, "Engineering");
                    pstmt.setDouble(3, 78000.0);
                    pstmt.executeUpdate();
                }
                System.out.println("  Step 1: Inserted Frank Green");

                // Create savepoint AFTER step 1
                Savepoint sp1 = conn.setSavepoint("after_insert");

                // Step 2 — update salary (we'll roll this back)
                try (PreparedStatement pstmt = conn.prepareStatement(
                        "UPDATE employees SET salary = 999999 WHERE name = 'Frank Green'")) {
                    pstmt.executeUpdate();
                }
                System.out.println("  Step 2: Updated salary to 999999 (will rollback to sp1)");

                // Roll back to savepoint — step 2 undone, step 1 preserved
                conn.rollback(sp1);
                System.out.println("  Rolled back to savepoint 'after_insert'");

                conn.commit();

                // Verify — Frank's salary should be 78000 (step 1 kept, step 2 rolled back)
                try (PreparedStatement pstmt = conn.prepareStatement(
                        "SELECT name, salary FROM employees WHERE name = 'Frank Green'");
                     ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next()) {
                        System.out.printf("  Frank Green salary: %.2f (step 1 preserved)%n", rs.getDouble("salary"));
                    }
                }

            } catch (SQLException e) {
                conn.rollback();
                System.out.println("  Full rollback: " + e.getMessage());
            } finally {
                conn.setAutoCommit(true);
            }
        }
        System.out.println();
    }

    // =========================================================
    // 7. BATCH OPERATIONS
    // =========================================================
    static void demo7_batchOperations() throws SQLException {
        System.out.println("--- 7. Batch Operations ---");

        // Batch: send multiple SQL statements in one round-trip
        // MUCH faster than executing them one-by-one for large datasets

        String sql = "INSERT INTO employees (name, department, salary) VALUES (?, ?, ?)";
        long start = System.currentTimeMillis();

        try (Connection conn = DriverManager.getConnection(URL, USER, PASSWORD);
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            conn.setAutoCommit(false); // Batch + manual tx = maximum throughput

            for (int i = 1; i <= 100; i++) {
                pstmt.setString(1, "BatchEmployee-" + i);
                pstmt.setString(2, i % 2 == 0 ? "Sales" : "Support");
                pstmt.setDouble(3, 50000 + (i * 100.0));
                pstmt.addBatch(); // Queue — doesn't execute yet

                // Execute batch every 20 rows (prevent memory accumulation)
                if (i % 20 == 0) {
                    int[] results = pstmt.executeBatch(); // Sends all queued statements
                    System.out.println("  Batch executed: " + results.length + " rows inserted");
                    conn.commit();
                }
            }

            conn.setAutoCommit(true);
            long elapsed = System.currentTimeMillis() - start;

            // Count total
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM employees WHERE name LIKE 'BatchEmployee%'")) {
                rs.next();
                System.out.println("  Total batch-inserted: " + rs.getInt(1) + " rows in " + elapsed + "ms");
            }
        }
        System.out.println();
    }

    // =========================================================
    // 8. DATABASE METADATA
    // =========================================================
    static void demo8_databaseMetaData() throws SQLException {
        System.out.println("--- 8. DatabaseMetaData ---");

        try (Connection conn = DriverManager.getConnection(URL, USER, PASSWORD)) {
            DatabaseMetaData meta = conn.getMetaData();

            System.out.println("  Database: " + meta.getDatabaseProductName()
                + " " + meta.getDatabaseProductVersion());
            System.out.println("  JDBC Driver: " + meta.getDriverName()
                + " v" + meta.getDriverVersion());
            System.out.println("  Max connections: " + meta.getMaxConnections());
            System.out.println("  Supports transactions: " + meta.supportsTransactions());
            System.out.println("  Supports savepoints: " + meta.supportsSavepoints());
            System.out.println("  Supports batch updates: " + meta.supportsBatchUpdates());

            // List tables
            System.out.println("\n  Tables in schema:");
            try (ResultSet tables = meta.getTables(null, null, "%", new String[]{"TABLE"})) {
                while (tables.next()) {
                    System.out.println("    " + tables.getString("TABLE_NAME"));
                }
            }

            // List columns of 'employees'
            System.out.println("\n  Columns of 'EMPLOYEES':");
            try (ResultSet cols = meta.getColumns(null, null, "EMPLOYEES", "%")) {
                System.out.printf("    %-15s %-15s %-5s%n", "Column", "Type", "Nullable");
                while (cols.next()) {
                    System.out.printf("    %-15s %-15s %-5s%n",
                        cols.getString("COLUMN_NAME"),
                        cols.getString("TYPE_NAME"),
                        cols.getString("IS_NULLABLE"));
                }
            }
        }
        System.out.println();
    }

    // =========================================================
    // 9. CONNECTION POOL CONCEPT
    // =========================================================
    static void demo9_connectionPoolConcept() {
        System.out.println("--- 9. Connection Pool Concept ---");
        System.out.println();

        System.out.println("""
            WHY CONNECTION POOLING?
              Opening a JDBC connection is expensive (~100ms).
              A pool keeps N connections open and reuses them.
              Your code borrows a connection, uses it, returns it.

            HIKARICP (recommended — fastest Java connection pool):
            ┌──────────────────────────────────────────────────────────────┐
            │  // Maven:                                                   │
            │  // <dependency>                                             │
            │  //   <groupId>com.zaxxer</groupId>                         │
            │  //   <artifactId>HikariCP</artifactId>                     │
            │  //   <version>5.1.0</version>                              │
            │  // </dependency>                                           │
            │                                                              │
            │  HikariConfig config = new HikariConfig();                  │
            │  config.setJdbcUrl("jdbc:postgresql://localhost/mydb");     │
            │  config.setUsername("user");                                 │
            │  config.setPassword("pass");                                 │
            │  config.setMaximumPoolSize(10);          // max connections  │
            │  config.setMinimumIdle(2);               // keep 2 warm      │
            │  config.setConnectionTimeout(30_000);    // wait up to 30s  │
            │  config.setIdleTimeout(600_000);         // idle → release  │
            │  config.setMaxLifetime(1_800_000);       // max conn age     │
            │  config.addDataSourceProperty("cachePrepStmts", "true");   │
            │                                                              │
            │  HikariDataSource ds = new HikariDataSource(config);        │
            │                                                              │
            │  // Use like DriverManager — but fast, pooled:              │
            │  try (Connection conn = ds.getConnection()) {               │
            │      // ... use conn ...                                     │
            │  } // auto-returned to pool (not actually closed!)           │
            └──────────────────────────────────────────────────────────────┘

            ISOLATION LEVELS (Connection constant):
            ┌──────────────────────────┬──────────┬───────────┬──────────┐
            │ Level                    │ Dirty    │ Non-repeat│ Phantom  │
            │                          │ Reads    │ Reads     │ Reads    │
            ├──────────────────────────┼──────────┼───────────┼──────────┤
            │ TRANSACTION_READ_UNCOMMITTED│  yes  │   yes     │  yes    │
            │ TRANSACTION_READ_COMMITTED  │  no   │   yes     │  yes    │
            │ TRANSACTION_REPEATABLE_READ │  no   │   no      │  yes    │
            │ TRANSACTION_SERIALIZABLE    │  no   │   no      │  no     │
            └──────────────────────────┴──────────┴───────────┴──────────┘

            BEST PRACTICES:
              ✓ Always use PreparedStatement (never string-concat SQL)
              ✓ Always use try-with-resources for Connection/Statement/ResultSet
              ✓ Use connection pools in production (HikariCP)
              ✓ Keep transactions short — don't hold connections during user input
              ✓ Use batch operations for bulk inserts (10–100x faster)
              ✓ Set query timeouts: pstmt.setQueryTimeout(30)
            """);
    }
}
