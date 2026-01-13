package org.shortener;

import org.shortener.exceptions.InvalidUrlException;
import org.shortener.exceptions.UrlNotFoundException;
import org.shortener.exceptions.UserNotFoundException;
import org.shortener.exceptions.InvalidCredentialsException;
import org.shortener.exceptions.UserAlreadyExistsException;
import org.shortener.util.BrowserUtil;

import java.io.IOException;
import java.util.List;
import java.util.Scanner;

public class Main {
    private static final Scanner scanner = new Scanner(System.in);
    private static final UrlShortenerService urlShortenerService = new UrlShortenerService();
    private static final UserService userService = new UserService();
    private static final Config config = Config.getInstance();
    private static User currentUser;
    private static ExpiredLinksCleaner expiredLinksCleaner;

    public static void main(String[] args) {
        System.out.println("=== Сервис сокращения URL ===\n");
        
        expiredLinksCleaner = new ExpiredLinksCleaner(urlShortenerService);
        System.out.println("Выполняется начальная очистка просроченных ссылок...");
        expiredLinksCleaner.cleanupOnce();
        expiredLinksCleaner.start();

        boolean running = true;
        while (running) {
            printMenu();
            int choice = getIntInput("Выберите действие: ");
            
            try {
                if (currentUser == null) {
                    // Меню для неавторизованного пользователя
                    switch (choice) {
                        case 1 -> register();
                        case 2 -> login();
                        case 3 -> createShortUrl();
                        case 4 -> openShortUrlInBrowser();
                        case 5 -> getOriginalUrl();
                        case 6 -> editUrl();
                        case 7 -> deleteUrl();
                        case 8 -> showMyUrls();
                        case 9 -> urlShortenerService.showAllUrls();
                        case 10 -> urlShortenerService.showStatistics();
                        case 11 -> saveToCSV();
                        case 12 -> loadFromCSV();
                        case 13 -> {
                            System.out.println("До свидания!");
                            expiredLinksCleaner.stop();
                            running = false;
                        }
                        default -> System.out.println("Неверный выбор. Попробуйте снова.");
                    }
                } else {
                    // Меню для авторизованного пользователя
                    switch (choice) {
                        case 1 -> logout();
                        case 2 -> createShortUrl();
                        case 3 -> openShortUrlInBrowser();
                        case 4 -> getOriginalUrl();
                        case 5 -> editUrl();
                        case 6 -> deleteUrl();
                        case 7 -> showMyUrls();
                        case 8 -> urlShortenerService.showAllUrls();
                        case 9 -> urlShortenerService.showStatistics();
                        case 10 -> saveToCSV();
                        case 11 -> loadFromCSV();
                        case 12 -> showUserInfo();
                        case 13 -> {
                            System.out.println("До свидания!");
                            expiredLinksCleaner.stop();
                            running = false;
                        }
                        default -> System.out.println("Неверный выбор. Попробуйте снова.");
                    }
                }
            } catch (InvalidUrlException | UrlNotFoundException | UserNotFoundException | InvalidCredentialsException |
                     UserAlreadyExistsException e) {
                System.out.println("Ошибка: " + e.getMessage());
            } catch (IOException e) {
                System.out.println("Ошибка ввода/вывода: " + e.getMessage());
            } catch (Exception e) {
                System.out.println("Произошла ошибка: " + e.getMessage());
            }
            
            if (running) {
                System.out.println("\nНажмите Enter для продолжения...");
                scanner.nextLine();
            }
        }
        
        scanner.close();
    }

    private static void printMenu() {
        System.out.println("\n========== МЕНЮ ==========");
        if (currentUser != null) {
            System.out.println("Пользователь: " + currentUser.getUsername() + " (ID: " + currentUser.getUserId() + ")");
        } else {
            System.out.println("Вы не авторизованы");
        }
        
        int menuNumber = 1;
        
        if (currentUser == null) {
            System.out.println("\n--- Авторизация ---");
            System.out.println((menuNumber++) + ". Регистрация");
            System.out.println((menuNumber++) + ". Вход");
        } else {
            System.out.println("\n--- Авторизация ---");
            System.out.println((menuNumber++) + ". Выход");
        }
        
        System.out.println("\n--- Работа со ссылками ---");
        System.out.println((menuNumber++) + ". Создать короткую ссылку");
        System.out.println((menuNumber++) + ". Перейти по короткой ссылке (открыть в браузере)");
        System.out.println((menuNumber++) + ". Получить оригинальный URL");
        System.out.println((menuNumber++) + ". Редактировать ссылку");
        System.out.println((menuNumber++) + ". Удалить ссылку");
        System.out.println((menuNumber++) + ". Показать мои ссылки");
        System.out.println((menuNumber++) + ". Показать все ссылки");
        System.out.println((menuNumber++) + ". Показать статистику");
        
        System.out.println("\n--- Экспорт/Импорт ---");
        System.out.println((menuNumber++) + ". Сохранить в CSV");
        System.out.println((menuNumber++) + ". Загрузить из CSV");
        
        System.out.println("\n--- Прочее ---");
        if (currentUser != null) {
            System.out.println((menuNumber++) + ". Информация о пользователе");
        }
        System.out.println((menuNumber++) + ". Выход");
        System.out.println("==========================\n");
    }

    private static void register() throws UserAlreadyExistsException {
        System.out.print("Введите имя пользователя: ");
        String username = scanner.nextLine().trim();
        
        System.out.print("Введите пароль: ");
        String password = scanner.nextLine().trim();
        
        User user = userService.register(username, password);
        currentUser = user;
        System.out.println("Регистрация успешна! Добро пожаловать, " + username);
        System.out.println("Ваш ID: " + user.getUserId());
    }

    private static void login() throws UserNotFoundException, InvalidCredentialsException {
        System.out.print("Введите имя пользователя: ");
        String username = scanner.nextLine().trim();
        
        System.out.print("Введите пароль: ");
        String password = scanner.nextLine().trim();
        
        User user = userService.login(username, password);
        currentUser = user;
        System.out.println("Вход выполнен успешно! Добро пожаловать, " + username);
    }

    private static void logout() {
        if (currentUser == null) {
            System.out.println("Вы не авторизованы");
            return;
        }
        String username = currentUser.getUsername();
        currentUser = null;
        System.out.println("Вы вышли из системы. До свидания, " + username + "!");
    }

    private static void createShortUrl() throws InvalidUrlException {
        if (currentUser == null) {
            System.out.println("Ошибка: Необходимо войти в систему для создания ссылок.");
            return;
        }
        
        System.out.print("Введите URL для сокращения: ");
        String originalUrl = scanner.nextLine().trim();
        
        if (originalUrl.isEmpty()) {
            throw new InvalidUrlException("URL не может быть пустым");
        }
        
        System.out.print("Введите лимит переходов: ");
        int maxClicks;
        try {
            String maxClicksInput = scanner.nextLine().trim();
            if (maxClicksInput.isEmpty()) {
                throw new InvalidUrlException("Лимит переходов не может быть пустым");
            }
            maxClicks = Integer.parseInt(maxClicksInput);
            if (maxClicks <= 0) {
                throw new InvalidUrlException("Лимит должен быть больше 0");
            }
        } catch (NumberFormatException e) {
            throw new InvalidUrlException("Некорректное число. Введите целое положительное число.");
        }
        
        String shortCode = urlShortenerService.createShortUrl(originalUrl, currentUser.getUserId(), maxClicks);
        System.out.println("Короткая ссылка создана: " + config.getShortUrlBase() + "/" + shortCode);
        System.out.println("Полная ссылка: " + originalUrl);
        System.out.println("Лимит переходов: " + maxClicks);
        System.out.println("Время жизни: " + config.getTtlMinutes() + " минут");
    }

    private static void openShortUrlInBrowser() throws UrlNotFoundException {
        System.out.print("Введите короткий код или полную короткую ссылку: ");
        String input = scanner.nextLine().trim();
        
        String shortCode = extractShortCode(input);
        
        try {
            String originalUrl = urlShortenerService.getOriginalUrl(shortCode);
            
            String status = urlShortenerService.getLinkStatus(shortCode);
            System.out.println("Статус: " + status);
            System.out.println("Оригинальный URL: " + originalUrl);
            
            if (BrowserUtil.openInBrowser(originalUrl)) {
                System.out.println("Переход выполнен успешно");
            } else {
                System.out.println("Не удалось открыть браузер автоматически. URL: " + originalUrl);
            }
        } catch (UrlNotFoundException e) {
            throw e;
        }
    }
    
    private static String extractShortCode(String input) {
        String shortUrlBase = config.getShortUrlBase();
        String prefix = shortUrlBase + "/";
        
        if (input.startsWith(prefix)) {
            return input.substring(prefix.length());
        }
        
        if (input.startsWith("http://") || input.startsWith("https://")) {
            String urlBaseWithProtocol = input.contains("https://") ? "https://" + prefix : "http://" + prefix;
            if (input.startsWith(urlBaseWithProtocol)) {
                return input.substring(urlBaseWithProtocol.length());
            }
            // Также проверяем вариант, где base может быть просто доменом
            int baseIndex = input.indexOf(prefix);
            if (baseIndex != -1) {
                return input.substring(baseIndex + prefix.length());
            }
        }
        
        return input;
    }
    

    private static void getOriginalUrl() throws UrlNotFoundException {
        System.out.print("Введите короткий код: ");
        String shortCode = scanner.nextLine().trim();
        
        try {
            String originalUrl = urlShortenerService.getOriginalUrl(shortCode);
            String status = urlShortenerService.getLinkStatus(shortCode);
            System.out.println("Статус: " + status);
            System.out.println("Оригинальный URL: " + originalUrl);
        } catch (UrlNotFoundException e) {
            throw e;
        }
    }

    private static void editUrl() throws UrlNotFoundException, InvalidUrlException {
        if (currentUser == null) {
            System.out.println("Ошибка: Вы не авторизованы. Необходимо войти в систему.");
            return;
        }
        
        System.out.print("Введите короткий код ссылки для редактирования: ");
        String shortCode = scanner.nextLine().trim();
        
        if (shortCode.isEmpty()) {
            throw new InvalidUrlException("Короткий код не может быть пустым");
        }
        
        ShortUrl url = urlShortenerService.getUrlForEditing(shortCode);
        if (url == null) {
            throw new UrlNotFoundException("Короткая ссылка не найдена: " + shortCode);
        }
        
        if (!url.getUserId().equals(currentUser.getUserId())) {
            throw new UrlNotFoundException("У вас нет прав для редактирования этой ссылки. Эта ссылка принадлежит другому пользователю.");
        }
        
        System.out.println("\nТекущая информация о ссылке:");
        System.out.println("  Код: " + url.getShortCode());
        System.out.println("  URL: " + url.getOriginalUrl());
        System.out.println("  Лимит переходов: " + url.getMaxClicks());
        System.out.println("  Текущее количество переходов: " + url.getAccessCount());
        System.out.println("  Статус: " + urlShortenerService.getLinkStatus(shortCode));
        System.out.println();
        
        System.out.print("Введите новый URL (или нажмите Enter, чтобы оставить без изменений): ");
        String newUrl = scanner.nextLine().trim();
        String newUrlToUse = newUrl.isEmpty() ? null : newUrl;
        
        System.out.print("Введите новый лимит переходов (или нажмите Enter, чтобы оставить без изменений): ");
        String maxClicksInput = scanner.nextLine().trim();
        Integer newMaxClicks = null;
        
        if (!maxClicksInput.isEmpty()) {
            try {
                newMaxClicks = Integer.parseInt(maxClicksInput);
                if (newMaxClicks <= 0) {
                    throw new InvalidUrlException("Лимит должен быть больше 0");
                }
            } catch (NumberFormatException e) {
                throw new InvalidUrlException("Некорректное число. Введите целое положительное число.");
            }
        }
        
        if (newUrlToUse == null && newMaxClicks == null) {
            System.out.println("Ничего не изменено. Не указаны новые значения.");
            return;
        }
        
        urlShortenerService.updateUrl(shortCode, currentUser.getUserId(), newUrlToUse, newMaxClicks);
        
        url = urlShortenerService.getUrlForEditing(shortCode);
        if (url != null) {
            System.out.println("\nОбновленная ссылка:");
            System.out.println("  Код: " + url.getShortCode());
            System.out.println("  URL: " + url.getOriginalUrl());
            System.out.println("  Лимит переходов: " + url.getMaxClicks());
        }
    }

    private static void deleteUrl() throws UrlNotFoundException {
        if (currentUser == null) {
            System.out.println("Ошибка: Вы не авторизованы. Необходимо войти в систему.");
            return;
        }
        
        System.out.print("Введите короткий код для удаления: ");
        String shortCode = scanner.nextLine().trim();
        
        urlShortenerService.deleteUrl(shortCode, currentUser.getUserId());
        System.out.println("Ссылка успешно удалена");
    }
    
    private static void showMyUrls() {
        if (currentUser == null) {
            System.out.println("Ошибка: Вы не авторизованы. Необходимо войти в систему.");
            return;
        }
        
        List<ShortUrl> myUrls = urlShortenerService.getUserLinks(currentUser.getUserId());
        
        if (myUrls.isEmpty()) {
            System.out.println("У вас нет созданных ссылок");
            return;
        }
        
        System.out.println("\n=== Ваши ссылки ===");
        for (ShortUrl url : myUrls) {
            String status = urlShortenerService.getLinkStatus(url.getShortCode());
            System.out.println("Код: " + url.getShortCode());
            System.out.println("URL: " + url.getOriginalUrl());
            System.out.println("Статус: " + status);
            
            String reason = urlShortenerService.getUnavailabilityReason(url.getShortCode());
            if (reason != null && !reason.equals("Ссылка не найдена")) {
                System.out.println(reason);
            }
            System.out.println();
        }
    }
    
    private static void showUserInfo() {
        if (currentUser == null) {
            System.out.println("Вы не авторизованы. Войдите в систему или зарегистрируйтесь.");
            return;
        }
        
        System.out.println("\n=== Информация о пользователе ===");
        System.out.println("Имя пользователя: " + currentUser.getUsername());
        System.out.println("ID пользователя: " + currentUser.getUserId());
        
        List<ShortUrl> userLinks = urlShortenerService.getUserLinks(currentUser.getUserId());
        System.out.println("Количество созданных ссылок: " + userLinks.size());
        
        int totalClicks = userLinks.stream()
                .mapToInt(ShortUrl::getAccessCount)
                .sum();
        System.out.println("Всего переходов по вашим ссылкам: " + totalClicks);
        
        long activeLinks = userLinks.stream()
                .filter(ShortUrl::isActive)
                .count();
        System.out.println("Активных ссылок: " + activeLinks);
        System.out.println("================================");
    }

    private static void saveToCSV() throws IOException {
        System.out.print("Введите имя файла (например, urls.csv): ");
        String filename = scanner.nextLine().trim();
        
        if (filename.isEmpty()) {
            filename = "urls.csv";
        }
        
        urlShortenerService.saveToCSV(filename);
    }

    private static void loadFromCSV() throws IOException {
        System.out.print("Введите имя файла для загрузки: ");
        String filename = scanner.nextLine().trim();
        
        urlShortenerService.loadFromCSV(filename);
    }

    private static int getIntInput(String prompt) {
        System.out.print(prompt);
        while (!scanner.hasNextInt()) {
            System.out.print("Введите число: ");
            scanner.next();
        }
        int value = scanner.nextInt();
        scanner.nextLine(); 
        return value;
    }
}
