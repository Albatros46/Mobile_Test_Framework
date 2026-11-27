package com.servet.mobile.core.driver;

import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;
import java.util.regex.Pattern;

import org.openqa.selenium.MutableCapabilities;

import com.servet.mobile.core.cloud.AppUploader;
import com.servet.mobile.core.cloud.CloudCapabilities;
import com.servet.mobile.core.config.CloudDevice;
import com.servet.mobile.core.config.Config;
import com.servet.mobile.core.config.Platform;
import com.servet.mobile.core.device.DeviceSlot;
import com.servet.mobile.core.security.Secrets;

import io.appium.java_client.AppiumDriver;
import io.appium.java_client.android.AndroidDriver;
import io.appium.java_client.android.options.UiAutomator2Options;
import io.appium.java_client.ios.IOSDriver;
import io.appium.java_client.ios.options.XCUITestOptions;

/**
 * Platform x hedef matrisi: yerel Android (UiAutomator2), yerel iOS (XCUITest) ve BrowserStack.
 * Hangi uygulamanın açılacağını çekirdek bilmez; AppSpec'i uygulama modülü verir.
 */
public final class DriverFactory {

    static final URI HUB_URL = URI.create("https://hub.browserstack.com/wd/hub");
    private static final Duration NEW_COMMAND_TIMEOUT = Duration.ofSeconds(120);
    private static final Pattern IOS_UDID = Pattern.compile(
            "[0-9A-Fa-f]{8}-[0-9A-Fa-f]{16}|[0-9A-Fa-f]{8}-([0-9A-Fa-f]{4}-){3}[0-9A-Fa-f]{12}");

    private DriverFactory() {
    }

    public static AppiumDriver create(AppSpec spec, DeviceSlot slot, String scenarioName) {
        return create(Config.current(), spec, slot, scenarioName);
    }

    public static AppiumDriver create(Config config, AppSpec spec, DeviceSlot slot, String scenarioName) {
        if (config.isCloud()) {
            return createCloud(config, spec, slot, scenarioName);
        }
        URL server = serverUrl(config);
        return switch (config.platform()) {
            case ANDROID -> new AndroidDriver(server, androidOptions(config, spec, slot));
            case IOS -> new IOSDriver(server, iosOptions(config, spec, slot));
        };
    }

    private static AppiumDriver createCloud(Config config, AppSpec spec, DeviceSlot slot, String scenarioName) {
        CloudDevice device = CloudDevice.parse(slot.udid());
        try {
            Map<String, Object> caps = cloudCapabilities(config, spec, device, scenarioName);
            URL hub = HUB_URL.toURL();
            MutableCapabilities capabilities = new MutableCapabilities(caps);
            return config.platform() == Platform.ANDROID ? new AndroidDriver(hub, capabilities)
                    : new IOSDriver(hub, capabilities);
        } catch (MalformedURLException e) {
            throw new IllegalStateException("Bad BrowserStack hub url");
        } catch (RuntimeException e) {
            throw sessionFailure(device.label(), e, config);
        }
    }

    /** Uygulama bs:// değilse JVM başına bir kez yüklenir. */
    static Map<String, Object> cloudCapabilities(Config config, AppSpec spec, CloudDevice device,
            String scenarioName) {
        String appUrl = AppUploader.appUrl(config, appValue(config, spec));
        return CloudCapabilities.build(config, device, appUrl, scenarioName);
    }

    /**
     * Neden zinciri sunucu metnini surefire'a taşır ve ilk satırdan sonrası capabilities dökebilir;
     * bu yüzden zincirsiz, kimlik bilgisi silinmiş, yalnızca sınıf adı ve ilk satır.
     */
    static IllegalStateException sessionFailure(String deviceLabel, Exception error, Config config) {
        String detail = Secrets.strip(error.getMessage(), config);
        String message = "BrowserStack session failed on " + deviceLabel + ": " + error.getClass().getSimpleName();
        if (!detail.isBlank()) {
            message = message + ": " + detail;
        }
        return new IllegalStateException(message);
    }

    static UiAutomator2Options androidOptions(Config config, AppSpec spec, DeviceSlot slot) {
        Path app = localApp(config, spec);
        String packageName = config.appPackage() != null ? config.appPackage() : spec.androidPackage();
        UiAutomator2Options options = new UiAutomator2Options()
                .setUdid(slot.udid())
                // her paralel oturumun ana makinede kendi UiAutomator2 sunucu portu olmalı
                .setSystemPort(slot.systemPort())
                .setApp(app.toString())
                .setAppPackage(packageName)
                .setAppActivity(spec.androidActivity())
                .setNoReset(false)
                .setAutoGrantPermissions(true)
                .setNewCommandTimeout(NEW_COMMAND_TIMEOUT)
                .setUiautomator2ServerInstallTimeout(Duration.ofMinutes(3))
                .setAdbExecTimeout(Duration.ofMinutes(1))
                // sayfasız WebView bağlamlarını gizler: bağlam adının arkasında hep bir sayfa vardır
                .amend("appium:ensureWebviewsHavePages", true)
                // web bağlamında ekran görüntüsü yalnızca sayfadan değil cihaz ekranından gelir
                .amend("appium:nativeWebScreenshot", true);
        if (spec.androidWaitActivity() != null && !spec.androidWaitActivity().isBlank()) {
            options.setAppWaitActivity(spec.androidWaitActivity());
        }
        if (config.platformVersion() != null) {
            options.setPlatformVersion(config.platformVersion());
        }
        return options;
    }

    static XCUITestOptions iosOptions(Config config, AppSpec spec, DeviceSlot slot) {
        Path app = localApp(config, spec);
        XCUITestOptions options = new XCUITestOptions()
                .setApp(app.toString())
                .setWdaLocalPort(slot.wdaLocalPort())
                .setWdaLaunchTimeout(Duration.ofMinutes(3))
                // WebDriverAgent bazen ilk denemede açılmaz; sürücü kendisi yeniden dener
                .setWdaStartupRetries(2)
                .setWdaStartupRetryInterval(Duration.ofSeconds(20))
                .setNoReset(false)
                .setNewCommandTimeout(NEW_COMMAND_TIMEOUT);
        // UDID verilmişse onunla, yoksa simülatör adıyla seçilir
        if (IOS_UDID.matcher(slot.udid()).matches()) {
            options.setUdid(slot.udid());
        } else {
            options.setDeviceName(slot.udid());
        }
        if (spec.iosBundleId() != null && !spec.iosBundleId().isBlank()) {
            options.setBundleId(spec.iosBundleId());
        }
        if (config.platformVersion() != null) {
            options.setPlatformVersion(config.platformVersion());
        }
        return options;
    }

    /** -Dapp yapılandırması uygulama modülünün varsayılanını geçersiz kılar. */
    private static String appValue(Config config, AppSpec spec) {
        return config.app() != null ? config.app() : spec.appFor(config.platform());
    }

    private static Path localApp(Config config, AppSpec spec) {
        String value = appValue(config, spec);
        if (value.startsWith("bs://")) {
            throw new IllegalStateException("a bs:// app only works with target=browserstack");
        }
        Path app = Path.of(value).toAbsolutePath();
        if (!Files.exists(app)) {
            throw new IllegalStateException(app + " is missing: download the app or pass -Dapp=<path>");
        }
        return app;
    }

    private static URL serverUrl(Config config) {
        try {
            return config.appiumUrl().toURL();
        } catch (MalformedURLException e) {
            throw new IllegalArgumentException("appium.url is not a URL: " + config.appiumUrl(), e);
        }
    }
}
