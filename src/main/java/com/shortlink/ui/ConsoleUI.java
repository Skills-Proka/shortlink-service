package com.shortlink.ui;

import com.shortlink.config.AppConfig;
import com.shortlink.dao.DatabaseManager;
import com.shortlink.dao.ShortenedLinkDAO;
import com.shortlink.dao.UserDAO;
import com.shortlink.model.ShortenedLink;
import com.shortlink.model.User;
import com.shortlink.scheduler.AppScheduler;
import com.shortlink.service.LinkService;
import com.shortlink.service.UserService;
import com.shortlink.util.UuidUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.awt.*;
import java.net.URI;
import java.util.List;
import java.util.Scanner;

public class ConsoleUI {
    private static final Logger logger = LoggerFactory.getLogger(ConsoleUI.class);
    
    private LinkService linkService;
    private UserService userService;
    private AppConfig config;
    private User currentUser;
    private String currentUserUuid;
    private Scanner scanner;

    public ConsoleUI(AppConfig appConfig) {
        this.config = appConfig;
    }

    public void start() {
        try {
            logger.info("Запуск консольного интерфейса");
            
            initializeServices();
            scanner = new Scanner(System.in);
            showMainMenu();
            
        } catch (Exception e) {
            logger.error("Ошибка при запуске консольного интерфейса", e);
            System.err.println("Ошибка: " + e.getMessage());
        } finally {
            if (scanner != null) {
                scanner.close();
            }
        }
    }

    private void initializeServices() {
        DatabaseManager dbManager = config.getDatabaseManager();
        
        UserDAO userDAO = new UserDAO(dbManager);
        ShortenedLinkDAO linkDAO = new ShortenedLinkDAO(dbManager);
        
        linkService = new LinkService(userDAO, linkDAO);
        userService = new UserService(userDAO);
        
        AppScheduler scheduler = config.getScheduler();
        scheduler.startAll(linkService);
        
        logger.info("Сервисы инициализированы и планировщик запущен");
    }

    private void showMainMenu() {
        boolean running = true;
        
        while (running) {
            printHeader("СЕРВИС СОКРАЩЕНИЯ ССЫЛОК");
            
            if (currentUser == null) {
                System.out.println("\n[Вы не авторизированы]");
                System.out.println("1. Создать новый UUID и начать работу");
                System.out.println("2. Использовать существующий UUID");
                System.out.println("3. Выход");
                System.out.print("\nВыберите действие (1-3): ");
            } else {
                System.out.println("\n[Ваш UUID: " + currentUserUuid + "]");
                System.out.println("1. Создать сокращённую ссылку");
                System.out.println("2. Просмотреть мои ссылки");
                System.out.println("3. Перейти по сокращённой ссылке");
                System.out.println("4. Удалить ссылку");
                System.out.println("5. Обновить лимит переходов");
                System.out.println("6. Информация о ссылке");
                System.out.println("7. Смена пользователя");
                System.out.println("8. Выход");
                System.out.print("\nВыберите действие (1-8): ");
            }
            
            String choice = scanner.nextLine().trim();
            
            if (currentUser == null) {
                running = handleAuthMenu(choice);
            } else {
                running = handleMainMenu(choice);
            }
        }
        
        System.out.println("\nСпасибо за использование сервиса! До свидания!");
    }

    private boolean handleAuthMenu(String choice) {
        switch (choice) {
            case "1":
                createNewUser();
                return true;
            case "2":
                loadExistingUser();
                return true;
            case "3":
                return false;
            default:
                System.out.println(" Неверный выбор. Попробуйте снова.");
                return true;
        }
    }

    private boolean handleMainMenu(String choice) {
        switch (choice) {
            case "1":
                createShortenedLink();
                break;
            case "2":
                viewMyLinks();
                break;
            case "3":
                redirectToLink();
                break;
            case "4":
                deleteLink();
                break;
            case "5":
                updateMaxClicks();
                break;
            case "6":
                showLinkInfo();
                break;
            case "7":
                changeUser();
                break;
            case "8":
                return false;
            default:
                System.out.println(" Неверный выбор. Попробуйте снова.");
        }
        return true;
    }

    private void createNewUser() {
        printHeader("СОЗДАНИЕ НОВОГО ПОЛЬЗОВАТЕЛЯ");
        
        String newUuid = UuidUtil.generateUuid();
        UserService.UserWithUuid userWithUuid = userService.getOrCreateUser(newUuid);
        
        if (userWithUuid != null) {
            currentUser = userWithUuid.getUser();
            currentUserUuid = userWithUuid.getUuid();
            System.out.println("\n Новый пользователь создан успешно!");
            System.out.println("Ваш UUID: " + currentUserUuid);
            System.out.println("  Сохраните этот UUID для использования в будущем!");
        } else {
            System.out.println(" Ошибка при создании пользователя.");
        }
    }

    private void loadExistingUser() {
        printHeader("ЗАГРУЗКА СУЩЕСТВУЮЩЕГО ПОЛЬЗОВАТЕЛЯ");
        
        System.out.print("Введите ваш UUID: ");
        String uuid = scanner.nextLine().trim();
        
        if (uuid.isEmpty()) {
            System.out.println(" UUID не может быть пустым.");
            return;
        }
        
        User user = userService.getUser(uuid);
        
        if (user != null) {
            currentUser = user;
            currentUserUuid = uuid;
            System.out.println("\n Пользователь загружен успешно!");
            System.out.println("ID: " + user.getId());
            System.out.println("UUID: " + user.getUserUuid());
        } else {
            System.out.println(" Пользователь с таким UUID не найден.");
        }
    }

    private void createShortenedLink() {
        printHeader("СОЗДАНИЕ СОКРАЩЁННОЙ ССЫЛКИ");
        
        System.out.print("Введите длинный URL: ");
        String originalUrl = scanner.nextLine().trim();
        
        if (originalUrl.isEmpty()) {
            System.out.println(" URL не может быть пустым.");
            return;
        }
        
        System.out.print("Введите максимум переходов (оставьте пустым для неограниченных): ");
        String maxClicksStr = scanner.nextLine().trim();
        Integer maxClicks = null;
        
        if (!maxClicksStr.isEmpty()) {
            try {
                maxClicks = Integer.parseInt(maxClicksStr);
                if (maxClicks <= 0) {
                    System.out.println(" Максимум переходов должен быть положительным числом.");
                    return;
                }
            } catch (NumberFormatException e) {
                System.out.println(" Неверный формат числа.");
                return;
            }
        }
        
        ShortenedLink link = linkService.createShortenedLink(currentUserUuid, originalUrl, maxClicks);
        
        if (link != null) {
            System.out.println("\n Ссылка создана успешно!");
            System.out.println("Короткий код: " + link.getShortCode());
            System.out.println("Исходный URL: " + link.getOriginalUrl());
            System.out.println("Максимум переходов: " + (link.getMaxClicks() != null ? link.getMaxClicks() : "Неограниченно"));
            System.out.println("Срок действия: " + link.getExpiresAt());
        } else {
            System.out.println(" Ошибка при создании ссылки.");
        }
    }

    private void viewMyLinks() {
        printHeader("МОИ СОКРАЩЁННЫЕ ССЫЛКИ");
        
        List<ShortenedLink> links = linkService.getUserLinks(currentUserUuid);
        
        if (links.isEmpty()) {
            System.out.println("У вас ещё нет сокращённых ссылок.");
            return;
        }
        
        System.out.println("\nВсего ссылок: " + links.size() + "\n");
        
        for (int i = 0; i < links.size(); i++) {
            ShortenedLink link = links.get(i);
            printLinkInfo(i + 1, link);
            System.out.println();
        }
    }

    private void redirectToLink() {
        printHeader("ПЕРЕХОД ПО СОКРАЩЁННОЙ ССЫЛКЕ");
        
        System.out.print("Введите короткий код: ");
        String shortCode = scanner.nextLine().trim();
        
        if (shortCode.isEmpty()) {
            System.out.println(" Код не может быть пустым.");
            return;
        }
        
        String originalUrl = linkService.executeRedirect(shortCode);
        
        if (originalUrl == null) {
            ShortenedLink link = linkService.getLinkInfo(shortCode);
            if (link == null) {
                System.out.println(" Ссылка не найдена.");
            } else if (!link.getIsActive()) {
                System.out.println(" Ссылка деактивирована.");
            } else if (link.isExpired()) {
                System.out.println(" Время жизни ссылки истекло (24 часа).");
            } else if (link.isClickLimitExceeded()) {
                System.out.println(" Лимит переходов исчерпан.");
                System.out.println("Использовано переходов: " + link.getCurrentClicks() + " из " + link.getMaxClicks());
            }
            return;
        }
        
        System.out.println("\n Переход выполнен успешно!");
        System.out.println("Целевой URL: " + originalUrl);
        
        if (Desktop.isDesktopSupported()) {
            try {
                Desktop.getDesktop().browse(new URI(originalUrl));
                System.out.println(" Браузер открыт автоматически.");
            } catch (Exception e) {
                System.out.println("  Не удалось открыть браузер автоматически. Скопируйте URL выше.");
                logger.warn("Ошибка при открытии браузера", e);
            }
        } else {
            System.out.println("  Автоматическое открытие браузера недоступно. Скопируйте URL выше.");
        }
    }

    private void deleteLink() {
        printHeader("УДАЛЕНИЕ ССЫЛКИ");
        
        System.out.print("Введите короткий код ссылки для удаления: ");
        String shortCode = scanner.nextLine().trim();
        
        if (shortCode.isEmpty()) {
            System.out.println(" Код не может быть пустым.");
            return;
        }
        
        System.out.print("Вы уверены? Это действие необратимо (y/n): ");
        String confirm = scanner.nextLine().trim().toLowerCase();
        
        if (!confirm.equals("y")) {
            System.out.println("Отмена.");
            return;
        }
        
        boolean deleted = linkService.deleteLink(currentUserUuid, shortCode);
        
        if (deleted) {
            System.out.println(" Ссылка удалена успешно.");
        } else {
            System.out.println(" Ошибка при удалении ссылки. Проверьте код.");
        }
    }

    private void updateMaxClicks() {
        printHeader("ОБНОВЛЕНИЕ ЛИМИТА ПЕРЕХОДОВ");
        
        System.out.print("Введите короткий код ссылки: ");
        String shortCode = scanner.nextLine().trim();
        
        if (shortCode.isEmpty()) {
            System.out.println(" Код не может быть пустым.");
            return;
        }
        
        System.out.print("Введите новое максимальное количество переходов: ");
        String maxClicksStr = scanner.nextLine().trim();
        
        try {
            Integer newMaxClicks = Integer.parseInt(maxClicksStr);
            if (newMaxClicks <= 0) {
                System.out.println(" Максимум должен быть положительным.");
                return;
            }
            
            boolean updated = linkService.updateMaxClicks(currentUserUuid, shortCode, newMaxClicks);
            
            if (updated) {
                System.out.println(" Лимит переходов обновлён на " + newMaxClicks);
            } else {
                System.out.println(" Ошибка при обновлении. Проверьте код.");
            }
        } catch (NumberFormatException e) {
            System.out.println(" Неверный формат числа.");
        }
    }

    private void showLinkInfo() {
        printHeader("ИНФОРМАЦИЯ О ССЫЛКЕ");
        
        System.out.print("Введите короткий код: ");
        String shortCode = scanner.nextLine().trim();
        
        if (shortCode.isEmpty()) {
            System.out.println(" Код не может быть пустым.");
            return;
        }
        
        ShortenedLink link = linkService.getLinkInfo(shortCode);
        
        if (link == null) {
            System.out.println(" Ссылка не найдена.");
            return;
        }
        
        System.out.println();
        printLinkInfo(1, link);
        
        System.out.println();
        if (!link.getIsActive()) {
            System.out.println(" Статус: ДЕАКТИВИРОВАНА");
        } else if (link.isExpired()) {
            System.out.println(" Статус: ИСТЕКЛА (24 часа прошли)");
        } else if (link.isClickLimitExceeded()) {
            System.out.println(" Статус: ЛИМИТ ИСЧЕРПАН");
        } else {
            System.out.println(" Статус: АКТИВНА");
        }
    }

    private void changeUser() {
        currentUser = null;
        currentUserUuid = null;
        System.out.println(" Вы вышли из аккаунта.");
    }

    private void printHeader(String title) {
        System.out.println("\n" + "=".repeat(50));
        System.out.println("  " + title);
        System.out.println("=".repeat(50));
    }

    private void printLinkInfo(int number, ShortenedLink link) {
        System.out.println("[Ссылка #" + number + "]");
        System.out.println("  Короткий код: " + link.getShortCode());
        System.out.println("  Исходный URL: " + link.getOriginalUrl());
        System.out.println("  Создана: " + link.getCreatedAt());
        System.out.println("  Истекает: " + link.getExpiresAt());
        System.out.println("  Переходов: " + link.getCurrentClicks() + 
                          (link.getMaxClicks() != null ? " / " + link.getMaxClicks() : " (неограниченно)"));
        System.out.println("  Активна: " + (link.getIsActive() ? "Да" : "Нет"));
    }
}
