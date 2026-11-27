package com.servet.mobile.tests.report;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

import com.servet.mobile.core.config.Config;

import io.cucumber.plugin.ConcurrentEventListener;
import io.cucumber.plugin.event.EventPublisher;
import io.cucumber.plugin.event.TestCaseFinished;
import io.cucumber.plugin.event.TestRunFinished;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * Koşunun sonunda target/summary.json yazar: etiket, platform ve hedef başına sayılar.
 * Dosya yolu -Dsummary.file ile değiştirilebilir. Cucumber eklentileri paralel olay alır, bu yüzden
 * ConcurrentEventListener'dır.
 */
public final class SummaryJsonPlugin implements ConcurrentEventListener {

    static final String FILE_PROPERTY = "summary.file";
    private static final String DEFAULT_FILE = "target/summary.json";
    private static final JsonMapper JSON = JsonMapper.builder().enable(SerializationFeature.INDENT_OUTPUT).build();

    private final RunSummary summary = new RunSummary();

    @Override
    public void setEventPublisher(EventPublisher publisher) {
        publisher.registerHandlerFor(TestCaseFinished.class, this::onCaseFinished);
        publisher.registerHandlerFor(TestRunFinished.class, event -> write());
    }

    private void onCaseFinished(TestCaseFinished event) {
        summary.record(event.getTestCase().getTags(), event.getResult().getStatus().name().toLowerCase(Locale.ROOT));
    }

    private void write() {
        Path file = Path.of(System.getProperty(FILE_PROPERTY, DEFAULT_FILE));
        try {
            if (file.getParent() != null) {
                Files.createDirectories(file.getParent());
            }
            Files.writeString(file, render(summary, platform(), target()), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not write " + file, e);
        }
    }

    static String render(RunSummary summary, String platform, String target) {
        return JSON.writeValueAsString(summary.toMap(platform, target));
    }

    // ayar okunamıyorsa (ör. eksik bulut kimliği) koşu zaten başarısızdır; özet yine de yazılır
    private static String platform() {
        try {
            return Config.current().platform().lower();
        } catch (RuntimeException e) {
            return "unknown";
        }
    }

    private static String target() {
        try {
            return Config.current().target().name().toLowerCase(Locale.ROOT);
        } catch (RuntimeException e) {
            return "unknown";
        }
    }
}
