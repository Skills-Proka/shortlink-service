package com.shortlink;

import org.slf4j.Logger;
import com.shortlink.config.AppConfig;
import com.shortlink.ui.ConsoleUI;
import org.slf4j.LoggerFactory;

public class Main {
    private static final Logger logger = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) {
        AppConfig config = null;
        try {
            logger.info("=== Запуск Сервиса Сокращения Ссылок ===");
            config = AppConfig.getInstance();
            config.initialize();

            logger.info("Запуск фоновых задач...");

            ConsoleUI ui = new ConsoleUI(config);
            ui.start();
        } catch (Exception e) {
            logger.error("Критическая ошибка при запуске приложения", e);
            System.err.println("Ошибка: " + e.getMessage());
            e.printStackTrace();
        } finally {
            if (config != null) {
                config.shutdown();
            }
        }
    }
}
