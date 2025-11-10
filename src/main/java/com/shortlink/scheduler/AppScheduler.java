package com.shortlink.scheduler;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.shortlink.service.LinkService;

public class AppScheduler {
    private static final Logger logger = LoggerFactory.getLogger(AppScheduler.class);
    private Thread cleanupThread;
    private CleanupTask cleanupTask;

    public void startAll(LinkService linkService) {
        logger.info("Запуск планировщика фоновых задач");
        startCleanupTask(linkService);
    }

    private void startCleanupTask(LinkService linkService) {
        cleanupTask = new CleanupTask(linkService);
        cleanupThread = new Thread(cleanupTask, "CleanupTask");
        cleanupThread.setDaemon(true);
        cleanupThread.start();

        logger.info("Задача очистки старых ссылок запущена");
    }

    public void stopAll() {
        logger.info("Остановка планировщика фоновых задач");

        if (cleanupTask != null) {
            cleanupTask.stop();
        }

        if (cleanupThread != null) {
            try {
                cleanupThread.join(5000);
            } catch (InterruptedException e) {
                logger.warn("Прерывание при ожидании завершения потока", e);
                Thread.currentThread().interrupt();
            }
        }
        logger.info("Планировщик остановлен");
    }
}
