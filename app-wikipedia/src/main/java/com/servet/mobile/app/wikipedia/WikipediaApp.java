package com.servet.mobile.app.wikipedia;

import com.servet.mobile.core.config.ProjectRoot;
import com.servet.mobile.core.driver.AppSpec;

/** Wikipedia Android uygulaması (F-Droid kararlı sürüm 50619); iOS sürümü yok. */
public final class WikipediaApp {

    // sayfa anotasyonları derleme zamanı sabiti ister
    public static final String PACKAGE = "org.wikipedia";
    public static final String ACTIVITY = "org.wikipedia.main.MainActivity";
    public static final String WAIT_ACTIVITY = "org.wikipedia.*";
    public static final String APK = "apps/org.wikipedia_50619.apk";
    /** İndirme betikleriyle aynı değer; WikipediaAppTest ikisinin eşitliğini denetler. */
    public static final String APK_SHA256 = "ce0cd4a602bc6ae28d1b9e84623346a807b01d28a728a2f1dac10c5a6f37f367";

    private WikipediaApp() {
    }

    public static AppSpec spec() {
        return AppSpec.android(ProjectRoot.resolve(APK).toString(), PACKAGE, ACTIVITY, WAIT_ACTIVITY);
    }
}
