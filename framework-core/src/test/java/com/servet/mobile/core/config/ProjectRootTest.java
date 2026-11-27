package com.servet.mobile.core.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Path;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class ProjectRootTest {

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
    void resolvesAgainstTheConfiguredRoot() {
        System.setProperty(ProjectRoot.PROPERTY, "build-root");

        assertThat(ProjectRoot.resolve("apps/a.apk"))
                .isEqualTo(Path.of("build-root").toAbsolutePath().resolve("apps").resolve("a.apk"));
    }

    @Test
    void fallsBackToTheWorkingDirectory() {
        System.clearProperty(ProjectRoot.PROPERTY);

        assertThat(ProjectRoot.path()).isEqualTo(Path.of("").toAbsolutePath().normalize());
    }

    @Test
    void rejectsPathsThatLeaveTheRoot() {
        System.setProperty(ProjectRoot.PROPERTY, "build-root");

        assertThatThrownBy(() -> ProjectRoot.resolve("../outside")).isInstanceOf(IllegalArgumentException.class);
    }
}
