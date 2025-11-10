package com.shortlink.dao;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.sql.*;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DatabaseManager {
    private static final Logger logger = LoggerFactory.getLogger(DatabaseManager.class);

    private final String dbPath;
    private Connection connection;

    /**
     *  Конструктор 
     *  @param dbPath путь к БД
     */
    public DatabaseManager(String dbPath) {
        this.dbPath = dbPath;
    }

    public void initialize() {
        try {
            connect();

            createTables();

            logger.info("База данных инициализирована успешно. Путь: {}", dbPath);
        } catch (Exception e) {
            logger.error("Ошибка при инициализации БД", e);
            throw new RuntimeException("Не удалось инициализировать БД", e);
        }
    }

    private void connect() throws SQLException {
        try {
            Class.forName("org.sqlite.JDBC");
            String url = "jdbc:sqlite:" + dbPath;
            connection = DriverManager.getConnection(url);

            try (Statement stmt = connection.createStatement()) {
                stmt.execute("PRAGMA foreign_keys = ON");
            }

            logger.debug("Подключение к БД установлено: {}", url);
        } catch (ClassNotFoundException e) {
            logger.error("SQLite JDBC драйвер не найден", e);
            throw new SQLException("SQLite JDBC драйвер не найден", e);
        }
    }

    private void createTables() {
        try {
            String sql = readSqlSchema();
            String[] statements = sql.split(";");

            try (Statement stmt = connection.createStatement()) {
                for (String statement : statements) {
                    String trimmed = statement.trim();
                    if (!trimmed.isEmpty()) {
                        stmt.execute(trimmed);
                    }
                }
            }

            logger.info("Таблицы БД созданы успешно");
        } catch (Exception e) {
            logger.error("Ошибка при создании таблиц", e);
            throw new RuntimeException("Не удалось создать таблицы", e);
        }
    }

    private String readSqlSchema() throws Exception {
        InputStream inputStream = getClass().getClassLoader().getResourceAsStream("schema.sql");
        if (inputStream == null) {
            throw new RuntimeException("File schema.sql not found in resources");
        }
        BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream));
        return reader.lines().collect(Collectors.joining("\n"));
    }

    public Connection getConnection() {
        if (connection == null) {
            throw new IllegalStateException("Соединение с БД не установлено");
        }
        return connection;
    }

    public void executeUpdate(String sql, Object... params) throws SQLException {
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            setParameters(stmt, params);
            stmt.executeUpdate();
        }
    }

    public ResultSet executeQuery(String sql, Object... params) throws SQLException {
        PreparedStatement stmt = connection.prepareStatement(sql);
        setParameters(stmt, params);
        return stmt.executeQuery();
    }

    public <T> T executeQuery(String sql, ResultSetHandler<T> handler, Object... params) throws SQLException {
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            setParameters(stmt, params);
            try (ResultSet rs = stmt.executeQuery()) {
                return handler.handle(rs);
            }
        }
    }

    public long executeInsert(String sql, Object... params) throws SQLException {
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            setParameters(stmt, params);
            stmt.executeUpdate();

            try (Statement stmt2 = connection.createStatement(); 
                 ResultSet rs = stmt2.executeQuery("SELECT last_insert_rowid()")) {
                    if (rs.next()) {
                        return rs.getLong(1);
                    }
                    throw new SQLException("Не удалось получить ID вставленной записи");
                 }
        }
    }

    private void setParameters(PreparedStatement stmt, Object... params) throws SQLException {
        for (int i = 0; i < params.length; i++) {
            Object param = params[i];
            if (param == null) {
                stmt.setNull(i + 1, Types.NULL);
            } else if (param instanceof String) {
                stmt.setString(i + 1, (String) param);
            } else if (param instanceof Integer) {
                stmt.setInt(i + 1, (Integer) param);
            } else if (param instanceof Long) {
                stmt.setLong(i + 1, (Long) param);
            } else if (param instanceof Boolean) {
                stmt.setBoolean(i + 1, (Boolean) param);
            } else if (param instanceof Timestamp) {
                stmt.setTimestamp(i + 1, (Timestamp) param);
            } else {
                stmt.setObject(i + 1, param);
            }
        }
    }

    public void close() {
        if (connection != null) {
            try {
                connection.close();
                logger.info("Подключение к БД закрыто");
            } catch (SQLException e) {
                logger.error("Ошибка при закрытии подключения", e);
            }
        }
    }

    @FunctionalInterface
    public interface ResultSetHandler<T> {
        T handle(ResultSet rs) throws SQLException;
    }
}
