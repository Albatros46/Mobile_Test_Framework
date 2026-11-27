package com.servet.mobile.tests.support;

import java.util.Collection;
import java.util.Optional;

import com.servet.mobile.app.mydemo.MyDemoApp;
import com.servet.mobile.app.wikipedia.WikipediaApp;
import com.servet.mobile.core.config.Config;
import com.servet.mobile.core.config.Platform;
import com.servet.mobile.core.driver.AppSpec;

/** Senaryo etiketlerinden hangi uygulamanın açılacağı ve senaryonun bu koşuda atlanıp atlanmayacağı. */
public final class ScenarioTags {

    public static final String ANDROID = "@android";
    public static final String IOS = "@ios";
    public static final String CLOUD = "@cloud";
    public static final String HYBRID = "@hybrid";
    public static final String DEEPLINK = "@deeplink";
    public static final String WIKIPEDIA = "@wikipedia";

    private ScenarioTags() {
    }

    /** @wikipedia ise Wikipedia, aksi halde My Demo App. */
    public static AppSpec appFor(Collection<String> tags) {
        return tags.contains(WIKIPEDIA) ? WikipediaApp.spec() : MyDemoApp.spec();
    }

    /**
     * Senaryo bu koşuda çalışmayacaksa nedeni. @android yalnız Android'de, @ios yalnız iOS'ta; ikisi birden
     * varsa ikisinde de çalışır. @hybrid, @deeplink ve @wikipedia yalnız Android'de doğrulandı.
     * @cloud yalnız target=browserstack iken çalışır.
     */
    public static Optional<String> skipReason(Collection<String> tags, Config config) {
        Platform platform = config.platform();
        boolean android = tags.contains(ANDROID);
        boolean ios = tags.contains(IOS);
        if (platform == Platform.ANDROID && ios && !android) {
            return Optional.of("an @ios scenario does not run on android");
        }
        if (platform == Platform.IOS && android && !ios) {
            return Optional.of("an @android scenario does not run on ios");
        }
        if (platform == Platform.IOS && androidOnlyFeature(tags)) {
            return Optional.of("@hybrid, @deeplink and @wikipedia scenarios only run on android");
        }
        if (tags.contains(CLOUD) && !config.isCloud()) {
            return Optional.of("a @cloud scenario needs target=browserstack");
        }
        return Optional.empty();
    }

    private static boolean androidOnlyFeature(Collection<String> tags) {
        return tags.contains(HYBRID) || tags.contains(DEEPLINK) || tags.contains(WIKIPEDIA);
    }
}
