package org.shortener;

import java.io.InputStream;
import java.util.Properties;

public class Config {
    private static Config instance;
    private final Properties properties;
    
    private static final int DEFAULT_TTL_MINUTES = 1440;
    private static final long DEFAULT_CLEANUP_INTERVAL_MINUTES = 30;
    private static final int DEFAULT_SHORT_CODE_LENGTH = 6;
    private static final int DEFAULT_URL_MAX_LENGTH = 2048;
    private static final String DEFAULT_SHORT_URL_BASE = "clck.ru";
    private static final String DEFAULT_STORAGE_JSON_FILE = "urls.json";
    private static final String DEFAULT_USERS_JSON_FILE = "users.json";
    
    private Config() {
        properties = new Properties();
        loadConfig();
    }
    
    public static synchronized Config getInstance() {
        if (instance == null) {
            instance = new Config();
        }
        return instance;
    }
    
    private void loadConfig() {
        try (InputStream inputStream = getClass().getClassLoader()
                .getResourceAsStream("config.properties")) {
            if (inputStream == null) {
                System.out.println("Файл config.properties не найден. Используются значения по умолчанию.");
                return;
            }
            
            properties.load(inputStream);
        } catch (Exception e) {
            System.out.println("Ошибка при загрузке конфигурации: " + e.getMessage() + 
                          ". Используются значения по умолчанию.");
        }
    }
    
    public int getTtlMinutes() {
        return getIntProperty("link.ttl.minutes", DEFAULT_TTL_MINUTES);
    }
    
    public long getCleanupIntervalMinutes() {
        return getLongProperty("cleanup.interval.minutes", DEFAULT_CLEANUP_INTERVAL_MINUTES);
    }
    
    public int getShortCodeLength() {
        return getIntProperty("short.code.length", DEFAULT_SHORT_CODE_LENGTH);
    }
    
    public int getUrlMaxLength() {
        return getIntProperty("url.max.length", DEFAULT_URL_MAX_LENGTH);
    }
    
    public String getShortUrlBase() {
        return getStringProperty("short.url.base", DEFAULT_SHORT_URL_BASE);
    }
    
    public String getStorageJsonFile() {
        return getStringProperty("storage.json.file", DEFAULT_STORAGE_JSON_FILE);
    }
    
    public String getUsersJsonFile() {
        return getStringProperty("users.json.file", DEFAULT_USERS_JSON_FILE);
    }
    
    private String getStringProperty(String key, String defaultValue) {
        String value = properties.getProperty(key);
        return value != null ? value.trim() : defaultValue;
    }
    
    private int getIntProperty(String key, int defaultValue) {
        String value = properties.getProperty(key);
        if (value == null) {
            return defaultValue;
        }
        
        try {
            int intValue = Integer.parseInt(value.trim());
            if (intValue <= 0) {
                System.out.println("Значение " + key + " должно быть положительным. Используется значение по умолчанию: " + defaultValue);
                return defaultValue;
            }
            return intValue;
        } catch (NumberFormatException e) {
            System.out.println("Некорректное значение " + key + ": " + value + ". Используется значение по умолчанию: " + defaultValue);
            return defaultValue;
        }
    }
    

    private long getLongProperty(String key, long defaultValue) {
        String value = properties.getProperty(key);
        if (value == null) {
            return defaultValue;
        }
        
        try {
            long longValue = Long.parseLong(value.trim());
            if (longValue <= 0) {
                System.out.println("Значение " + key + " должно быть положительным. Используется значение по умолчанию: " + defaultValue);
                return defaultValue;
            }
            return longValue;
        } catch (NumberFormatException e) {
            System.out.println("Некорректное значение " + key + ": " + value + ". Используется значение по умолчанию: " + defaultValue);
            return defaultValue;
        }
    }
}
