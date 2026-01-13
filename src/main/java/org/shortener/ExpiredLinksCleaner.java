package org.shortener;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class ExpiredLinksCleaner {
    private final UrlShortenerService urlShortenerService;
    private final ScheduledExecutorService scheduler;
    private final Config config;

    public ExpiredLinksCleaner(UrlShortenerService urlShortenerService) {
        this.urlShortenerService = urlShortenerService;
        this.scheduler = Executors.newScheduledThreadPool(1);
        this.config = Config.getInstance();
    }

    public int cleanupOnce() {
        try {
            int deletedCount = urlShortenerService.deleteExpiredLinks();
            if (deletedCount > 0) {
                System.out.println("Начальная очистка. Удалено просроченных ссылок: " + deletedCount);
            }
            return deletedCount;
        } catch (Exception e) {
            System.err.println("Ошибка при начальной очистке просроченных ссылок: " + e.getMessage());
            return 0;
        }
    }

    public void start() {
        scheduler.scheduleAtFixedRate(
            () -> {
                try {
                    int deletedCount = urlShortenerService.deleteExpiredLinks();
                    if (deletedCount > 0) {
                        System.out.println("\nАвтоматическая очистка. Удалено просроченных ссылок: " + deletedCount);
                    }
                } catch (Exception e) {
                    System.err.println("Ошибка при очистке просроченных ссылок: " + e.getMessage());
                }
            },
            config.getCleanupIntervalMinutes(),
            config.getCleanupIntervalMinutes(),
            TimeUnit.MINUTES
        );
    }

    public void stop() {
        scheduler.shutdown();
    }
}
