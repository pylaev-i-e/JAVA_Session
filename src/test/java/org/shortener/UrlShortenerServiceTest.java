package org.shortener;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.shortener.exceptions.InvalidUrlException;
import org.shortener.exceptions.UrlNotFoundException;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class UrlShortenerServiceTest {

    private UrlShortenerService service;
    private UUID userId1;
    private UUID userId2;

    @BeforeEach
    void setUp() {
        service = new UrlShortenerService();
        userId1 = UUID.randomUUID();
        userId2 = UUID.randomUUID();
    }

    @Test
    void testCreateShortUrl_Success() throws InvalidUrlException {
        String originalUrl = "https://example.com";
        int maxClicks = 10;

        String shortCode = service.createShortUrl(originalUrl, userId1, maxClicks);

        assertNotNull(shortCode);
        assertFalse(shortCode.isEmpty());
    }

    @Test
    void testCreateShortUrl_InvalidUrl() {
        String invalidUrl = "not-a-valid-url";
        int maxClicks = 10;

        assertThrows(InvalidUrlException.class, () -> {
            service.createShortUrl(invalidUrl, userId1, maxClicks);
        });
    }

    @Test
    void testGetOriginalUrl_Success() throws InvalidUrlException, UrlNotFoundException {
        String originalUrl = "https://google.com";
        int maxClicks = 5;
        String shortCode = service.createShortUrl(originalUrl, userId1, maxClicks);

        String retrievedUrl = service.getOriginalUrl(shortCode);

        assertEquals(originalUrl, retrievedUrl);
    }

    @Test
    void testGetOriginalUrl_NotFound() {
        assertThrows(UrlNotFoundException.class, () -> {
            service.getOriginalUrl("nonexistent");
        });
    }

    @Test
    void testClickLimitExceeded() throws InvalidUrlException, UrlNotFoundException {
        String originalUrl = "https://example.com";
        int maxClicks = 2;
        String shortCode = service.createShortUrl(originalUrl, userId1, maxClicks);

        service.getOriginalUrl(shortCode);
        service.getOriginalUrl(shortCode);

        assertThrows(UrlNotFoundException.class, () -> {
            service.getOriginalUrl(shortCode);
        });
    }

    @Test
    void testUpdateUrl_Success() throws InvalidUrlException, UrlNotFoundException {
        String originalUrl = "https://example.com";
        String newUrl = "https://new-example.com";
        int maxClicks = 10;
        String shortCode = service.createShortUrl(originalUrl, userId1, maxClicks);

        service.updateUrl(shortCode, userId1, newUrl, null);

        ShortUrl updatedUrl = service.getUrlForEditing(shortCode);
        assertEquals(newUrl, updatedUrl.getOriginalUrl());
    }

    @Test
    void testDeleteUrl_Success() throws InvalidUrlException, UrlNotFoundException {
        String originalUrl = "https://example.com";
        int maxClicks = 10;
        String shortCode = service.createShortUrl(originalUrl, userId1, maxClicks);

        service.deleteUrl(shortCode, userId1);

        assertThrows(UrlNotFoundException.class, () -> {
            service.getOriginalUrl(shortCode);
        });
    }

    @Test
    void testMultipleUsers_DifferentLinks() throws InvalidUrlException {
        String originalUrl = "https://common-url.com";
        int maxClicks = 10;

        String shortCode1 = service.createShortUrl(originalUrl, userId1, maxClicks);
        String shortCode2 = service.createShortUrl(originalUrl, userId2, maxClicks);

        assertNotEquals(shortCode1, shortCode2);
    }

    @Test
    void testUpdateUrl_MaxClicks() throws InvalidUrlException, UrlNotFoundException {
        String originalUrl = "https://example.com";
        int maxClicks = 5;
        int newMaxClicks = 10;
        String shortCode = service.createShortUrl(originalUrl, userId1, maxClicks);

        service.updateUrl(shortCode, userId1, null, newMaxClicks);

        ShortUrl updatedUrl = service.getUrlForEditing(shortCode);
        assertEquals(newMaxClicks, updatedUrl.getMaxClicks());
    }

    @Test
    void testUniqueShortCodes() throws InvalidUrlException {
        String originalUrl = "https://example.com";
        int maxClicks = 10;

        String shortCode1 = service.createShortUrl(originalUrl, userId1, maxClicks);
        String shortCode2 = service.createShortUrl(originalUrl, userId1, maxClicks);
        String shortCode3 = service.createShortUrl(originalUrl, userId1, maxClicks);

        assertNotEquals(shortCode1, shortCode2);
        assertNotEquals(shortCode2, shortCode3);
        assertNotEquals(shortCode1, shortCode3);
    }
}
