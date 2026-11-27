package com.servet.mobile.app.mydemo;

import com.servet.mobile.core.config.ProjectRoot;
import com.servet.mobile.core.driver.AppSpec;

/** Sauce Labs My Demo App 2.3.0: Android apk ve iOS simülatör uygulaması, çekirdeğe verilen kimlik. */
public final class MyDemoApp {

    // sayfa anotasyonları derleme zamanı sabiti ister
    public static final String ANDROID_PACKAGE = "com.saucelabs.mydemoapp.android";
    public static final String ANDROID_ACTIVITY = ".view.activities.SplashActivity";
    public static final String ANDROID_WAIT_ACTIVITY = "*.MainActivity";
    public static final String ANDROID_APK = "apps/mda-2.3.0-27.apk";
    public static final String IOS_APP = "apps/SauceLabs-Demo-App.app";

    private MyDemoApp() {
    }

    /** Yollar proje köküne göre çözülür; tests modülünden koşulunca da aynı dosyayı bulur. */
    public static AppSpec spec() {
        return AppSpec.android(ProjectRoot.resolve(ANDROID_APK).toString(), ANDROID_PACKAGE, ANDROID_ACTIVITY,
                ANDROID_WAIT_ACTIVITY).withIos(ProjectRoot.resolve(IOS_APP).toString(), null);
    }
}
