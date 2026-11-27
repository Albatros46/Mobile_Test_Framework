package com.servet.mobile.core.context;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.openqa.selenium.JavascriptExecutor;

import com.servet.mobile.core.config.Platform;
import com.servet.mobile.core.context.DeepLinks.Allowlist;

@Tag("unit")
class DeepLinksTest {

    private static final Allowlist WIKI = Allowlist.of(Set.of("https", "wikipedia"), Set.of("en.wikipedia.org"));
    private static final String PACKAGE = "org.wikipedia";

    @Test
    void httpsUrlOnAnAllowedHostReturnsExactlyUrlAndPackage() {
        String url = "https://en.wikipedia.org/wiki/Appium";

        Map<String, Object> arguments = DeepLinks.arguments(url, PACKAGE, WIKI, Platform.ANDROID);

        assertThat(arguments).containsOnlyKeys("url", "package")
                .containsEntry("url", url).containsEntry("package", PACKAGE);
    }

    @Test
    void customSchemeOnAnAllowedHostIsAccepted() {
        Map<String, Object> arguments = DeepLinks.arguments("wikipedia://en.wikipedia.org/wiki/Appium", PACKAGE,
                WIKI, Platform.ANDROID);

        assertThat(arguments).containsEntry("url", "wikipedia://en.wikipedia.org/wiki/Appium");
    }

    @Test
    void iosUsesTheBundleIdKey() {
        Map<String, Object> arguments = DeepLinks.arguments("https://en.wikipedia.org/wiki/Appium",
                "org.wikimedia.wikipedia", WIKI, Platform.IOS);

        assertThat(arguments).containsOnlyKeys("url", "bundleId");
    }

    @Test
    void schemeAndHostMatchingIgnoresCase() {
        assertThat(DeepLinks.arguments("HTTPS://EN.Wikipedia.ORG/wiki/X", PACKAGE, WIKI, Platform.ANDROID))
                .containsKey("url");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", " ", "\t", "en.wikipedia.org/wiki/Appium", "https://exa mple.com"})
    void blankMalformedOrSchemelessUrlsAreRejected(String url) {
        assertThatThrownBy(() -> DeepLinks.arguments(url, PACKAGE, WIKI, Platform.ANDROID))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "http://en.wikipedia.org/wiki/Appium",       // şema izin listesinde yok
            "https://evil.example.com/wiki/Appium",      // host izin listesinde yok
            "https://en.wikipedia.org.evil.com/",        // önek hilesi
            "https://en.wikipedia.org@evil.com/",        // userinfo hilesi: gerçek host evil.com
            "https://user@en.wikipedia.org/",            // userinfo hiç kabul edilmez
            "wikipedia:/wiki/Appium",                    // hostsuz
            "intent://scan/#Intent;scheme=zxing;end",   // farklı şema
            "javascript:alert(1)",
            "file:///sdcard/secret"})
    void urlsOutsideTheAllowlistAreRejected(String url) {
        assertThatThrownBy(() -> DeepLinks.arguments(url, PACKAGE, WIKI, Platform.ANDROID))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectionMessageDoesNotEchoTheQueryString() {
        assertThatThrownBy(() -> DeepLinks.arguments("https://evil.example.com/?token=SECRET123", PACKAGE, WIKI,
                Platform.ANDROID))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageNotContaining("SECRET123");
    }

    @Test
    void overlongUrlsAreRejected() {
        String url = "https://en.wikipedia.org/" + "a".repeat(3000);

        assertThatThrownBy(() -> DeepLinks.arguments(url, PACKAGE, WIKI, Platform.ANDROID))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("longer");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", " ", "nodots", "1bad.package", "org.wiki pedia", "org.wikipedia; rm -rf"})
    void invalidPackageNamesAreRejected(String appId) {
        assertThatThrownBy(() -> DeepLinks.arguments("https://en.wikipedia.org/wiki/Appium", appId, WIKI,
                Platform.ANDROID)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void allowlistNeedsSchemesAndHosts() {
        assertThatThrownBy(() -> Allowlist.of(Set.of(), Set.of("a.org"))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Allowlist.of(Set.of("https"), Set.of(" "))).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void openSendsMobileDeepLinkOnlyForAllowedUrls() {
        List<Object> calls = new ArrayList<>();
        JavascriptExecutor executor = (JavascriptExecutor) Proxy.newProxyInstance(
                getClass().getClassLoader(), new Class<?>[] {JavascriptExecutor.class}, (proxy, method, args) -> {
                    if (method.getName().equals("executeScript")) {
                        calls.add(args[0]);
                        calls.add(((Object[]) args[1])[0]);
                    }
                    return null;
                });
        DeepLinks deepLinks = new DeepLinks(executor, WIKI, Platform.ANDROID);

        deepLinks.open("https://en.wikipedia.org/wiki/Appium", PACKAGE);
        assertThatThrownBy(() -> deepLinks.open("https://evil.example.com/", PACKAGE))
                .isInstanceOf(IllegalArgumentException.class);

        assertThat(calls).hasSize(2);
        assertThat(calls.get(0)).isEqualTo("mobile: deepLink");
        assertThat(calls.get(1)).isEqualTo(Map.of("url", "https://en.wikipedia.org/wiki/Appium", "package", PACKAGE));
    }
}
