package com.shortlink.util;

import java.util.Random;

public class ShortCodeGenerator {
    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghjkmnpqrstuvwxyz0123456789";
    private static final Random random = new Random();

    /**
     * Генерировать случайный короткий код
     * @param length длина кода
     * @return сгенерированный код
     */
    public static String generate(int length) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < length; i++) {
            sb.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return sb.toString();
    }

    /**
     * Генерировать короткий код с дефолтной длиной
     * @return код
     */
    public static String generate() {
        return generate(6);
    }
}
