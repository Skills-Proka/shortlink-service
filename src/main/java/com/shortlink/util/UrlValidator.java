package com.shortlink.util;

import java.net.MalformedURLException;
import java.net.URL;

public class UrlValidator {
    /**
     * Проверка на валидный URL строки
     * @param urlString строка для проверки
     * @return true если валидный
     */
    public static boolean isValidUrl(String urlString) {
        try {
            String url = urlString;
            if (!url.startsWith("http://") && !url.startsWith("https://")) {
                url = "https://" + url;
            }

            new URL(url);
            return true;
        } catch (MalformedURLException e) {
            return false;
        }
    }

    /**
     * нормализовать URL
     * @param urlString исходный URL
     * @return нормализованный URL
     */
    public static String normalizeUrl(String urlString) {
        if (!urlString.startsWith("http://") && !urlString.startsWith("https://")) {
            return "https://" + urlString;
        }
        return urlString;
    }
}
