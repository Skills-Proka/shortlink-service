package com.shortlink.service;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.shortlink.config.AppConfig;
import com.shortlink.dao.ShortenedLinkDAO;
import com.shortlink.dao.UserDAO;
import com.shortlink.model.ShortenedLink;
import com.shortlink.model.User;
import com.shortlink.util.ShortCodeGenerator;
import com.shortlink.util.UrlValidator;
import com.shortlink.util.UuidUtil;

public class LinkService {
    private static final Logger logger = LoggerFactory.getLogger(LinkService.class);
    private final UserDAO userDAO;
    private final ShortenedLinkDAO linkDAO;
    private final AppConfig config;

    public LinkService(UserDAO userDAO, ShortenedLinkDAO linkDAO) {
        this.userDAO = userDAO;
        this.linkDAO = linkDAO;
        this.config = AppConfig.getInstance();
    }

    /**
     * Создать сокращенную ссылку для пользователя
     * @param userUuid UUID пользователя
     * @param originalUrl исходный URL
     * @param maxClicks максимум переходов
     * @return объект ShortenedLink
     */
    public ShortenedLink createShortenedLink(String userUuid, String originalUrl, Integer maxClicks) {
        try {
            if (!UrlValidator.isValidUrl(originalUrl)) {
                logger.warn("Невалидный URL: {}", originalUrl);
                return null;
            }

            String normalizedUrl = UrlValidator.normalizeUrl(originalUrl);
            User user = userDAO.getOrCreateUser(userUuid);
            logger.info("Пользователь: {}, UUID: {}", user.getId(), user.getUserUuid());

            String shortCode = generateUniqueShortCode(user.getId());
            LocalDateTime expiresAt = LocalDateTime.now().plusHours(config.getLinkTtlHours());
            ShortenedLink link = linkDAO.createLink(
                user.getId(),
                shortCode,
                normalizedUrl,
                maxClicks,
                expiresAt
            );
            logger.info("Ссылка создана успешно. Короткий код: {}, TTL: {} часов", shortCode, config.getLinkTtlHours());
            return link;
        } catch (SQLException e) {
            logger.error("Ошибка при создании сокращенной ссылки", e);
            return null;
        }
    }

    /**
     * Получить ссылки пользователя
     * @param userUuid UUID
     * @return список ссылок
     */
    public List<ShortenedLink> getUserLinks(String userUuid) {
        try {
            Optional<User> user = userDAO.findByUuid(userUuid);
            if (user.isEmpty()) {
                logger.warn("Пользователь не найден: {}", userUuid);
                return List.of();
            }

            List<ShortenedLink> links = linkDAO.findByUserId(user.get().getId());
            logger.debug("Найдено {} ссылок для пользователя: {}", links.size(), userUuid);
            return links;
        } catch (SQLException e) {
            logger.error("Ошибка при получении ссылок пользователя", e);
            return List.of();
        }
    }

    /**
     * Получить ссылку по короткому коду для редиректа
     * @param shortCode короткий код
     * @return ShortenedLink
     */
    public ShortenedLink getLinkForRedirect(String shortCode) {
        try {
            Optional<ShortenedLink> linkOpt = linkDAO.findByShortCode(shortCode);
            if (linkOpt.isEmpty()) {
                logger.warn("Ссылка не найдена по коду: {}", shortCode);
                return null;
            }
            ShortenedLink link = linkOpt.get();
            if (!link.getIsActive()) {
                logger.warn("Ссылка деактивирована: {}", shortCode);
                return null;
            }
            if (link.isExpired()) {
                logger.warn("Ссылка истекла: {}", shortCode);
                linkDAO.deactivateLink(link.getId());
                return null;
            }
            return link;
        } catch (SQLException e) {
            logger.error("Ошибка при получении ссылки по коду: {}", shortCode, e);
            return null;
        }
    }

    /**
     * Выполнить редирект
     * @param shortCode короткий код
     * @return исходный URL
     */
    public String executeRedirect(String shortCode) {
        try {
            ShortenedLink link = getLinkForRedirect(shortCode);
            if (link == null) {
                return null;
            }

            linkDAO.incrementClickCount(link.getId());
            logger.info("Редирект выполнен. Ссылка: {}, переход #{}", shortCode, link.getCurrentClicks() + 1);
            return link.getOriginalUrl();
        } catch (SQLException e) {
            logger.error("Ошибка при выполнении редиректа", e);
            return null;
        }
    }

    /**
     * Удалить ссылку пользователя
     * @param userUuid UUID
     * @param shortCode короткий код
     * @return true 
     */
    public boolean deleteLink(String userUuid, String shortCode) {
        try {
            Optional<User> userOpt = userDAO.findByUuid(userUuid);
            if (userOpt.isEmpty()) {
                logger.warn("Пользователь не найден: {}", userUuid);
                return false;
            }

            Optional<ShortenedLink> linkOpt = linkDAO.findByShortCode(shortCode);
            if (linkOpt.isEmpty()) {
                logger.warn("Ссылка не найдега: {}", shortCode);
                return false;
            }

            ShortenedLink link = linkOpt.get();
            User user = userOpt.get();
            if (!link.getUserId().equals(user.getId())) {
                logger.warn("Пользователь {} не имеет прав на удаление ссылки {}", userUuid, shortCode);
                return false;
            }

            linkDAO.deleteLink(link.getId());
            logger.info("Ссылка удалена: {} пользователем: {}", shortCode, userUuid);
            return true;
        } catch (SQLException e) {
            logger.error("Ошибка при удалении ссылки", e);
            return false;
        }
    }

    /**
     * Обновить максимум переходов
     * @param userUuid UUID
     * @param shortCode короткий код
     * @param newMaxClicks новое значение
     * @return true
     */
    public boolean updateMaxClicks(String userUuid, String shortCode, Integer newMaxClicks) {
        try {
            Optional<User> userOpt = userDAO.findByUuid(userUuid);
            if (userOpt.isEmpty()) {
                logger.warn("Пользователь не найден: {}", userUuid);
                return false;
            }

            Optional<ShortenedLink> linkOpt = linkDAO.findByShortCode(shortCode);
            if (linkOpt.isEmpty()) {
                logger.warn("Ссылка не найдена: {}", shortCode);
                return false;
            }

            ShortenedLink link = linkOpt.get();
            User user = userOpt.get();
            if (!link.getUserId().equals(user.getId())) {
                logger.warn("Пользователь {} не имеет прав на редактирование ссылки {}", userUuid, shortCode);
                return false;
            }
            
            linkDAO.updateMaxClicks(link.getId(), newMaxClicks);
            logger.info("Лимит переходов обновлен для ссылки {} : {} -> {}", shortCode, link.getMaxClicks(), newMaxClicks);
            return true;
        } catch (SQLException e) {
            logger.error("Ошибка при обновлении лимита переходов", e);
            return false;
        }
    }

    /**
     * Удалить все старые ссылки
     * @return кол-во удаленных ссылок
     */
    public int cleanupExpiredLinks() {
        try {
            int deleted = linkDAO.deleteExpiredLinks();
            logger.info("Очистка: удалено {} старых ссылок", deleted);
            return deleted;
        } catch (SQLException e) {
            logger.error("Ошибка при очистке старых ссылок", e);
            return 0;
        }
    }

    /**
     * Получить инфу о ссылке
     * @param shortCode короткий код
     * @return ShortenedLink
     */
    public ShortenedLink getLinkInfo(String shortCode) {
        try {
            Optional<ShortenedLink> linkOpt = linkDAO.findByShortCode(shortCode);
            return linkOpt.orElse(null);
        } catch (SQLException e) {
            logger.error("Ошибка при получении информации о ссылке", e);
            return null;
        }
    }

    /**
     * Сгенерировать уникальный короткий код
     * @param userId ID
     * @return уникальный код
     */
    private String generateUniqueShortCode(Long userId) throws SQLException {
        int codeLength = config.getShortCodeLength();
        int attempts = 0;
        int maxAttempts = 10;

        while (attempts < maxAttempts) {
            String shortCode = ShortCodeGenerator.generate(codeLength);
            if (!linkDAO.existsShortCodeForUser(userId, shortCode)) {
                return shortCode;
            }

            attempts++;
        }
        String baseCode = ShortCodeGenerator.generate(codeLength);
        return baseCode + UuidUtil.generateUuid().substring(0, 3);
    }
}
