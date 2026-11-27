package com.servet.mobile.app.wikipedia;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.servet.mobile.core.config.Platform;
import com.servet.mobile.core.config.ProjectRoot;
import com.servet.mobile.core.driver.AppSpec;

@Tag("unit")
class WikipediaAppTest {

    private String saved;

    @BeforeEach
    void remember() {
        saved = System.getProperty(ProjectRoot.PROPERTY);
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
        System.setProperty(ProjectRoot.PROPERTY, "some-root");
        AppSpec spec = WikipediaApp.spec();

        assertThat(spec.androidPackage()).isEqualTo("org.wikipedia");
        assertThat(spec.androidActivity()).isEqualTo("org.wikipedia.main.MainActivity");
        assertThat(spec.androidWaitActivity()).isEqualTo("org.wikipedia.*");
        assertThat(Path.of(spec.appFor(Platform.ANDROID)))
                .isEqualTo(Path.of("some-root").toAbsolutePath().resolve("apps").resolve("org.wikipedia_50619.apk"));
    }

    @Test
    void thereIsNoIosBuild() {
        assertThatThrownBy(() -> WikipediaApp.spec().appFor(Platform.IOS)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void pinMatchesTheDownloadScripts() throws IOException {
        // sabit tek yerde değişirse betiklerdeki doğrulama değeri de değişmek zorundadır
        Path scripts = scriptsDir();
        assertThat(Files.readString(scripts.resolve("download-apps.sh"))).contains(WikipediaApp.APK_SHA256);
        assertThat(Files.readString(scripts.resolve("download-apps.ps1")).toLowerCase())
                .contains(WikipediaApp.APK_SHA256);
    }

    private static Path scriptsDir() {
        // surefire proje kökünü verir; IDE'den modül dizininden koşulursa bir üst dizin
        Path fromRoot = ProjectRoot.path().resolve("scripts");
        return Files.isDirectory(fromRoot) ? fromRoot : ProjectRoot.path().getParent().resolve("scripts");
    }
}
