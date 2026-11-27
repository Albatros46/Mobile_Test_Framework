package com.servet.mobile.tests;

import static com.tngtech.archunit.base.DescribedPredicate.describe;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.ServiceLoader;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.platform.launcher.LauncherSessionListener;
import org.openqa.selenium.WebDriver;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;

import io.appium.java_client.AppiumDriver;
import io.appium.java_client.android.AndroidDriver;
import io.appium.java_client.ios.IOSDriver;

/**
 * Katman sınırları: adımlar sürücüyle değil sayfalar ve World ile konuşur; uygulama sayfaları testleri,
 * uygulama modülleri birbirini bilmez. ArchUnit'in kendi JUnit motoru @Tag'e bakmadığı için kurallar
 * sıradan Jupiter testleriyle çalışır: -Dgroups=unit onları da seçer.
 */
@Tag("unit")
class ArchitectureTest {

    private static final List<Class<?>> DRIVERS = List.of(AppiumDriver.class, AndroidDriver.class, IOSDriver.class,
            WebDriver.class);

    private static final DescribedPredicate<JavaClass> DRIVER_TYPES = describe("a Selenium or Appium driver type",
            c -> DRIVERS.stream().anyMatch(c::isAssignableTo));

    private static JavaClasses classes;

    @BeforeAll
    static void importClasses() {
        classes = new ClassFileImporter().importPackages("com.servet.mobile.tests", "com.servet.mobile.app");
    }

    @Test
    void theImportSeesStepsPagesAndHooks() {
        assertThat(classes.stream().map(JavaClass::getName))
                .contains("com.servet.mobile.tests.steps.ShopSteps", "com.servet.mobile.tests.support.Hooks",
                        "com.servet.mobile.app.mydemo.pages.CatalogPage",
                        "com.servet.mobile.app.wikipedia.pages.ArticlePage");
    }

    @Test
    void stepsDoNotTouchTheDriverDirectly() {
        noClasses().that().resideInAPackage("com.servet.mobile.tests.steps..")
                .should().dependOnClassesThat(DRIVER_TYPES)
                .check(classes);
    }

    @Test
    void appModulesDoNotDependOnTheTestLayer() {
        noClasses().that().resideInAPackage("com.servet.mobile.app..")
                .should().dependOnClassesThat().resideInAPackage("com.servet.mobile.tests..")
                .check(classes);
    }

    @Test
    void appModulesDoNotDependOnEachOther() {
        noClasses().that().resideInAPackage("com.servet.mobile.app.mydemo..")
                .should().dependOnClassesThat().resideInAPackage("com.servet.mobile.app.wikipedia..")
                .check(classes);
        noClasses().that().resideInAPackage("com.servet.mobile.app.wikipedia..")
                .should().dependOnClassesThat().resideInAPackage("com.servet.mobile.app.mydemo..")
                .check(classes);
    }

    @Test
    void theRulesAreNotVacuous() {
        // Hooks gerçekten sürücü kullanır: aynı kalıp ona uygulanınca ihlal bulmalı
        ArchRule onHooks = noClasses().that().haveFullyQualifiedName("com.servet.mobile.tests.support.Hooks")
                .should().dependOnClassesThat(DRIVER_TYPES);
        // sayfalar gerçekten çekirdeğe bağlıdır
        ArchRule pagesOnCore = noClasses().that().resideInAPackage("com.servet.mobile.app..")
                .should().dependOnClassesThat().resideInAPackage("com.servet.mobile.core..");

        assertThatThrownBy(() -> onHooks.check(classes)).isInstanceOf(AssertionError.class);
        assertThatThrownBy(() -> pagesOnCore.check(classes)).isInstanceOf(AssertionError.class);
    }

    @Test
    void parallelismListenerIsRegisteredForTheLauncher() {
        // framework-core'un META-INF/services kaydı bu modülün sınıf yolunda olmalı
        List<String> names = ServiceLoader.load(LauncherSessionListener.class).stream()
                .map(provider -> provider.type().getName()).toList();

        assertThat(names).contains("com.servet.mobile.core.device.DeviceParallelism");
    }
}
