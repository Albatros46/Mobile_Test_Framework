package com.servet.mobile.core.config;

import static com.servet.mobile.core.config.TestConfigs.CREDS;
import static com.servet.mobile.core.config.TestConfigs.KEY;
import static com.servet.mobile.core.config.TestConfigs.USER;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class ConfigTest {

    private static Config load(Map<String, String> props, Map<String, String> env) {
        return TestConfigs.load(props, env);
    }

    @Test
    void builtInDefaultsApplyWhenNothingIsSet() {
        Config config = load(Map.of(), Map.of());

        assertThat(config.platform()).isEqualTo(Platform.ANDROID);
        assertThat(config.target()).isEqualTo(Target.LOCAL);
        assertThat(config.profile()).isEqualTo("local");
        assertThat(config.waitSeconds()).isEqualTo(30);
        assertThat(config.parallel()).isEqualTo(2);
        assertThat(config.appiumUrl().toString()).isEqualTo("http://127.0.0.1:4723");
        assertThat(config.app()).isNull();
        assertThat(config.isCloud()).isFalse();
    }

    @Test
    void profileFileBeatsTheBuiltInDefault() {
        Config config = load(Map.of("profile", "sample"), Map.of());

        assertThat(config.waitSeconds()).isEqualTo(11);
        assertThat(config.parallel()).isEqualTo(3);
        assertThat(config.app()).isEqualTo("profile.apk");
        assertThat(config.appiumUrl().getHost()).isEqualTo("profile-host");
    }

    @Test
    void environmentBeatsTheProfileFile() {
        Config config = load(Map.of("profile", "sample"),
                Map.of("WAIT_SECONDS", "22", "BROWSERSTACK_PARALLEL", "4", "APP", "env.apk"));

        assertThat(config.waitSeconds()).isEqualTo(22);
        assertThat(config.parallel()).isEqualTo(4);
        assertThat(config.app()).isEqualTo("env.apk");
    }

    @Test
    void systemPropertyBeatsEnvironmentAndProfile() {
        Config config = load(Map.of("profile", "sample", "wait.seconds", "33", "app", "prop.apk"),
                Map.of("WAIT_SECONDS", "22", "APP", "env.apk"));

        assertThat(config.waitSeconds()).isEqualTo(33);
        assertThat(config.app()).isEqualTo("prop.apk");
        // aynı anahtar için bu özellikler ayarlanmadı: ortam/profil yine de geçerli
        assertThat(config.parallel()).isEqualTo(3);
    }

    @Test
    void dottedKeysMapToUpperCaseUnderscoreEnvironmentNames() {
        Config config = load(Map.of(), Map.of("APP_PACKAGE", "com.env.app", "PLATFORM", "android", "TARGET", "local"));

        assertThat(config.appPackage()).isEqualTo("com.env.app");
    }

    @Test
    void profileNameCanComeFromTheEnvironment() {
        Config config = load(Map.of(), Map.of("PROFILE", "sample"));

        assertThat(config.profile()).isEqualTo("sample");
        assertThat(config.waitSeconds()).isEqualTo(11);
    }

    @Test
    void blankValuesAreIgnoredAndFallThrough() {
        Config config = load(Map.of("wait.seconds", "  ", "profile", "sample"), Map.of("WAIT_SECONDS", ""));

        assertThat(config.waitSeconds()).isEqualTo(11);
    }

    @Test
    void namedProfileThatDoesNotExistFails() {
        assertThatThrownBy(() -> load(Map.of("profile", "nope"), Map.of()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("profiles/nope.properties");
    }

    @Test
    void profileNamesCannotEscapeTheProfilesFolder() {
        assertThatThrownBy(() -> load(Map.of("profile", "../secret"), Map.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("profile");
    }

    @Test
    void requiredKeyMissingFailsFastNamingTheKey() {
        // iOS'ta cihaz keşfi yok: devices zorunlu
        assertThatThrownBy(() -> load(Map.of("platform", "ios"), Map.of()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("'devices'")
                .hasMessageContaining("-Ddevices")
                .hasMessageContaining("DEVICES");
    }

    @Test
    void requiredKeyCanComeFromTheProfile() {
        Config config = load(Map.of("profile", "ios-sample"), Map.of());

        assertThat(config.platform()).isEqualTo(Platform.IOS);
        assertThat(config.devices()).containsExactly("iPhone 15");
    }

    @Test
    void unknownPlatformAndTargetAreRejected() {
        assertThatThrownBy(() -> load(Map.of("platform", "windows"), Map.of()))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("android");
        assertThatThrownBy(() -> load(Map.of("target", "saucelabs"), Map.of()))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("local or browserstack");
    }

    @Test
    void badNumbersAndUrlsNameTheKey() {
        assertThatThrownBy(() -> load(Map.of("wait.seconds", "0"), Map.of()))
                .hasMessageContaining("wait.seconds");
        assertThatThrownBy(() -> load(Map.of("browserstack.parallel", "two"), Map.of()))
                .hasMessageContaining("browserstack.parallel");
        assertThatThrownBy(() -> load(Map.of("appium.url", "ftp://host"), Map.of()))
                .hasMessageContaining("appium.url");
    }

    @Test
    void missingUserNameFailsNamingOnlyThatVariable() {
        assertThatThrownBy(() -> load(Map.of("target", "browserstack"), Map.of(Config.KEY_ENV, KEY)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("BROWSERSTACK_USERNAME")
                .hasMessageNotContaining("BROWSERSTACK_ACCESS_KEY")
                .hasMessageNotContaining(KEY);
    }

    @Test
    void blankAccessKeyFailsNamingTheKeyVariable() {
        assertThatThrownBy(() -> load(Map.of("target", "browserstack"),
                Map.of(Config.USER_ENV, USER, Config.KEY_ENV, "  ")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("BROWSERSTACK_ACCESS_KEY")
                .hasMessageNotContaining(USER);
    }

    @Test
    void credentialsComeOnlyFromTheEnvironment() {
        // -D ve profil ile verilen kimlik bilgisi yok sayılır
        Map<String, String> props = new HashMap<>();
        props.put("target", "browserstack");
        props.put("browserstack.username", "prop-user");
        props.put("browserstack.accesskey", "prop-key");

        assertThatThrownBy(() -> load(props, Map.of())).hasMessageContaining("BROWSERSTACK_USERNAME");
        assertThat(load(props, CREDS).userName()).isEqualTo(USER);
    }

    @Test
    void cloudDefaultsDependOnThePlatform() {
        Config android = TestConfigs.cloud(Map.of());
        Config ios = TestConfigs.cloud(Map.of("platform", "ios"));

        assertThat(android.devices()).hasSize(2).allMatch(d -> d.contains(":"));
        assertThat(android.buildName()).isEqualTo("20260504-090807Z");
        assertThat(ios.devices()).first().asString().startsWith("iPhone");
    }

    @Test
    void malformedCloudDeviceFailsAtLoad() {
        assertThatThrownBy(() -> TestConfigs.cloud(Map.of("devices", "Pixel 8")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("name:osVersion");
    }

    @Test
    void toStringMasksTheCredentials() {
        Config config = TestConfigs.cloud(Map.of());

        assertThat(config.toString()).doesNotContain(USER).doesNotContain(KEY).contains("***");
    }

    @Test
    void parallelismIsCappedAndNeverBelowOne() {
        assertThat(Config.threads(5, 2)).isEqualTo(2);
        assertThat(Config.threads(1, 4)).isEqualTo(1);
        assertThat(Config.threads(0, 2)).isEqualTo(1);
    }
}
