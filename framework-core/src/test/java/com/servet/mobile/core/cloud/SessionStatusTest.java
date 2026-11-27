package com.servet.mobile.core.cloud;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Tag("unit")
class SessionStatusTest {

    private static final String PREFIX = "browserstack_executor: ";

    private static JsonNode parse(String script) {
        assertThat(script).startsWith(PREFIX);
        return JsonMapper.builder().build().readTree(script.substring(PREFIX.length()));
    }

    @Test
    void quotesAndNewlinesStayValidJson() {
        String reason = "Login \"works\"\nline two\\end";

        JsonNode json = parse(SessionStatus.script(false, reason));

        assertThat(json.path("action").asString()).isEqualTo("setSessionStatus");
        assertThat(json.path("arguments").path("status").asString()).isEqualTo("failed");
        assertThat(json.path("arguments").path("reason").asString()).isEqualTo(reason);
    }

    @Test
    void passedStatusIsReported() {
        assertThat(parse(SessionStatus.script(true, "ok")).path("arguments").path("status").asString())
                .isEqualTo("passed");
    }

    @Test
    void secretsAreStrippedFromTheReason() {
        String script = SessionStatus.script(false, "boom fixture-key-123 for fixture-user", "fixture-user",
                "fixture-key-123");

        assertThat(script).doesNotContain("fixture-key-123").doesNotContain("fixture-user").contains("***");
    }

    @Test
    void longReasonsAreShortenedAndNullIsEmpty() {
        assertThat(parse(SessionStatus.script(false, "x".repeat(1000))).path("arguments").path("reason").asString())
                .hasSize(250);
        assertThat(parse(SessionStatus.script(false, null)).path("arguments").path("reason").asString()).isEmpty();
    }
}
