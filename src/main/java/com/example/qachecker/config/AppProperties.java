package com.example.qachecker.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Настройки приложения: каталог артефактов, параметры браузера и сканирования.
 */
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private String artifactsDir = "artifacts";
    private final Browser browser = new Browser();
    private final Scan scan = new Scan();

    public String getArtifactsDir() {
        return artifactsDir;
    }

    public void setArtifactsDir(String artifactsDir) {
        this.artifactsDir = artifactsDir;
    }

    public Browser getBrowser() {
        return browser;
    }

    public Scan getScan() {
        return scan;
    }

    public static class Browser {
        private boolean headless = true;
        private int viewportWidth = 1280;
        private int viewportHeight = 800;
        private int mobileViewportWidth = 390;
        private int mobileViewportHeight = 844;

        public boolean isHeadless() {
            return headless;
        }

        public void setHeadless(boolean headless) {
            this.headless = headless;
        }

        public int getViewportWidth() {
            return viewportWidth;
        }

        public void setViewportWidth(int viewportWidth) {
            this.viewportWidth = viewportWidth;
        }

        public int getViewportHeight() {
            return viewportHeight;
        }

        public void setViewportHeight(int viewportHeight) {
            this.viewportHeight = viewportHeight;
        }

        public int getMobileViewportWidth() {
            return mobileViewportWidth;
        }

        public void setMobileViewportWidth(int mobileViewportWidth) {
            this.mobileViewportWidth = mobileViewportWidth;
        }

        public int getMobileViewportHeight() {
            return mobileViewportHeight;
        }

        public void setMobileViewportHeight(int mobileViewportHeight) {
            this.mobileViewportHeight = mobileViewportHeight;
        }
    }

    public static class Scan {
        private int navigationTimeoutMs = 30000;
        private int settleTimeoutMs = 5000;
        private int maxLinksToCheck = 100;
        private boolean allowPrivateLinkChecks = false;

        public int getNavigationTimeoutMs() {
            return navigationTimeoutMs;
        }

        public void setNavigationTimeoutMs(int navigationTimeoutMs) {
            this.navigationTimeoutMs = navigationTimeoutMs;
        }

        public int getSettleTimeoutMs() {
            return settleTimeoutMs;
        }

        public void setSettleTimeoutMs(int settleTimeoutMs) {
            this.settleTimeoutMs = settleTimeoutMs;
        }

        public int getMaxLinksToCheck() {
            return maxLinksToCheck;
        }

        public void setMaxLinksToCheck(int maxLinksToCheck) {
            this.maxLinksToCheck = maxLinksToCheck;
        }

        public boolean isAllowPrivateLinkChecks() {
            return allowPrivateLinkChecks;
        }

        public void setAllowPrivateLinkChecks(boolean allowPrivateLinkChecks) {
            this.allowPrivateLinkChecks = allowPrivateLinkChecks;
        }
    }
}