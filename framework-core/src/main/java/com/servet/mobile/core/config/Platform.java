package com.servet.mobile.core.config;

import java.util.Arrays;
import java.util.Locale;

/** Testin koştuğu mobil platform. */
public enum Platform {
    ANDROID,
    IOS;

    /** Büyük/küçük harfe bakmaz; bilinmeyen değer hatadır. */
    public static Platform parse(String value) {
        if (value != null) {
            for (Platform platform : values()) {
                if (platform.name().equalsIgnoreCase(value.trim())) {
                    return platform;
                }
            }
        }
        throw new IllegalArgumentException("platform must be one of "
                + Arrays.stream(values()).map(Platform::lower).toList() + ", got: " + value);
    }

    public String lower() {
        return name().toLowerCase(Locale.ROOT);
    }
}
