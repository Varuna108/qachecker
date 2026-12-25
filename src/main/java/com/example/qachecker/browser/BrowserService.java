package com.example.qachecker.browser;

import com.example.qachecker.config.AppProperties;
import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserType.LaunchOptions;
import com.microsoft.playwright.Playwright;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Единственный владелец процесса Playwright/Chromium.
 * Все вызовы Playwright выполняются из воркер-потока (scan/run worker),
 * но создание и закрытие синхронизированы.
 * Если процесс Chromium упал (isConnected() == false), браузер
 * пересоздаётся при следующем обращении.
 */
@Component
public class BrowserService {

    private static final Logger log = LoggerFactory.getLogger(BrowserService.class);

    private final AppProperties props;
    private Playwright playwright;
    private Browser browser;

    public BrowserService(AppProperties props) {
        this.props = props;
    }

    public synchronized Browser browser() {
        if (browser != null && !browser.isConnected()) {
            log.warn("Процесс Chromium не отвечает — пересоздаём браузер");
            closeQuietly();
        }
        if (browser == null) {
            log.info("Запуск Chromium (headless={})", props.getBrowser().isHeadless());
            playwright = Playwright.create();
            browser = playwright.chromium().launch(new LaunchOptions()
                    .setHeadless(props.getBrowser().isHeadless()));
        }
        return browser;
    }

    @PreDestroy
    public void close() {
        closeQuietly();
    }

    private void closeQuietly() {
        try {
            if (browser != null) {
                browser.close();
            }
        } catch (Exception ignored) {
            // процесс мог уже умер — не роняем shutdown
        }
        try {
            if (playwright != null) {
                playwright.close();
            }
        } catch (Exception ignored) {
            // процесс мог уже умер — не роняем shutdown
        }
        browser = null;
        playwright = null;
    }
}