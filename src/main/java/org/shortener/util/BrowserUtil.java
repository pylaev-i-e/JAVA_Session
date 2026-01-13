package org.shortener.util;

import java.awt.Desktop;
import java.net.URI;

public class BrowserUtil {
    public static boolean openInBrowser(String url) {
        try {
            if (!Desktop.isDesktopSupported()) {
                System.out.println("Ошибка: Desktop API не поддерживается на этой платформе");
                return false;
            }
            
            Desktop desktop = Desktop.getDesktop();
            
            if (!desktop.isSupported(Desktop.Action.BROWSE)) {
                System.out.println("Ошибка: Открытие браузера не поддерживается");
                return false;
            }
            
            desktop.browse(new URI(url));
            return true;
            
        } catch (Exception e) {
            System.out.println("Ошибка при открытии браузера: " + e.getMessage());
            System.out.println("URL: " + url);
            return false;
        }
    }
}
