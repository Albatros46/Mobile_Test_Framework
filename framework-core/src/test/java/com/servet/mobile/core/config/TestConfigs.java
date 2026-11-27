package com.servet.mobile.core.config;

import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.Map;

/** Testler için Config kurucu: gerçek sistem özelliklerine ve ortama hiç dokunmaz. */
public final class TestConfigs {

    public static final ZonedDateTime NOW = ZonedDateTime.of(2026, 5, 4, 9, 8, 7, 0, ZoneOffset.UTC);
    public static final String USER = "fixture-user";
    public static final String KEY = "fixture-key-123";
    public static final Map<String, String> CREDS = Map.of(Config.USER_ENV, USER, Config.KEY_ENV, KEY);

    private TestConfigs() {
    }

    public static Config load(Map<String, String> props, Map<String, String> env) {
        return Config.load(props::get, env::get, TestConfigs.class.getClassLoader(), NOW);
    }

    public static Config local(Map<String, String> props) {
        return load(props, Map.of());
    }

    public static Config cloud(Map<String, String> props) {
        Map<String, String> all = new java.util.HashMap<>(props);
        all.put("target", "browserstack");
        return load(all, CREDS);
    }
}
