package com.servet.mobile.core.security;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

import com.servet.mobile.core.config.Config;

/** Günlük, rapor ve istisna metninden BrowserStack kimlik bilgilerini ayıklar. */
public final class Secrets {

    private static final String MASK = "***";

    private Secrets() {
    }

    /** Kimlik bilgilerini siler ve ilk satırdan sonrasını atar: sunucu hata metni capabilities dökebilir. */
    public static String strip(String text, Config config) {
        return firstLine(redact(text, config));
    }

    /** Yalnızca gizleri siler, satırlara dokunmaz; sayfa kaynağı gibi çok satırlı metin için. */
    public static String redact(String text, Config config) {
        return redact(text, config == null ? null : config.userName(), config == null ? null : config.accessKey());
    }

    /** Boş giz metni delmesin diye atlanır; URL-kodlu biçim de silinir. */
    public static String redact(String text, String... secrets) {
        String cleaned = text == null ? "" : text;
        if (secrets == null) {
            return cleaned;
        }
        for (String secret : secrets) {
            if (secret != null && !secret.isBlank()) {
                cleaned = cleaned.replace(secret, MASK);
                String encoded = URLEncoder.encode(secret, StandardCharsets.UTF_8);
                if (!encoded.equals(secret)) {
                    cleaned = cleaned.replace(encoded, MASK);
                }
            }
        }
        return cleaned;
    }

    private static String firstLine(String text) {
        int newline = text.indexOf('\n');
        int carriage = text.indexOf('\r');
        int cut = newline < 0 ? carriage : (carriage < 0 ? newline : Math.min(newline, carriage));
        return cut < 0 ? text : text.substring(0, cut);
    }
}
