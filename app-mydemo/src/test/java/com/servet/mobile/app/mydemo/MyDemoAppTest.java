package com.servet.mobile.app.mydemo;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.servet.mobile.core.config.Platform;
import com.servet.mobile.core.config.ProjectRoot;
import com.servet.mobile.core.driver.AppSpec;

@Tag("unit")
class MyDemoAppTest {

    private String saved;

    @BeforeEach
    void remember() {
        saved = System.getProperty(ProjectRoot.PROPERTY);
        System.setProperty(ProjectRoot.PROPERTY, "some-root");
    }

    @AfterEach
    void restore() {
        if (saved == null) {
            System.clearProperty(ProjectRoot.PROPERTY);
        } else {
            System.setProperty(ProjectRoot.PROPERTY, saved);
        }
    }

    @Test
    void androidIdentityMatchesTheApk() {
        AppSpec spec = MyDemoApp.spec();

        assertThat(spec.androidPackage()).isEqualTo("com.saucelabs.mydemoapp.android");
        assertThat(spec.androidActivity()).isEqualTo(".view.activities.SplashActivity");
        assertThat(spec.androidWaitActivity()).isEqualTo("*.MainActivity");
    }

    @Test
    void appPathsResolveAgainstTheProjectRoot() {
        AppSpec spec = MyDemoApp.spec();
        Path root = Path.of("some-root").toAbsolutePath();

        assertThat(Path.of(spec.appFor(Platform.ANDROID))).isEqualTo(root.resolve("apps").resolve("mda-2.3.0-27.apk"));
        assertThat(Path.of(spec.appFor(Platform.IOS))).isEqualTo(root.resolve("apps").resolve("SauceLabs-Demo-App.app"));
    }
}
