package com.shortlink.service;

import java.sql.SQLException;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.shortlink.dao.UserDAO;
import com.shortlink.model.User;
import com.shortlink.util.UuidUtil;

public class UserService {
    private static final Logger logger = LoggerFactory.getLogger(UserService.class);
    private final UserDAO userDAO;

    public UserService(UserDAO userDAO) {
        this.userDAO = userDAO;
    }

    /**
     * Получить или создать пользователя
     * @param userUuid UUID или null для создания нового
     * @return User и его UUID
     */
    public UserWithUuid getOrCreateUser(String userUuid) {
        try {    
            String uuid = userUuid;

            if (uuid == null || uuid.trim().isEmpty()) {
                uuid = UuidUtil.generateUuid();
                logger.info("Сгенерированный новый UUID: {}", uuid);
            }

            logger.debug("Попытка получить или создать пользователя с UUID: {}", uuid);

            User user = userDAO.getOrCreateUser(uuid);
            logger.info("Пользователь получен/создан успешно: {}", uuid);
            return new UserWithUuid(user, uuid);
        } catch (SQLException e) {
            logger.error("Ошибка при работе с пользователем", e);
            return null;
        } catch (Exception e) {
            logger.error("Неожиданная ошибка при работе с пользователем", e);
            return null;
        }
    } 

    /**
     * Получить пользователя по UUID
     * @param userUuid UUID
     * @return User
     */
    public User getUser(String userUuid) {
        try {
            Optional<User> user = userDAO.findByUuid(userUuid);
            return user.orElse(null);
        } catch (SQLException e) {
            logger.error("Ошибка при получении пользователя", e);
            return null;
        }
    }

    public static class UserWithUuid {
        private final User user;
        private final String uuid;

        public UserWithUuid(User user, String uuid) {
            this.user = user;
            this.uuid = uuid;
        }

        public User getUser() {
            return user;
        }

        public String getUuid() {
            return uuid;
        }
    }
}
