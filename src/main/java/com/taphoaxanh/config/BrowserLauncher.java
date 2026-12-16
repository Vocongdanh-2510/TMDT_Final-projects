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

    @Value("${server.port:8080}")
    private int serverPort;

    @Value("${app.browser.auto-open:true}")
    private boolean autoOpen;

    @EventListener(ApplicationReadyEvent.class)
    public void openBrowserOnReady() {
        String url = "http://localhost:" + serverPort;
        log.info("==========================================================");
        log.info("  TAP HOA XANH da san sang tai: {}", url);
        log.info("  Trang Quan tri (Admin):       {}/admin (admin / 123456)", url);
        log.info("  H2 Database Console:          {}/h2-console", url);
        log.info("==========================================================");

        if (!autoOpen) {
            return;
        }

        // Chay tren luong rieng de khong chan luong khoi dong Spring Boot
        Thread launcherThread = new Thread(() -> launchBrowser(url), "browser-launcher");
        launcherThread.setDaemon(true);
        launcherThread.start();
    }

    private void launchBrowser(String url) {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(new URI(url));
                log.info("Da tu dong mo trinh duyet mac dinh: {}", url);
                return;
            }
        } catch (Exception e) {
            log.debug("Desktop.browse khong kha dung, chuyen sang lenh he dieu hanh: {}", e.getMessage());
        }

        try {
            if (os.contains("win")) {
                new ProcessBuilder("rundll32", "url.dll,FileProtocolHandler", url).start();
            } else if (os.contains("mac")) {
                new ProcessBuilder("open", url).start();
            } else if (os.contains("nix") || os.contains("nux")) {
                new ProcessBuilder("xdg-open", url).start();
            }
            log.info("Da gui lenh mo trinh duyet he dieu hanh: {}", url);
        } catch (Exception e) {
            log.warn("Khong the tu dong mo trinh duyet ({}). Vui long mo thu cong: {}", e.getMessage(), url);
        }
    }
}
