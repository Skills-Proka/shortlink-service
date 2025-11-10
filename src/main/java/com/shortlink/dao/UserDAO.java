package com.shortlink.dao;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.shortlink.model.User;

public class UserDAO {
    private static final Logger logger = LoggerFactory.getLogger(UserDAO.class);
    private final DatabaseManager dbManager;

    public UserDAO(DatabaseManager dbManager) {
        this.dbManager = dbManager;
    }

    public User createUser(String userUuid) throws SQLException {
        String sql = "INSERT INTO users (user_uuid, created_at) VALUES (?, ?)";
        long userId = dbManager.executeInsert(sql, userUuid, Timestamp.valueOf(LocalDateTime.now()));

        logger.info("Создан новый пользователь с UUID: {}", userUuid);
        return new User(userId, userUuid, LocalDateTime.now());
    }

    public Optional<User> findByUuid(String userUuid) throws SQLException {
        String sql = "SELECT id, user_uuid, created_at FROM users WHERE user_uuid = ?";
        return dbManager.executeQuery(sql, rs -> {
            if (rs.next()) {
                Long id = rs.getLong("id");
                String uuid = rs.getString("user_uuid");
                LocalDateTime createdAt = rs.getTimestamp("created_at").toLocalDateTime();
                return Optional.of(new User(id, uuid, createdAt));
            }
            return Optional.empty();
        }, userUuid);
    }

    public Optional<User> findById(Long userId) throws SQLException {
        String sql = "SELECT id, user_uuid, created_at FROM users WHERE id = ?";
        return dbManager.executeQuery(sql, rs -> {
            if (rs.next()) {
                Long id = rs.getLong("id");
                String uuid = rs.getString("user_uuid");
                LocalDateTime createdAt = rs.getTimestamp("created_at").toLocalDateTime();
                return Optional.of(new User(id, uuid, createdAt));
            }
            return Optional.empty();
        }, userId);
    }

    public User getOrCreateUser(String userUuid) throws SQLException {
        Optional<User> existingUser = findByUuid(userUuid);
        if (existingUser.isPresent()) {
            logger.debug("Пользователь найден: {}", userUuid);
            return existingUser.get();
        } else {
            logger.info("Пользователь не найден, создаём нового: {}", userUuid);
            return createUser(userUuid);
        }
    }
}
