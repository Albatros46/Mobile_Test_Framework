package com.servet.mobile.core.driver;

import static com.servet.mobile.core.config.TestConfigs.KEY;
import static com.servet.mobile.core.config.TestConfigs.USER;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.openqa.selenium.SessionNotCreatedException;

import com.servet.mobile.core.config.CloudDevice;
import com.servet.mobile.core.config.Config;
import com.servet.mobile.core.config.TestConfigs;
import com.servet.mobile.core.device.DeviceSlot;

import io.appium.java_client.android.options.UiAutomator2Options;
import io.appium.java_client.ios.options.XCUITestOptions;

@Tag("unit")
class DriverFactoryTest {

    private static final String DEVICE = "Google Pixel 8:14.0";
    private static final AppSpec SPEC = AppSpec.android("apps/demo.apk", "com.example.demo", ".Splash", "*.Main")
            .withIos("apps/Demo.app", "com.example.demo.ios");

    private final Config cloud = TestConfigs.cloud(Map.of());

    @Test
    void sessionFailureRedactsSecretsAndKeepsOneLine() {
        String raw = "Could not start a new session. Response code 401. Message: bad key " + KEY + " for " + USER
                + "\nBuild info: ...\nCapabilities {bstack:options={accessKey=" + KEY + ", userName=" + USER + "}}";

        IllegalStateException failure = DriverFactory.sessionFailure(DEVICE, new SessionNotCreatedException(raw), cloud);

        assertThat(failure.getMessage())
                .doesNotContain(USER).doesNotContain(KEY).contains("***")
                .contains(DEVICE).contains("SessionNotCreatedException")
                .doesNotContain("\n").doesNotContain("\r").doesNotContain("Capabilities");
        assertThat(failure.getCause()).isNull();
    }

    @Test
    void nullMessageEndsWithTheClassName() {
        IllegalStateException failure = DriverFactory.sessionFailure(DEVICE, new IllegalStateException((String) null),
                cloud);

        assertThat(failure.getMessage()).endsWith("IllegalStateException").doesNotContain(": null");
        assertThat(failure.getCause()).isNull();
    }

    @Test
    void androidOptionsCarryTheSlotPortAndTheSpec(@TempDir Path dir) throws IOException {
        Path apk = Files.write(dir.resolve("demo.apk"), new byte[] {1});
        Config config = TestConfigs.local(Map.of("app", apk.toString()));

        UiAutomator2Options options = DriverFactory.androidOptions(config, SPEC, DeviceSlot.android("emulator-5554", 8201));

        assertThat(options.getCapability("appium:udid")).isEqualTo("emulator-5554");
        assertThat(options.getCapability("appium:systemPort")).isEqualTo(8201);
        assertThat(options.getCapability("appium:app")).isEqualTo(apk.toString());
        assertThat(options.getCapability("appium:appPackage")).isEqualTo("com.example.demo");
        assertThat(options.getCapability("appium:appActivity")).isEqualTo(".Splash");
        assertThat(options.getCapability("appium:appWaitActivity")).isEqualTo("*.Main");
        assertThat(options.getCapability("appium:ensureWebviewsHavePages")).isEqualTo(true);
    }

    @Test
    void appPackageConfigOverridesTheSpec(@TempDir Path dir) throws IOException {
        Path apk = Files.write(dir.resolve("demo.apk"), new byte[] {1});
        Config config = TestConfigs.local(Map.of("app", apk.toString(), "app.package", "com.example.override"));

        UiAutomator2Options options = DriverFactory.androidOptions(config, SPEC, DeviceSlot.android("a", 8200));

        assertThat(options.getCapability("appium:appPackage")).isEqualTo("com.example.override");
    }

    @Test
    void iosOptionsCarryTheWdaPortAndRetries(@TempDir Path dir) throws IOException {
        Path app = Files.createDirectories(dir.resolve("Demo.app"));
        Config config = TestConfigs.local(Map.of("platform", "ios", "devices", "iPhone 15", "app", app.toString()));

        XCUITestOptions options = DriverFactory.iosOptions(config, SPEC, DeviceSlot.ios("iPhone 15", 8101));

        assertThat(options.getCapability("appium:wdaLocalPort")).isEqualTo(8101);
        assertThat(options.getCapability("appium:wdaStartupRetries")).isEqualTo(2);
        assertThat(options.getCapability("appium:wdaStartupRetryInterval")).isEqualTo(20000L);
        assertThat(options.getCapability("appium:deviceName")).isEqualTo("iPhone 15");
        assertThat(options.getCapability("appium:udid")).isNull();
        assertThat(options.getCapability("appium:bundleId")).isEqualTo("com.example.demo.ios");
    }

    @Test
    void iosUdidIsUsedAsUdidNotAsDeviceName(@TempDir Path dir) throws IOException {
        Path app = Files.createDirectories(dir.resolve("Demo.app"));
        String udid = "A1B2C3D4-0123-4567-89AB-CDEF01234567";
        Config config = TestConfigs.local(Map.of("platform", "ios", "devices", udid, "app", app.toString()));

        XCUITestOptions options = DriverFactory.iosOptions(config, SPEC, DeviceSlot.ios(udid, 8100));

        assertThat(options.getCapability("appium:udid")).isEqualTo(udid);
        assertThat(options.getCapability("appium:deviceName")).isNull();
    }

    @Test
    void missingAppFileAndBsUrlOnLocalFailClearly(@TempDir Path dir) {
        Config missing = TestConfigs.local(Map.of("app", dir.resolve("none.apk").toString()));
        Config bs = TestConfigs.local(Map.of("app", "bs://abc"));

        assertThatThrownBy(() -> DriverFactory.androidOptions(missing, SPEC, DeviceSlot.android("a", 8200)))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("none.apk");
        assertThatThrownBy(() -> DriverFactory.androidOptions(bs, SPEC, DeviceSlot.android("a", 8200)))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("bs://");
    }

    @Test
    void anAppWithoutAnIosBuildFailsForIos() {
        AppSpec androidOnly = AppSpec.android("apps/x.apk", "com.example.x", ".A", null);
        Config config = TestConfigs.local(Map.of("platform", "ios", "devices", "iPhone 15"));

        assertThatThrownBy(() -> DriverFactory.iosOptions(config, androidOnly, DeviceSlot.ios("iPhone 15", 8100)))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("no ios build");
    }

    @Test
    void cloudCapabilitiesUseTheBsUrlFromTheSpecOrTheOverride() {
        AppSpec cloudSpec = AppSpec.android("bs://spec-app", "com.example.demo", ".Splash", null);
        CloudDevice device = CloudDevice.parse(DEVICE);

        Map<String, Object> fromSpec = DriverFactory.cloudCapabilities(cloud, cloudSpec, device, "scenario");
        Config overridden = TestConfigs.cloud(Map.of("app", "bs://override-app"));
        Map<String, Object> fromOverride = DriverFactory.cloudCapabilities(overridden, cloudSpec, device, "scenario");

        assertThat(fromSpec).containsEntry("appium:app", "bs://spec-app");
        assertThat(fromOverride).containsEntry("appium:app", "bs://override-app");
    }

    @Test
    void appSpecValidatesItsAndroidFields() {
        assertThatThrownBy(() -> AppSpec.android("apps/x.apk", " ", ".A", null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> AppSpec.android("apps/x.apk", "com.example.x", null, null))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
