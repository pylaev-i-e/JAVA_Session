package org.shortener;


import org.shortener.exceptions.InvalidUrlException;
import org.shortener.exceptions.UrlNotFoundException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.type.CollectionType;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.*;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

public class UrlShortenerService {
    private final Map<String, ShortUrl> urlMap;
    private final Random random;
    private static final String CHARS = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private final Config config;
    private final String jsonStorageFile;
    private final ObjectMapper objectMapper;

    public UrlShortenerService() {
        this.urlMap = new HashMap<>();
        this.random = new Random();
        this.config = Config.getInstance();
        this.jsonStorageFile = config.getStorageJsonFile();
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
        
        try {
            loadFromJson();
        } catch (IOException e) {
            System.out.println("Не удалось загрузить данные из JSON файла: " + e.getMessage());
        }
    }

    public String createShortUrl(String originalUrl, UUID userId, int maxClicks) throws InvalidUrlException {
        validateUrl(originalUrl);
        
        if (maxClicks <= 0) {
            throw new InvalidUrlException("Лимит переходов должен быть больше 0");
        }

        String shortCode = generateShortCode();
        ShortUrl shortUrl = new ShortUrl(shortCode, originalUrl, userId, maxClicks, config.getTtlMinutes());
        urlMap.put(shortCode, shortUrl);
        autoSave();
        return shortCode;
    }


    public String getOriginalUrl(String shortCode) throws UrlNotFoundException {
        ShortUrl shortUrl = urlMap.get(shortCode);
        if (shortUrl == null) {
            throw new UrlNotFoundException("Короткая ссылка не найдена: " + shortCode);
        }

        if (shortUrl.isExpired()) {
            throw new UrlNotFoundException("УВЕДОМЛЕНИЕ: Время жизни ссылки истекло! Ссылка была создана " + 
                   shortUrl.getCreatedAt() + " и истекла " + shortUrl.getExpiresAt());
        }

        if (shortUrl.isClickLimitExceeded()) {
            throw new UrlNotFoundException("УВЕДОМЛЕНИЕ: Лимит переходов исчерпан! Достигнут лимит " + 
                   shortUrl.getMaxClicks() + " переходов.");
        }

        shortUrl.incrementAccessCount();
        autoSave();
        return shortUrl.getOriginalUrl();
    }


    public ShortUrl getUrlForEditing(String shortCode) {
        return urlMap.get(shortCode);
    }


    public void updateUrl(String shortCode, UUID userId, String newOriginalUrl, Integer newMaxClicks) 
            throws UrlNotFoundException, InvalidUrlException {
        ShortUrl shortUrl = urlMap.get(shortCode);
        if (shortUrl == null) {
            throw new UrlNotFoundException("Короткая ссылка не найдена: " + shortCode);
        }
        
        if (!shortUrl.getUserId().equals(userId)) {
            throw new UrlNotFoundException("У вас нет прав для редактирования этой ссылки. Эта ссылка принадлежит другому пользователю.");
        }
        
        if (newOriginalUrl != null && !newOriginalUrl.trim().isEmpty()) {
            validateUrl(newOriginalUrl);
            shortUrl.setOriginalUrl(newOriginalUrl.trim());
        }
        
        if (newMaxClicks != null) {
            if (newMaxClicks <= 0) {
                throw new InvalidUrlException("Лимит переходов должен быть больше 0");
            }
            shortUrl.setMaxClicks(newMaxClicks);
        }
        
        autoSave();
        System.out.println("Ссылка успешно обновлена");
    }


    public void deleteUrl(String shortCode, UUID userId) throws UrlNotFoundException {
        ShortUrl shortUrl = urlMap.get(shortCode);
        if (shortUrl == null) {
            throw new UrlNotFoundException("Короткая ссылка не найдена: " + shortCode);
        }
        
        if (!shortUrl.getUserId().equals(userId)) {
            throw new UrlNotFoundException("У вас нет прав для удаления этой ссылки");
        }
        
        ShortUrl removed = urlMap.remove(shortCode);
        autoSave();
        System.out.println("Удалена ссылка: " + removed);
    }
    

    public String getUnavailabilityReason(String shortCode) {
        ShortUrl shortUrl = urlMap.get(shortCode);
        
        if (shortUrl == null) {
            return "Ссылка не найдена";
        }

        if (shortUrl.isExpired()) {
            return "УВЕДОМЛЕНИЕ: Время жизни ссылки истекло! Ссылка была создана " + 
                   shortUrl.getCreatedAt() + " и истекла " + shortUrl.getExpiresAt();
        }

        if (shortUrl.isClickLimitExceeded()) {
            return "УВЕДОМЛЕНИЕ: Лимит переходов исчерпан! Достигнут лимит " + 
                   shortUrl.getMaxClicks() + " переходов.";
        }

        return null;
    }
    

    public String getLinkStatus(String shortCode) {
        ShortUrl shortUrl = urlMap.get(shortCode);
        
        if (shortUrl == null) {
            return "Ссылка не найдена";
        }

        if (shortUrl.isExpired()) {
            return "Время жизни ссылки истекло";
        }

        if (shortUrl.isClickLimitExceeded()) {
            return "Лимит переходов исчерпан";
        }

        return "Ссылка активна. Переходов: " + shortUrl.getAccessCount() + "/" + shortUrl.getMaxClicks();
    }
    

    public List<ShortUrl> getUserLinks(UUID userId) {
        return urlMap.values().stream()
                .filter(url -> url.getUserId().equals(userId))
                .collect(Collectors.toList());
    }
    
 
    public int deleteExpiredLinks() {
        List<String> expiredCodes = urlMap.values().stream()
                .filter(ShortUrl::isExpired)
                .map(ShortUrl::getShortCode)
                .collect(Collectors.toList());

        int deletedCount = 0;
        for (String code : expiredCodes) {
            urlMap.remove(code);
            deletedCount++;
        }
        if (deletedCount > 0) {
            autoSave();
        }
        return deletedCount;
    }

    public void showAllUrls() {
        if (urlMap.isEmpty()) {
            System.out.println("Нет сохраненных ссылок");
            return;
        }

        System.out.println("\n=== Все сокращенные ссылки ===");
        urlMap.values().stream()
                .sorted(Comparator.comparing(ShortUrl::getCreatedAt).reversed())
                .forEach(System.out::println);
    }

    public void showStatistics() {
        if (urlMap.isEmpty()) {
            System.out.println("Нет данных для статистики");
            return;
        }

        System.out.println("\n=== Статистика ===");
        System.out.println("Всего ссылок: " + urlMap.size());

        int totalClicks = urlMap.values().stream()
                .mapToInt(ShortUrl::getAccessCount)
                .sum();
        System.out.println("Всего переходов: " + totalClicks);

        double avgClicks = urlMap.values().stream()
                .mapToInt(ShortUrl::getAccessCount)
                .average()
                .orElse(0.0);
        System.out.println("Средних переходов на ссылку: " + String.format("%.2f", avgClicks));

        ShortUrl mostPopular = urlMap.values().stream()
                .max(Comparator.comparingInt(ShortUrl::getAccessCount))
                .orElse(null);

        if (mostPopular != null && mostPopular.getAccessCount() > 0) {
            System.out.println("\nСамая популярная ссылка:");
            System.out.println(mostPopular);
        }

    }

    public void saveToCSV(String filename) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(filename))) {
            writer.write("ShortCode,OriginalUrl,UserId,MaxClicks,CreatedAt,ExpiresAt,AccessCount\n");

            for (ShortUrl url : urlMap.values()) {
                writer.write(url.getShortCode() + "," + url.getOriginalUrl() + "," +
                        url.getUserId() + "," + url.getMaxClicks() + "," +
                        url.getCreatedAt() + "," + url.getExpiresAt() + "," + 
                        url.getAccessCount() + "\n");
            }
        }
        System.out.println("Данные сохранены в " + filename);
    }

    public void loadFromCSV(String filename) throws IOException {
        urlMap.clear();

        try (BufferedReader reader = new BufferedReader(new FileReader(filename))) {
            String line = reader.readLine(); // пропускаем заголовок

            while ((line = reader.readLine()) != null) {
                String[] parts = line.split(",");
                
                if (parts.length >= 7) {
                    String shortCode = parts[0];
                    String originalUrl = parts[1];
                    UUID userId = UUID.fromString(parts[2]);
                    int maxClicks = Integer.parseInt(parts[3]);
                    LocalDateTime createdAt = LocalDateTime.parse(parts[4]);
                    LocalDateTime expiresAt = LocalDateTime.parse(parts[5]);
                    int accessCount = Integer.parseInt(parts[6]);

                    ShortUrl shortUrl = new ShortUrl(shortCode, originalUrl, userId, maxClicks, 
                                                    createdAt, expiresAt, accessCount);
                    urlMap.put(shortCode, shortUrl);
                } 
            }
        }
        System.out.println("Данные загружены из " + filename);
        autoSave(); 
    }

    public void saveToJson() throws IOException {
        List<ShortUrl> urls = new ArrayList<>(urlMap.values());
        objectMapper.writerWithDefaultPrettyPrinter()
                .writeValue(new File(jsonStorageFile), urls);
        System.out.println("Данные сохранены в JSON файл: " + jsonStorageFile);
    }

    public void loadFromJson() throws IOException {
        File file = new File(jsonStorageFile);
        if (!file.exists() || file.length() == 0) {
            System.out.println("JSON файл не существует или пуст. Начинаем с пустого хранилища.");
            return;
        }

        CollectionType listType = objectMapper.getTypeFactory()
                .constructCollectionType(List.class, ShortUrl.class);

        List<ShortUrl> urls = objectMapper.readValue(file, listType);

        urlMap.clear();
        for (ShortUrl url : urls) {
            urlMap.put(url.getShortCode(), url);
        }

        System.out.println("Загружено " + urlMap.size() + " ссылок из JSON файла: " + jsonStorageFile);
    }

    private void autoSave() {
        try {
            saveToJson();
        } catch (IOException e) {
            System.err.println("Ошибка при автоматическом сохранении в JSON: " + e.getMessage());
        }
    }

    private String generateShortCode() {
        int codeLength = config.getShortCodeLength();
        String shortCode;
        do {
            StringBuilder sb = new StringBuilder(codeLength);
            for (int i = 0; i < codeLength; i++) {
                sb.append(CHARS.charAt(random.nextInt(CHARS.length())));
            }
            shortCode = sb.toString();
        } while (urlMap.containsKey(shortCode));
        return shortCode;
    }

    private void validateUrl(String url) throws InvalidUrlException {
        if (url == null || url.trim().isEmpty()) {
            throw new InvalidUrlException("URL не может быть пустым");
        }

        if (!url.matches("^https?://.*")) {
            throw new InvalidUrlException("URL должен начинаться с http:// или https://");
        }

        int maxLength = config.getUrlMaxLength();
        if (url.length() > maxLength) {
            throw new InvalidUrlException("URL слишком длинный (максимум " + maxLength + " символов)");
        }
    }
}