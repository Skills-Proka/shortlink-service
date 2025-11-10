package com.shortlink.dao;

import com.shortlink.model.ShortenedLink;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ShortenedLinkDAO {
    private static final Logger logger = LoggerFactory.getLogger(ShortenedLinkDAO.class);
    private final DatabaseManager dbManager;

    public ShortenedLinkDAO(DatabaseManager dbManager) {
        this.dbManager = dbManager;
    }

    public ShortenedLink createLink(Long userId, String shortCode, String originalUrl,
                                   Integer maxClicks, LocalDateTime expiresAt) throws SQLException {
        String sql = "INSERT INTO shortened_links " +
                "(user_id, short_code, original_url, max_clicks, current_clicks, created_at, expires_at, is_active) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        
        long linkId = dbManager.executeInsert(sql,
                userId,
                shortCode,
                originalUrl,
                maxClicks,
                0,
                Timestamp.valueOf(LocalDateTime.now()),
                Timestamp.valueOf(expiresAt),
                true
        );
        
        logger.info("Создана новая ссылка: {} для пользователя {}", shortCode, userId);
        return new ShortenedLink(linkId, userId, shortCode, originalUrl, maxClicks, 0, 
                               LocalDateTime.now(), expiresAt, true);
    }

    public Optional<ShortenedLink> findByShortCode(String shortCode) throws SQLException {
        String sql = "SELECT id, user_id, short_code, original_url, max_clicks, current_clicks, " +
                    "created_at, expires_at, is_active FROM shortened_links WHERE short_code = ?";
        
        return dbManager.executeQuery(sql, rs -> {
            if (rs.next()) {
                return Optional.of(mapResultSetToLink(rs));
            }
            return Optional.empty();
        }, shortCode);
    }

    public List<ShortenedLink> findByUserId(Long userId) throws SQLException {
        String sql = "SELECT id, user_id, short_code, original_url, max_clicks, current_clicks, " +
                    "created_at, expires_at, is_active FROM shortened_links WHERE user_id = ? ORDER BY created_at DESC";
        
        return dbManager.executeQuery(sql, rs -> {
            List<ShortenedLink> links = new ArrayList<>();
            while (rs.next()) {
                links.add(mapResultSetToLink(rs));
            }
            return links;
        }, userId);
    }

    public Optional<ShortenedLink> findById(Long linkId) throws SQLException {
        String sql = "SELECT id, user_id, short_code, original_url, max_clicks, current_clicks, " +
                    "created_at, expires_at, is_active FROM shortened_links WHERE id = ?";
        
        return dbManager.executeQuery(sql, rs -> {
            if (rs.next()) {
                return Optional.of(mapResultSetToLink(rs));
            }
            return Optional.empty();
        }, linkId);
    }

    public void incrementClickCount(Long linkId) throws SQLException {
        String sql = "UPDATE shortened_links SET current_clicks = current_clicks + 1 WHERE id = ?";
        dbManager.executeUpdate(sql, linkId);
        logger.debug("Увеличен счётчик кликов для ссылки ID: {}", linkId);
    }

    public void updateMaxClicks(Long linkId, Integer newMaxClicks) throws SQLException {
        String sql = "UPDATE shortened_links SET max_clicks = ? WHERE id = ?";
        dbManager.executeUpdate(sql, newMaxClicks, linkId);
        logger.info("Обновлен лимит переходов для ссылки ID: {} на {}", linkId, newMaxClicks);
    }

    public void deactivateLink(Long linkId) throws SQLException {
        String sql = "UPDATE shortened_links SET is_active = ? WHERE id = ?";
        dbManager.executeUpdate(sql, false, linkId);
        logger.info("Ссылка ID: {} деактивирована", linkId);
    }

    public void deleteLink(Long linkId) throws SQLException {
        String sql = "DELETE FROM shortened_links WHERE id = ?";
        dbManager.executeUpdate(sql, linkId);
        logger.info("Ссылка ID: {} удалена", linkId);
    }

    public int deleteExpiredLinks() throws SQLException {
        String sql = "DELETE FROM shortened_links WHERE expires_at < ? AND is_active = ?";
        
        java.sql.Connection conn = dbManager.getConnection();
        try (java.sql.Statement stmt = conn.createStatement()) {
            int deleted = stmt.executeUpdate(
                    "DELETE FROM shortened_links WHERE expires_at < datetime('now') AND is_active = 1"
            );
            logger.info("Удалено протухших ссылок: {}", deleted);
            return deleted;
        }
    }

    public List<ShortenedLink> findExpiredLinks() throws SQLException {
        String sql = "SELECT id, user_id, short_code, original_url, max_clicks, current_clicks, " +
                    "created_at, expires_at, is_active FROM shortened_links " +
                    "WHERE expires_at < datetime('now') OR is_active = 0";
        
        return dbManager.executeQuery(sql, rs -> {
            List<ShortenedLink> links = new ArrayList<>();
            while (rs.next()) {
                links.add(mapResultSetToLink(rs));
            }
            return links;
        });
    }

    public boolean existsShortCodeForUser(Long userId, String shortCode) throws SQLException {
        String sql = "SELECT COUNT(*) as count FROM shortened_links WHERE user_id = ? AND short_code = ?";
        
        return dbManager.executeQuery(sql, rs -> {
            if (rs.next()) {
                return rs.getInt("count") > 0;
            }
            return false;
        }, userId, shortCode);
    }

    private ShortenedLink mapResultSetToLink(java.sql.ResultSet rs) throws SQLException {
        Long id = rs.getLong("id");
        Long userId = rs.getLong("user_id");
        String shortCode = rs.getString("short_code");
        String originalUrl = rs.getString("original_url");
        Integer maxClicks = rs.getObject("max_clicks") != null ? rs.getInt("max_clicks") : null;
        Integer currentClicks = rs.getInt("current_clicks");
        LocalDateTime createdAt = rs.getTimestamp("created_at").toLocalDateTime();
        LocalDateTime expiresAt = rs.getTimestamp("expires_at").toLocalDateTime();
        Boolean isActive = rs.getBoolean("is_active");
        
        return new ShortenedLink(id, userId, shortCode, originalUrl, maxClicks, 
                               currentClicks, createdAt, expiresAt, isActive);
    }
}
