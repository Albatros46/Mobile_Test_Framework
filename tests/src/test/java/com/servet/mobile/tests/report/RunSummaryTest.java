package com.servet.mobile.tests.report;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
@SuppressWarnings("unchecked")
class RunSummaryTest {

    @Test
    void countsScenariosByStatusAndByTag() {
        RunSummary summary = new RunSummary();
        summary.record(List.of("@android", "@smoke"), "passed");
        summary.record(List.of("@android"), "failed");
        summary.record(List.of("@ios"), "skipped");

        Map<String, Object> root = summary.toMap("android", "local");

        assertThat(root).containsEntry("platform", "android").containsEntry("target", "local")
                .containsEntry("scenarios", 3);
        assertThat((Map<String, Integer>) root.get("byStatus"))
                .containsEntry("passed", 1).containsEntry("failed", 1).containsEntry("skipped", 1);
        Map<String, Object> tags = (Map<String, Object>) root.get("byTag");
        Map<String, Object> android = (Map<String, Object>) tags.get("@android");
        assertThat(android).containsEntry("scenarios", 2);
        assertThat((Map<String, Integer>) android.get("byStatus")).containsEntry("passed", 1).containsEntry("failed", 1);
    }

    @Test
    void rendersJsonWithOnlyCountsAndLabels() {
        RunSummary summary = new RunSummary();
        summary.record(List.of("@smoke"), "passed");

        String json = SummaryJsonPlugin.render(summary, "ios", "browserstack");

        assertThat(json).contains("\"platform\"", "\"ios\"", "\"browserstack\"", "\"@smoke\"", "\"passed\"");
    }

    @Test
    void emptyRunHasZeroScenarios() {
        assertThat(new RunSummary().toMap("android", "local")).containsEntry("scenarios", 0);
    }
}
