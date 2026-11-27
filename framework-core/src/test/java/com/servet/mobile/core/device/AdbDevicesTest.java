package com.servet.mobile.core.device;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

@Tag("unit")
class AdbDevicesTest {

    @Test
    void headerAndBlankLinesAreDropped() {
        assertThat(AdbDevices.parse("List of devices attached\nemulator-5554\tdevice\n\n"))
                .containsExactly("emulator-5554");
    }

    @Test
    void offlineAndUnauthorizedDevicesAreDropped() {
        String output = """
                List of devices attached
                emulator-5556\toffline
                R58M1234ABC\tunauthorized
                emulator-5554\tdevice
                """;

        assertThat(AdbDevices.parse(output)).containsExactly("emulator-5554");
    }

    @Test
    void emulatorAndUsbSerialsAreBothKept() {
        String output = "List of devices attached\r\nemulator-5554\tdevice\r\nR58M1234ABC\tdevice\r\n";

        assertThat(AdbDevices.parse(output)).containsExactly("emulator-5554", "R58M1234ABC");
    }

    @Test
    void daemonStartupLinesAreIgnored() {
        String output = "* daemon not running; starting now at tcp:5037\n* daemon started successfully\n"
                + "List of devices attached\nemulator-5554\tdevice\n";

        assertThat(AdbDevices.parse(output)).containsExactly("emulator-5554");
    }

    @Test
    void longFormatKeepsOnlyTheSerial() {
        String output = "List of devices attached\nR58M1234ABC device usb:1-1 product:x model:Pixel_6 transport_id:1\n";

        assertThat(AdbDevices.parse(output)).containsExactly("R58M1234ABC");
    }

    @Test
    void emptyOrNullOutputGivesNoDevices() {
        assertThat(AdbDevices.parse("")).isEmpty();
        assertThat(AdbDevices.parse(null)).isEmpty();
    }

    @Test
    void systemPropertyOverridesEverythingElse(@TempDir Path sdk) throws IOException {
        createAdb(sdk, "adb");
        Map<String, String> props = Map.of("adb", "/opt/android/platform-tools/adb", "os.name", "Linux");
        Map<String, String> env = Map.of("ANDROID_HOME", sdk.toString());

        assertThat(AdbDevices.adbExecutable(props::get, env::get)).isEqualTo("/opt/android/platform-tools/adb");
    }

    @Test
    void androidHomeBeatsAndroidSdkRootAndPathLookup(@TempDir Path home, @TempDir Path root) throws IOException {
        Path adbInHome = createAdb(home, "adb");
        createAdb(root, "adb");
        Map<String, String> props = Map.of("os.name", "Linux");
        Map<String, String> env = Map.of("ANDROID_HOME", home.toString(), "ANDROID_SDK_ROOT", root.toString());

        assertThat(AdbDevices.adbExecutable(props::get, env::get)).isEqualTo(adbInHome.toString());
    }

    @Test
    void sdkRootIsUsedWhenAndroidHomeHasNoAdb(@TempDir Path home, @TempDir Path root) throws IOException {
        Path adbInRoot = createAdb(root, "adb.exe");
        Map<String, String> props = Map.of("os.name", "Windows 11");
        Map<String, String> env = Map.of("ANDROID_HOME", home.toString(), "ANDROID_SDK_ROOT", root.toString());

        assertThat(AdbDevices.adbExecutable(props::get, env::get)).isEqualTo(adbInRoot.toString());
    }

    @Test
    void fallsBackToAdbOnThePath() {
        Map<String, String> props = Map.of("os.name", "Linux");

        assertThat(AdbDevices.adbExecutable(props::get, Map.<String, String>of()::get)).isEqualTo("adb");
    }

    private static Path createAdb(Path sdk, String name) throws IOException {
        Path tools = Files.createDirectories(sdk.resolve("platform-tools"));
        return Files.writeString(tools.resolve(name), "");
    }
}
