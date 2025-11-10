package com.shortlink.config;

import com.shortlink.dao.DatabaseManager;
import com.shortlink.scheduler.AppScheduler;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AppConfig {
    private static final Logger logger = LoggerFactory.getLogger(AppConfig.class);
    private static AppConfig instance;

    public static final String DB_PATH = "shortlink.db";
    public static final int LINK_TTL_HOURS = 24;
    public static final int SHORT_CODE_LENGTH = 6;

    private DatabaseManager databaseManager;
    private AppScheduler scheduler;

    private AppConfig() {
    }

    public static synchronized AppConfig getInstance() {
        if (instance == null) {
            instance = new AppConfig();
        }
        return instance;
    }

    public void initialize() {
        try {
            logger.info("Инициализация конфигурации приложения...");

            databaseManager = new DatabaseManager(DB_PATH);
            databaseManager.initialize();

            scheduler = new AppScheduler();

            logger.info("Конфигурация инициализирована успешно");
        } catch (Exception e) {
            logger.error("Ошибка при инициализации конфигурации", e);
            throw new RuntimeException("Не удалось инициализировать приложение", e);
        }
    }

    public DatabaseManager getDatabaseManager() {
        if (databaseManager == null) {
            throw new IllegalStateException("DatabaseManager не инициализирован");
        }
        return databaseManager;
    }

    public AppScheduler getScheduler() {
        if (scheduler == null) {
            throw new IllegalStateException("AppScheduler не инициализирован");
        }
        return scheduler;
    }

    public String getDbPath() {
        return DB_PATH;
    }

    public int getLinkTtlHours() {
        return LINK_TTL_HOURS;
    }

    public int getShortCodeLength() {
        return SHORT_CODE_LENGTH;
    }

    public void shutdown() {
        logger.info("Завершение работы приложения...");

        if (scheduler != null) {
            scheduler.stopAll();
        }

        if (databaseManager != null) {
            databaseManager.close();
        }

        logger.info("Приложение завершено");
    }
}
