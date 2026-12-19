package com.taphoaxanh.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.awt.Desktop;
import java.net.URI;
import java.util.Locale;

@Component
public class BrowserLauncher {

    private static final Logger log = LoggerFactory.getLogger(BrowserLauncher.class);

    @Value("${app.base-url:}")
    private String baseUrl;

    @Value("${server.port:8080}")
    private int serverPort;

    @Value("${app.browser.auto-open:false}")
    private boolean autoOpen;

    @EventListener(ApplicationReadyEvent.class)
    public void openBrowserOnReady() {
        if (baseUrl == null || baseUrl.isBlank()) {
            return;
        }
        String url = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        if (!url.matches(".*:\\d+$")) {
            url = url + ":" + serverPort;
        }

        log.info("==========================================================");
        log.info("  TAP HOA XANH da san sang tai: {}", url);
        log.info("  Trang Quan tri (Admin):       {}/admin", url);
        log.info("==========================================================");

        if (!autoOpen) {
            return;
        }

        final String targetUrl = url;
        Thread launcherThread = new Thread(() -> launchBrowser(targetUrl), "browser-launcher");
        launcherThread.setDaemon(true);
        launcherThread.start();
    }

    private void launchBrowser(String url) {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(new URI(url));
                return;
            }
        } catch (Exception e) {
            log.debug("Desktop.browse unavailable: {}", e.getMessage());
        }

        try {
            if (os.contains("win")) {
                new ProcessBuilder("rundll32", "url.dll,FileProtocolHandler", url).start();
            } else if (os.contains("mac")) {
                new ProcessBuilder("open", url).start();
            } else if (os.contains("nix") || os.contains("nux")) {
                new ProcessBuilder("xdg-open", url).start();
            }
        } catch (Exception e) {
            log.warn("Auto-open browser failed ({}). Open manually: {}", e.getMessage(), url);
        }
    }
}
