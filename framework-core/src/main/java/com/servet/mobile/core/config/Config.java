package com.servet.mobile.core.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.function.Function;
import java.util.regex.Pattern;

/**
 * Bir koşunun ayarları. Öncelik: -D sistem özelliği, ortam değişkeni (anahtar büyük harf, noktalar
 * alt çizgi), classpath'teki profiles/&lt;profil&gt;.properties, en son yerleşik varsayılan.
 * BrowserStack kimlik bilgileri yalnızca ortamdan okunur ve toString içinde maskelenir.
 */
public record Config(String profile, Platform platform, Target target, List<String> devices, String app,
        String appPackage, String platformVersion, URI appiumUrl, int waitSeconds, int borrowTimeoutSeconds,
        int parallel, String buildName, String project, String userName, String accessKey) {

    public static final String USER_ENV = "BROWSERSTACK_USERNAME";
    public static final String KEY_ENV = "BROWSERSTACK_ACCESS_KEY";
    public static final String DEFAULT_PROFILE = "local";
    public static final String DEFAULT_ANDROID_CLOUD_DEVICES = "Samsung Galaxy S23:13.0,Google Pixel 8:14.0";
    public static final String DEFAULT_IOS_CLOUD_DEVICES = "iPhone 15:17,iPhone 14:16";
    public static final int DEFAULT_PARALLEL = 2;

    private static final Pattern PROFILE_NAME = Pattern.compile("[A-Za-z0-9_-]+");
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss'Z'");

    private static Config current;

    /** JVM başına bir kez, gerçek sistem özellikleri ve ortamdan okunur. */
    public static synchronized Config current() {
        if (current == null) {
            current = load(System::getProperty, System::getenv, Config.class.getClassLoader(),
                    ZonedDateTime.now(ZoneOffset.UTC));
        }
        return current;
    }

    /** Özellik ve ortam kaynakları dışarıdan verilir; testler gerçek ortama dokunmaz. */
    public static Config load(Function<String, String> props, Function<String, String> env, ClassLoader loader,
            ZonedDateTime now) {
        Lookup lookup = new Lookup(props, env, loadProfile(props, env, loader));

        Platform platform = Platform.parse(lookup.get("platform", "android"));
        Target target = Target.parse(lookup.get("target", "local"));
        List<String> devices = split(lookup.get("devices", null));
        String user = null;
        String key = null;
        if (target == Target.BROWSERSTACK) {
            // kimlik bilgileri her şeyden önce denetlenir; onlar olmadan yükleme veya oturum başlamaz
            user = requireEnv(env, USER_ENV);
            key = requireEnv(env, KEY_ENV);
            if (devices.isEmpty()) {
                devices = split(platform == Platform.ANDROID ? DEFAULT_ANDROID_CLOUD_DEVICES : DEFAULT_IOS_CLOUD_DEVICES);
            }
            CloudDevice.parseList(devices); // hatalı girdi oturumdan önce burada patlar
        } else if (platform == Platform.IOS && devices.isEmpty()) {
            // iOS'ta adb benzeri keşif yok: simülatör adları verilmeli
            devices = split(lookup.require("devices"));
        }
        String build = lookup.get("browserstack.build", STAMP.format(now.withZoneSameInstant(ZoneOffset.UTC)));
        return new Config(lookup.profile(), platform, target, devices, lookup.get("app", null),
                lookup.get("app.package", null), lookup.get("platform.version", null),
                parseUrl(lookup.get("appium.url", "http://127.0.0.1:4723")),
                positive("wait.seconds", lookup.get("wait.seconds", "30")),
                positive("device.borrow.timeout.seconds", lookup.get("device.borrow.timeout.seconds", "600")),
                positive("browserstack.parallel", lookup.get("browserstack.parallel", String.valueOf(DEFAULT_PARALLEL))),
                build, lookup.get("browserstack.project", "mobile-test-framework"), user, key);
    }

    public boolean isCloud() {
        return target == Target.BROWSERSTACK;
    }

    public Duration waitTime() {
        return Duration.ofSeconds(waitSeconds);
    }

    /** Cihaz sayısı kadar iş parçacığı; üst sınırı aşmaz, en az bir. */
    public static int threads(int deviceCount, int cap) {
        return Math.max(1, Math.min(deviceCount, cap));
    }

    @Override
    public String toString() {
        return "Config[profile=" + profile + ", platform=" + platform + ", target=" + target + ", devices=" + devices
                + ", app=" + app + ", appPackage=" + appPackage + ", appiumUrl=" + appiumUrl
                + ", parallel=" + parallel + ", buildName=" + buildName
                + ", userName=" + mask(userName) + ", accessKey=" + mask(accessKey) + "]";
    }

    private static String mask(String secret) {
        return secret == null ? null : "***";
    }

    private static String requireEnv(Function<String, String> env, String name) {
        String value = env.apply(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Environment variable " + name + " is not set (needed for target=browserstack)");
        }
        return value;
    }

    private static List<String> split(String value) {
        if (value == null || value.isBlank()) {
            return List.of();
        }
        return Arrays.stream(value.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }

    private static int positive(String key, String value) {
        int parsed;
        try {
            parsed = Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Config key '" + key + "' is not a number: " + value, e);
        }
        if (parsed < 1) {
            throw new IllegalArgumentException("Config key '" + key + "' must be at least 1, got: " + value);
        }
        return parsed;
    }

    private static URI parseUrl(String value) {
        try {
            URI uri = URI.create(value.trim());
            String scheme = uri.getScheme();
            if (uri.getHost() == null || scheme == null || !(scheme.equals("http") || scheme.equals("https"))) {
                throw new IllegalArgumentException("not an http(s) url");
            }
            return uri;
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Config key 'appium.url' is not a URL: " + value, e);
        }
    }

    private static Properties loadProfile(Function<String, String> props, Function<String, String> env,
            ClassLoader loader) {
        String named = firstNonBlank(props.apply("profile"), env.apply("PROFILE"));
        String name = named == null ? DEFAULT_PROFILE : named.trim();
        // ad dosya yoluna dönüştüğü için yalnızca güvenli karakterler
        if (!PROFILE_NAME.matcher(name).matches()) {
            throw new IllegalArgumentException("Config key 'profile' has illegal characters: " + name);
        }
        Properties profile = new Properties();
        String resource = "profiles/" + name + ".properties";
        try (InputStream in = loader.getResourceAsStream(resource)) {
            if (in == null) {
                if (named != null) {
                    throw new IllegalStateException("Profile file " + resource + " not found on the classpath");
                }
            } else {
                profile.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            }
        } catch (IOException e) {
            throw new IllegalStateException("Could not read profile file " + resource, e);
        }
        profile.setProperty("profile", name);
        return profile;
    }

    private static String firstNonBlank(String first, String second) {
        if (first != null && !first.isBlank()) {
            return first;
        }
        return second != null && !second.isBlank() ? second : null;
    }

    /** Anahtar çözümleme sırası: -D, ortam, profil dosyası. Boş değerler yok sayılır. */
    private record Lookup(Function<String, String> props, Function<String, String> env, Properties file) {

        String profile() {
            return file.getProperty("profile");
        }

        String get(String key, String fallback) {
            String value = firstNonBlank(props.apply(key), env.apply(envName(key)));
            if (value == null) {
                value = firstNonBlank(file.getProperty(key), null);
            }
            return value == null ? fallback : value.trim();
        }

        String require(String key) {
            String value = get(key, null);
            if (value == null) {
                throw new IllegalStateException("Required config key '" + key + "' is missing: set -D" + key
                        + ", env " + envName(key) + " or " + key + " in profiles/" + profile() + ".properties");
            }
            return value;
        }

        static String envName(String key) {
            return key.toUpperCase(Locale.ROOT).replace('.', '_');
        }
    }
}
