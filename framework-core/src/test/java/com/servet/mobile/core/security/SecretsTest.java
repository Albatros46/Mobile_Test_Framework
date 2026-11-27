package com.servet.mobile.core.security;

import static com.servet.mobile.core.config.TestConfigs.KEY;
import static com.servet.mobile.core.config.TestConfigs.USER;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.servet.mobile.core.config.Config;
import com.servet.mobile.core.config.TestConfigs;

@Tag("unit")
class SecretsTest {

    private final Config config = TestConfigs.cloud(Map.of());

    @Test
    void stripRedactsBothSecretsAndDropsFollowingLines() {
        String raw = "Response code 401. Message: " + USER + " " + KEY + "\n{\"user\":\"" + USER + "\",\"key\":\"" + KEY + "\"}";

        assertThat(Secrets.strip(raw, config)).isEqualTo("Response code 401. Message: *** ***");
    }

    @Test
    void redactKeepsEveryLineButMasksTheSecrets() {
        String raw = "<node text=\"" + KEY + "\"/>\n<node text=\"ok\"/>";

        assertThat(Secrets.redact(raw, config)).isEqualTo("<node text=\"***\"/>\n<node text=\"ok\"/>");
    }

    @Test
    void urlEncodedSecretsAreMaskedToo() {
        String encoded = java.net.URLEncoder.encode("key with space&amp", java.nio.charset.StandardCharsets.UTF_8);

        assertThat(Secrets.redact("https://u:" + encoded + "@hub", "u", "key with space&amp"))
                .doesNotContain(encoded).doesNotContain("key with space");
    }

    @Test
    void nullAndBlankInputAreSafe() {
        assertThat(Secrets.strip(null, config)).isEmpty();
        assertThat(Secrets.strip("", config)).isEmpty();
        assertThat(Secrets.strip("   ", config)).isEqualTo("   ");
        assertThat(Secrets.strip("line\nrest", (Config) null)).isEqualTo("line");
        assertThat(Secrets.redact("a b", " ", "\t")).isEqualTo("a b");
    }

    @Test
    void localConfigWithoutCredentialsLeavesTextAlone() {
        Config local = TestConfigs.local(Map.of());

        assertThat(Secrets.strip("session could not start", local)).isEqualTo("session could not start");
    }
}
