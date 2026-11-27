package com.servet.mobile.core.cloud;

import static com.servet.mobile.core.config.TestConfigs.KEY;
import static com.servet.mobile.core.config.TestConfigs.USER;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.servet.mobile.core.config.CloudDevice;
import com.servet.mobile.core.config.Config;
import com.servet.mobile.core.config.TestConfigs;

@Tag("unit")
class CloudCapabilitiesTest {

    private static final CloudDevice DEVICE = new CloudDevice("Google Pixel 8", "14.0");

    @Test
    void androidCapabilitiesUseUiAutomator2AndTheBsUrl() {
        Config config = TestConfigs.cloud(Map.of());

        Map<String, Object> caps = CloudCapabilities.build(config, DEVICE, "bs://abc", "Login works");

        assertThat(caps).containsEntry("platformName", "Android")
                .containsEntry("appium:automationName", "UiAutomator2")
                .containsEntry("appium:app", "bs://abc");
        @SuppressWarnings("unchecked")
        Map<String, Object> options = (Map<String, Object>) caps.get("bstack:options");
        assertThat(options).containsEntry("deviceName", "Google Pixel 8").containsEntry("osVersion", "14.0")
                .containsEntry("sessionName", "Login works").containsEntry("projectName", "mobile-test-framework");
    }

    @Test
    void iosCapabilitiesUseXcuitest() {
        Config config = TestConfigs.cloud(Map.of("platform", "ios"));

        Map<String, Object> caps = CloudCapabilities.build(config, new CloudDevice("iPhone 15", "17"), "bs://x", "s");

        assertThat(caps).containsEntry("platformName", "iOS").containsEntry("appium:automationName", "XCUITest");
    }

    @Test
    void maskedCopyHidesCredentialsAndLeavesTheOriginalAlone() {
        Config config = TestConfigs.cloud(Map.of());
        Map<String, Object> caps = CloudCapabilities.build(config, DEVICE, "bs://abc", "s");

        Map<String, Object> masked = CloudCapabilities.masked(caps);

        assertThat(masked.toString()).doesNotContain(USER).doesNotContain(KEY).contains("***");
        assertThat(caps.toString()).contains(KEY);
    }
}
