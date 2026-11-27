package com.servet.mobile.tests.support;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Collection;
import java.util.Locale;
import java.util.Optional;

import org.openqa.selenium.WebDriverException;
import org.opentest4j.TestAbortedException;

import com.servet.mobile.core.cloud.SessionStatus;
import com.servet.mobile.core.config.Config;
import com.servet.mobile.core.device.DevicePool;
import com.servet.mobile.core.device.DeviceSlot;
import com.servet.mobile.core.driver.AppSpec;
import com.servet.mobile.core.driver.DriverFactory;
import com.servet.mobile.core.evidence.FailureEvidence;
import com.servet.mobile.core.evidence.FailureEvidence.Evidence;

import io.appium.java_client.AppiumDriver;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.Scenario;

/** Senaryo başına cihaz ödünç alma, oturum açma, kanıt toplama ve cihazı geri verme. */
public final class Hooks {

    private static final Path EVIDENCE_DIR = Path.of("target", "evidence");

    private final World world;

    public Hooks(World world) {
        this.world = world;
    }

    @Before(order = 0)
    public void startSession(Scenario scenario) {
        Collection<String> tags = scenario.getSourceTagNames();
        Config config = world.config();
        Optional<String> skip = ScenarioTags.skipReason(tags, config);
        if (skip.isPresent()) {
            // cihaz almadan atlanır; Cucumber TestAbortedException'ı "skipped" sayar
            throw new TestAbortedException(skip.get());
        }
        AppSpec spec = ScenarioTags.appFor(tags);
        DevicePool pool = DevicePool.shared();
        DeviceSlot slot = pool.borrow();
        try {
            world.start(slot, DriverFactory.create(config, spec, slot, scenario.getName()));
        } catch (RuntimeException e) {
            // oturum yoksa @After'ın kapatacağı bir şey de yoktur, ama cihaz havuza dönmeli
            pool.release(slot);
            throw e;
        }
        scenario.log("device=" + slot.udid() + " platform=" + config.platform().lower()
                + " target=" + config.target().name().toLowerCase(Locale.ROOT));
    }

    @After(order = 0)
    public void endSession(Scenario scenario) {
        if (!world.hasDriver()) {
            return;
        }
        DeviceSlot slot = world.slot();
        Config config = world.config();
        try {
            if (scenario.isFailed()) {
                attachEvidence(scenario, config);
            }
            if (config.isCloud()) {
                markCloudSession(scenario, config);
            }
        } finally {
            try {
                quietQuit(scenario);
            } finally {
                DevicePool.shared().release(slot);
            }
        }
    }

    private void attachEvidence(Scenario scenario, Config config) {
        try {
            AppiumDriver driver = world.requireDriver();
            Evidence evidence = FailureEvidence.capture(driver, config);
            if (evidence.screenshot() != null) {
                scenario.attach(evidence.screenshot(), "image/png", "screenshot");
            }
            if (evidence.pageSource() != null) {
                String type = evidence.url() != null ? "text/html" : "text/xml";
                scenario.attach(evidence.pageSource().getBytes(StandardCharsets.UTF_8), type, "page source");
            }
            if (evidence.nativeSource() != null) {
                scenario.attach(evidence.nativeSource().getBytes(StandardCharsets.UTF_8), "text/xml", "native source");
            }
            if (evidence.problem() != null) {
                scenario.log("Evidence incomplete: " + evidence.problem());
            }
            saveEvidence(scenario, evidence);
        } catch (RuntimeException e) {
            // kanıt, raporlanan asıl başarısızlığı asla gizlememeli
            scenario.log("Could not capture evidence: " + e.getClass().getSimpleName());
        }
    }

    private static void saveEvidence(Scenario scenario, Evidence evidence) {
        try {
            FailureEvidence.save(evidence, EVIDENCE_DIR, scenario.getId());
        } catch (IOException e) {
            scenario.log("Could not save evidence files: " + e.getClass().getSimpleName());
        }
    }

    /** BrowserStack panosunda oturumu passed/failed işaretler; kimlik bilgileri metinden arındırılır. */
    private void markCloudSession(Scenario scenario, Config config) {
        try {
            boolean passed = !scenario.isFailed();
            String reason = "scenario " + scenario.getStatus().name().toLowerCase(Locale.ROOT);
            world.requireDriver().executeScript(
                    SessionStatus.script(passed, reason, config.userName(), config.accessKey()));
        } catch (WebDriverException e) {
            scenario.log("Could not set the cloud session status: " + e.getClass().getSimpleName());
        }
    }

    /** Çöken uygulamanın oturumu kapanırken hata verebilir; bu, geçen senaryoyu bozmamalı. */
    private void quietQuit(Scenario scenario) {
        try {
            world.quit();
        } catch (WebDriverException e) {
            scenario.log("Session quit failed: " + e.getClass().getSimpleName());
        }
    }
}
