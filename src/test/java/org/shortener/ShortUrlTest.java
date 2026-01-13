package org.shortener;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ShortUrlTest {

    private UUID userId;
    private String shortCode;
    private String originalUrl;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        shortCode = "abc123";
        originalUrl = "https://example.com";
    }

    @Test
    void testShortUrl_Creation() {
        int maxClicks = 10;
        ShortUrl shortUrl = new ShortUrl(shortCode, originalUrl, userId, maxClicks, 24);

        assertEquals(shortCode, shortUrl.getShortCode());
        assertEquals(originalUrl, shortUrl.getOriginalUrl());
        assertEquals(userId, shortUrl.getUserId());
        assertEquals(maxClicks, shortUrl.getMaxClicks());
        assertEquals(0, shortUrl.getAccessCount());
    }

    @Test
    void testIncrementAccessCount() {
        ShortUrl shortUrl = new ShortUrl(shortCode, originalUrl, userId, 10, 24);

        assertEquals(0, shortUrl.getAccessCount());
        shortUrl.incrementAccessCount();
        assertEquals(1, shortUrl.getAccessCount());
        shortUrl.incrementAccessCount();
        assertEquals(2, shortUrl.getAccessCount());
    }

    @Test
    void testIsClickLimitExceeded() {
        int maxClicks = 2;
        ShortUrl shortUrl = new ShortUrl(shortCode, originalUrl, userId, maxClicks, 24);

        assertFalse(shortUrl.isClickLimitExceeded());
        shortUrl.incrementAccessCount();
        assertFalse(shortUrl.isClickLimitExceeded());
        shortUrl.incrementAccessCount();
        assertTrue(shortUrl.isClickLimitExceeded());
    }

    @Test
    void testCanBeAccessed() {
        ShortUrl shortUrl = new ShortUrl(shortCode, originalUrl, userId, 2, 24);

        assertTrue(shortUrl.canBeAccessed());
        shortUrl.incrementAccessCount();
        assertTrue(shortUrl.canBeAccessed());
        shortUrl.incrementAccessCount();
        assertFalse(shortUrl.canBeAccessed());
    }

    @Test
    void testSetOriginalUrl() {
        ShortUrl shortUrl = new ShortUrl(shortCode, originalUrl, userId, 10, 24);
        String newUrl = "https://new-example.com";

        shortUrl.setOriginalUrl(newUrl);
        assertEquals(newUrl, shortUrl.getOriginalUrl());
    }

    @Test
    void testSetMaxClicks() {
        ShortUrl shortUrl = new ShortUrl(shortCode, originalUrl, userId, 10, 24);

        shortUrl.setMaxClicks(20);
        assertEquals(20, shortUrl.getMaxClicks());
    }

    @Test
    void testSetMaxClicks_Invalid() {
        ShortUrl shortUrl = new ShortUrl(shortCode, originalUrl, userId, 10, 24);

        assertThrows(IllegalArgumentException.class, () -> {
            shortUrl.setMaxClicks(0);
        });

        assertThrows(IllegalArgumentException.class, () -> {
            shortUrl.setMaxClicks(-1);
        });
    }
}
