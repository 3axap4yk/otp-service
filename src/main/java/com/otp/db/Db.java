package com.otp.db;

import com.otp.util.Env;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.sql.Connection;
import java.sql.SQLException;

// Управление пулом соединений к PostgreSQL через HikariCP
public class Db {
    private static final Logger log = LoggerFactory.getLogger(Db.class);
    private static HikariDataSource dataSource;

    public static void init() {
        if (dataSource != null) return;

        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(Env.get("DB_URL"));
        config.setUsername(Env.get("DB_USER"));
        config.setPassword(Env.get("DB_PASSWORD"));
        config.setMaximumPoolSize(5);

        dataSource = new HikariDataSource(config);
        log.info("Database pool initialized");
    }

    public static Connection getConnection() throws SQLException {
        if (dataSource == null) init();
        return dataSource.getConnection();
    }

    public static void close() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
            log.info("Database pool closed");
        }
    }
}