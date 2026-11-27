package com.servet.mobile.core.context;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.lang.reflect.Proxy;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.TimeoutException;

import io.appium.java_client.remote.SupportsContextSwitching;

@Tag("unit")
class ContextsTest {

    private final List<String> switched = new ArrayList<>();

    /** Gerçek cihaz yerine, bağlam listesi ve context() çağrılarını kaydeden vekil. */
    private SupportsContextSwitching driverWith(String... handles) {
        Set<String> names = new LinkedHashSet<>(List.of(handles));
        return (SupportsContextSwitching) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[] {SupportsContextSwitching.class}, (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "getContextHandles" -> {
                            return names;
                        }
                        case "context" -> {
                            switched.add((String) args[0]);
                            return null;
                        }
                        case "hashCode" -> {
                            return 1;
                        }
                        case "equals" -> {
                            return proxy == args[0];
                        }
                        case "toString" -> {
                            return "fake-driver";
                        }
                        default -> {
                            return null;
                        }
                    }
                });
    }

    @Test
    void findsTheWebViewOfThePackageIncludingAProcessSuffix() {
        Contexts contexts = new Contexts(driverWith("NATIVE_APP", "WEBVIEW_org.other", "WEBVIEW_org.app:remote"),
                Duration.ofMillis(100));

        assertThat(contexts.findWebView("org.app")).contains("WEBVIEW_org.app:remote");
        assertThat(contexts.findWebView("org.none")).isEmpty();
    }

    @Test
    void doesNotMatchAPackageThatOnlySharesAPrefix() {
        Contexts contexts = new Contexts(driverWith("NATIVE_APP", "WEBVIEW_org.app2"), Duration.ofMillis(100));

        assertThat(contexts.findWebView("org.app")).isEmpty();
    }

    @Test
    void timeoutNamesTheContextsThatWereSeen() {
        Contexts contexts = new Contexts(driverWith("NATIVE_APP"), Duration.ofMillis(600));

        assertThatThrownBy(() -> contexts.waitForWebView("org.app"))
                .isInstanceOf(TimeoutException.class)
                .hasMessageContaining("WEBVIEW_org.app")
                .hasMessageContaining("NATIVE_APP");
    }

    @Test
    void scopeSwitchesToTheWebViewAndAlwaysBackToNative() {
        Contexts contexts = new Contexts(driverWith("NATIVE_APP", "WEBVIEW_org.app"), Duration.ofSeconds(2));

        assertThatThrownBy(() -> {
            try (Contexts.Scope ignored = contexts.inWebView("org.app")) {
                assertThat(switched).containsExactly("WEBVIEW_org.app");
                throw new AssertionError("doğrulama patladı");
            }
        }).isInstanceOf(AssertionError.class);

        assertThat(switched).containsExactly("WEBVIEW_org.app", "NATIVE_APP");
    }
}
