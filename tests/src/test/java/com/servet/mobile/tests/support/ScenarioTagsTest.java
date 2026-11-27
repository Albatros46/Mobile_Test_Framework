package com.servet.mobile.tests.support;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.servet.mobile.core.config.Config;
import com.servet.mobile.core.driver.AppSpec;

@Tag("unit")
class ScenarioTagsTest {

    private static Config config(Map<String, String> props, Map<String, String> env) {
        return Config.load(props::get, env::get, ScenarioTagsTest.class.getClassLoader(),
                ZonedDateTime.of(2026, 1, 1, 0, 0, 0, 0, ZoneOffset.UTC));
    }

    private static Config android() {
        return config(Map.of("platform", "android"), Map.of());
    }

    private static Config ios() {
        return config(Map.of("platform", "ios", "devices", "iPhone 15"), Map.of());
    }

    private static Config cloud() {
        // sahte değerler: yalnızca Config bulut hedefini kabul etsin diye
        return config(Map.of("platform", "android", "target", "browserstack"),
                Map.of("BROWSERSTACK_USERNAME", "fixture-user", "BROWSERSTACK_ACCESS_KEY", "fixture-key"));
    }

    @Test
    void androidOnlyScenarioRunsOnAndroidAndSkipsOnIos() {
        List<String> tags = List.of("@android", "@smoke");

        assertThat(ScenarioTags.skipReason(tags, android())).isEmpty();
        assertThat(ScenarioTags.skipReason(tags, ios())).isPresent();
    }

    @Test
    void iosOnlyScenarioSkipsOnAndroid() {
        List<String> tags = List.of("@ios", "@known-bug");

        assertThat(ScenarioTags.skipReason(tags, ios())).isEmpty();
        assertThat(ScenarioTags.skipReason(tags, android())).isPresent();
    }

    @Test
    void scenarioWithBothPlatformTagsRunsOnEither() {
        List<String> tags = List.of("@android", "@ios");

        assertThat(ScenarioTags.skipReason(tags, android())).isEmpty();
        assertThat(ScenarioTags.skipReason(tags, ios())).isEmpty();
    }

    @Test
    void untaggedScenarioRunsEverywhere() {
        assertThat(ScenarioTags.skipReason(List.of("@smoke"), android())).isEmpty();
        assertThat(ScenarioTags.skipReason(List.of("@smoke"), ios())).isEmpty();
    }

    @Test
    void hybridDeeplinkAndWikipediaScenariosSkipOnIosEvenWithoutAPlatformTag() {
        for (String tag : List.of("@hybrid", "@deeplink", "@wikipedia")) {
            assertThat(ScenarioTags.skipReason(List.of(tag), ios())).as(tag).isPresent();
            assertThat(ScenarioTags.skipReason(List.of(tag), android())).as(tag).isEmpty();
        }
    }

    @Test
    void cloudScenarioNeedsTheBrowserstackTarget() {
        List<String> tags = List.of("@cloud", "@android");

        assertThat(ScenarioTags.skipReason(tags, android())).isPresent();
        assertThat(ScenarioTags.skipReason(tags, cloud())).isEmpty();
    }

    @Test
    void wikipediaTagSelectsTheWikipediaApp() {
        AppSpec wikipedia = ScenarioTags.appFor(List.of("@android", "@wikipedia"));
        AppSpec demo = ScenarioTags.appFor(List.of("@android", "@smoke"));

        assertThat(wikipedia.androidPackage()).isEqualTo("org.wikipedia");
        assertThat(demo.androidPackage()).isEqualTo("com.saucelabs.mydemoapp.android");
    }
}
