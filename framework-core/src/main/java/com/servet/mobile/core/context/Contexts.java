package com.servet.mobile.core.context;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.support.ui.FluentWait;

import com.servet.mobile.core.config.Config;

import io.appium.java_client.remote.SupportsContextSwitching;

/** Bir sürücünün NATIVE_APP ve WEBVIEW bağlamları arasında geçişi. */
public final class Contexts {

    private static final String NATIVE = "NATIVE_APP";
    private static final String WEBVIEW_PREFIX = "WEBVIEW_";

    private final SupportsContextSwitching driver;
    private final Duration timeout;

    public Contexts(SupportsContextSwitching driver) {
        this(driver, Config.current().waitTime());
    }

    public Contexts(SupportsContextSwitching driver, Duration timeout) {
        this.driver = driver;
        this.timeout = timeout;
    }

    public List<String> names() {
        return new ArrayList<>(driver.getContextHandles());
    }

    /** Paketin WebView bağlamı şu anda varsa; beklemez. */
    public Optional<String> findWebView(String packageName) {
        String expected = WEBVIEW_PREFIX + packageName;
        // ayrı süreçteki WebView WEBVIEW_<paket>:<süreç> adını alır
        return names().stream()
                .filter(name -> name.equals(expected) || name.startsWith(expected + ":"))
                .findFirst();
    }

    /** Paketin WebView bağlamını bekler ve adını döndürür. */
    public String waitForWebView(String packageName) {
        List<String> seen = new ArrayList<>();
        try {
            return new FluentWait<>(driver)
                    .withTimeout(timeout)
                    .pollingEvery(Duration.ofMillis(500))
                    .until(d -> {
                        seen.clear();
                        seen.addAll(names());
                        return findWebView(packageName).orElse(null);
                    });
        } catch (TimeoutException e) {
            throw new TimeoutException("No context " + WEBVIEW_PREFIX + packageName + " within " + timeout.toSeconds()
                    + " s; contexts seen: " + seen, e);
        }
    }

    public void toWebView(String packageName) {
        driver.context(waitForWebView(packageName));
    }

    public void toNative() {
        driver.context(NATIVE);
    }

    /** WebView'a geçer; close() aradaki doğrulama patlasa bile native'e döner. */
    public Scope inWebView(String packageName) {
        toWebView(packageName);
        return this::toNative;
    }

    /** close() kontrollü istisna bildirmeyen try-with-resources kapsamı. */
    @FunctionalInterface
    public interface Scope extends AutoCloseable {
        @Override
        void close();
    }
}
