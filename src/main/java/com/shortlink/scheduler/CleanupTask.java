package com.shortlink.scheduler;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.shortlink.service.LinkService;

public class CleanupTask implements Runnable {
    private static final Logger logger = LoggerFactory.getLogger(CleanupTask.class);
    private final LinkService linkService;
    private volatile boolean running = true;
    private static final long CLEANUP_INTERVAL_MS = 60 * 60 * 1000;

    public CleanupTask(LinkService linkService) {
        this.linkService = linkService;
    }

    @Override
    public void run() {
        logger.info("Фоновая задача очистки запущена");

        while (running) {
            try {
                Thread.sleep(CLEANUP_INTERVAL_MS);

                if (!running) {
                    break;
                }

                logger.debug("Запуск очистки старых ссылок...");
                int deletedCount = linkService.cleanupExpiredLinks();
                logger.info("Очистка завершена. Удалено ссылок: {}", deletedCount);
            } catch (InterruptedException e) {
                logger.info("Фоновая задача прервана");
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                logger.error("Ошибка при выполнении фоновой задачи", e);
            }
        }
        logger.info("Фоновая задача остановлена");
    }

    public void stop() {
        logger.info("Остановка фоновой задачи...");
        running = false;
    }
}
