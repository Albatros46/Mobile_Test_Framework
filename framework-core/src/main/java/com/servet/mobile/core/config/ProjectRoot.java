package com.servet.mobile.core.config;

import java.nio.file.Path;

/**
 * Proje kökü: surefire -Dproject.root'u ${maven.multiModuleProjectDirectory} ile verir, böylece testler
 * hangi modülden başlatılırsa başlatılsın apps/ gibi göreli yollar aynı yere çözülür.
 */
public final class ProjectRoot {

    public static final String PROPERTY = "project.root";

    private ProjectRoot() {
    }

    public static Path path() {
        String value = System.getProperty(PROPERTY);
        return (value == null || value.isBlank() ? Path.of("") : Path.of(value.trim())).toAbsolutePath().normalize();
    }

    /** Kök altındaki göreli yolu mutlak yola çevirir; kökün dışına çıkan yol reddedilir. */
    public static Path resolve(String relative) {
        Path root = path();
        Path resolved = root.resolve(relative).normalize();
        if (!resolved.startsWith(root)) {
            throw new IllegalArgumentException("path leaves the project root: " + relative);
        }
        return resolved;
    }
}
