package com.shortlink.util;

import java.util.UUID;

public class UuidUtil {
    
    /**
     * Генерировать новый UUID
     * @return UUID строку
     */
    public static String generateUuid() {
        return UUID.randomUUID().toString();
    }

    /**
     * Проверить на валидный UUID
     * @param uuid строка для проверки
     * @return true если валидный
     */
    public static boolean isValidUuid(String uuid) {
        try {
            UUID.fromString(uuid);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
