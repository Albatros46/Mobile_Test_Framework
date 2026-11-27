package com.servet.mobile.core.config;

import java.util.Locale;

/** Oturumların koştuğu yer: yerel Appium sunucusu veya BrowserStack App Automate. */
public enum Target {
    LOCAL,
    BROWSERSTACK;

    public static Target parse(String value) {
        String text = value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
        return switch (text) {
            case "local" -> LOCAL;
            case "browserstack" -> BROWSERSTACK;
            default -> throw new IllegalArgumentException("target must be local or browserstack, got: " + value);
        };
    }
}
