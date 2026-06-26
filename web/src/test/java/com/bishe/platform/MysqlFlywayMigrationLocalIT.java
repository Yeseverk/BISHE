package com.bishe.platform;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;

class MysqlFlywayMigrationLocalIT {
    private static final String HOST_URL = System.getProperty(
            "local.mysql.hostUrl",
            "jdbc:mysql://127.0.0.1:3306/?useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true"
    );
    private static final String DATABASE = System.getProperty("local.mysql.database", "bishe_platform_local_it");
    private static final String USERNAME = System.getProperty("local.mysql.username", "root");
    private static final String PASSWORD = System.getProperty("local.mysql.password", "123456");

    @Test
    void migrationsApplyOnLocalMysql8AndCreateProductionIndexes() throws Exception {
        ensureDatabaseExists();

        String jdbcUrl = HOST_URL.replace("/?", "/" + DATABASE + "?");
        Flyway flyway = Flyway.configure()
                .dataSource(jdbcUrl, USERNAME, PASSWORD)
                .locations("classpath:db/migration")
                .cleanDisabled(true)
                .validateOnMigrate(true)
                .load();

        flyway.migrate();
        flyway.validate();

        try (Connection connection = DriverManager.getConnection(jdbcUrl, USERNAME, PASSWORD)) {
            assertTableExists(connection, "admin_users");
            assertTableExists(connection, "student_accounts");
            assertTableExists(connection, "leads");
            assertTableExists(connection, "service_orders");
            assertTableExists(connection, "payments");
            assertTableExists(connection, "idempotency_keys");
            assertUniqueIndex(connection, "admin_users", "idx_admin_users_token_hash", "token_hash");
            assertUniqueIndex(connection, "idempotency_keys", "uk_scope_key_hash", "scope,key_hash");
            assertColumnExists(connection, "leads", "version");
            assertColumnExists(connection, "payments", "version");
            assertColumnExists(connection, "student_accounts", "contact_encrypted");
        }
    }

    private void ensureDatabaseExists() throws SQLException {
        try (Connection connection = DriverManager.getConnection(HOST_URL, USERNAME, PASSWORD);
             PreparedStatement statement = connection.prepareStatement(
                     "CREATE DATABASE IF NOT EXISTS " + DATABASE + " CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci"
             )) {
            statement.executeUpdate();
        }
    }

    private void assertTableExists(Connection connection, String tableName) throws SQLException {
        String sql = """
                SELECT COUNT(*)
                FROM information_schema.tables
                WHERE table_schema = DATABASE() AND table_name = ?
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, tableName);
            try (ResultSet rows = statement.executeQuery()) {
                assertTrue(rows.next());
                assertEquals(1, rows.getInt(1), "missing table: " + tableName);
            }
        }
    }

    private void assertColumnExists(Connection connection, String tableName, String columnName) throws SQLException {
        String sql = """
                SELECT COUNT(*)
                FROM information_schema.columns
                WHERE table_schema = DATABASE() AND table_name = ? AND column_name = ?
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, tableName);
            statement.setString(2, columnName);
            try (ResultSet rows = statement.executeQuery()) {
                assertTrue(rows.next());
                assertEquals(1, rows.getInt(1), "missing column: " + tableName + "." + columnName);
            }
        }
    }

    private void assertUniqueIndex(Connection connection, String tableName, String indexName, String columns) throws SQLException {
        String sql = """
                SELECT MAX(non_unique) AS non_unique,
                       GROUP_CONCAT(column_name ORDER BY seq_in_index SEPARATOR ',') AS columns
                FROM information_schema.statistics
                WHERE table_schema = DATABASE() AND table_name = ? AND index_name = ?
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, tableName);
            statement.setString(2, indexName);
            try (ResultSet rows = statement.executeQuery()) {
                assertTrue(rows.next());
                assertEquals(0, rows.getInt("non_unique"), "index is not unique: " + indexName);
                assertEquals(columns, rows.getString("columns"), "index columns mismatch: " + indexName);
            }
        }
    }
}
