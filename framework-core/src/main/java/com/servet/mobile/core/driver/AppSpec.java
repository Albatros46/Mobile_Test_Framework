package com.servet.mobile.core.driver;

import com.servet.mobile.core.config.Platform;

/**
 * Uygulama modülünün çekirdeğe verdiği uygulama kimliği; çekirdek hiçbir uygulama bilmez.
 * Uygulama yolu veya bs:// adresi ve platforma özel başlatma bilgileri; olmayan platform için null.
 *
 * @param androidApp apk yolu veya bs:// adresi (yoksa Android yok)
 * @param androidPackage Android paket adı
 * @param androidActivity başlatılacak activity
 * @param androidWaitActivity oturumun beklediği activity, isteğe bağlı
 * @param iosApp .app yolu veya bs:// adresi (yoksa iOS yok)
 * @param iosBundleId iOS paket kimliği, isteğe bağlı
 */
public record AppSpec(String androidApp, String androidPackage, String androidActivity, String androidWaitActivity,
        String iosApp, String iosBundleId) {

    public AppSpec {
        if (androidApp != null && (isBlank(androidPackage) || isBlank(androidActivity))) {
            throw new IllegalArgumentException("an Android app needs a package and an activity");
        }
    }

    public static AppSpec android(String app, String packageName, String activity, String waitActivity) {
        return new AppSpec(app, packageName, activity, waitActivity, null, null);
    }

    public AppSpec withIos(String app, String bundleId) {
        return new AppSpec(androidApp, androidPackage, androidActivity, androidWaitActivity, app, bundleId);
    }

    /** Platformun uygulama yolu; o platformu desteklemiyorsa açık hata. */
    public String appFor(Platform platform) {
        String app = platform == Platform.ANDROID ? androidApp : iosApp;
        if (isBlank(app)) {
            throw new IllegalStateException("this app has no " + platform.lower() + " build");
        }
        return app;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
