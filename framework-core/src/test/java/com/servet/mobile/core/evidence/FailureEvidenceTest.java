package com.servet.mobile.core.evidence;

import static com.servet.mobile.core.config.TestConfigs.KEY;
import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.servet.mobile.core.config.Config;
import com.servet.mobile.core.config.TestConfigs;
import com.servet.mobile.core.evidence.FailureEvidence.Evidence;

@Tag("unit")
class FailureEvidenceTest {

    private final Config config = TestConfigs.cloud(Map.of());
    private final List<String> switched = new ArrayList<>();

    @Test
    void nativeContextGivesScreenshotAndMaskedSource() {
        Evidence evidence = FailureEvidence.capture(() -> new byte[] {1, 2}, () -> "NATIVE_APP",
                () -> "<node text=\"" + KEY + "\"/>\n<node/>", () -> "unused", switched::add, config);

        assertThat(evidence.screenshot()).containsExactly(1, 2);
        assertThat(evidence.pageSource()).isEqualTo("<node text=\"***\"/>\n<node/>");
        assertThat(evidence.url()).isNull();
        assertThat(evidence.nativeSource()).isNull();
        assertThat(evidence.problem()).isNull();
        assertThat(switched).isEmpty();
    }

    @Test
    void webViewContextAlsoKeepsTheUrlAndTheNativeTree() {
        List<String> sources = new ArrayList<>(List.of("<html>" + KEY + "</html>", "<native/>"));

        Evidence evidence = FailureEvidence.capture(() -> new byte[] {9}, () -> "WEBVIEW_org.app",
                () -> sources.remove(0), () -> "https://host/page?key=" + KEY + "\nsecond", switched::add, config);

        assertThat(evidence.pageSource()).isEqualTo("<html>***</html>");
        assertThat(evidence.nativeSource()).isEqualTo("<native/>");
        assertThat(evidence.url()).isEqualTo("https://host/page?key=***");
        assertThat(switched).containsExactly("NATIVE_APP");
    }

    @Test
    void aFailingDriverNeverThrowsAndTheProblemIsMasked() {
        Evidence evidence = FailureEvidence.capture(() -> {
            throw new IllegalStateException("session died " + KEY + "\nCapabilities {...}");
        }, () -> "NATIVE_APP", () -> "x", () -> "y", switched::add, config);

        assertThat(evidence.screenshot()).isNull();
        assertThat(evidence.problem()).contains("IllegalStateException").doesNotContain(KEY)
                .doesNotContain("Capabilities").doesNotContain("\n");
    }

    @Test
    void saveWritesNativeFilesWithASafeName(@TempDir Path dir) throws IOException {
        Evidence evidence = new Evidence(new byte[] {1}, "<xml/>", null, null, null);

        FailureEvidence.save(evidence, dir, "Login: ../bad name");

        assertThat(dir.resolve("Login__.._bad_name.png")).exists();
        assertThat(dir.resolve("Login__.._bad_name.xml")).hasContent("<xml/>");
        try (var files = Files.list(dir)) {
            assertThat(files.count()).isEqualTo(2);
        }
    }

    @Test
    void saveWritesHtmlUrlAndXmlForAWebViewFailure(@TempDir Path dir) throws IOException {
        Evidence evidence = new Evidence(new byte[] {1}, "<html/>", "<native/>", "https://host/", null);

        FailureEvidence.save(evidence, dir, "case");

        assertThat(dir.resolve("case.html")).hasContent("<html/>");
        assertThat(dir.resolve("case.xml")).hasContent("<native/>");
        assertThat(dir.resolve("case.url.txt")).hasContent("https://host/");
    }
}
