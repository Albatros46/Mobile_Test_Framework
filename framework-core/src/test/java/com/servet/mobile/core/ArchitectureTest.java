package com.servet.mobile.core;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;

/**
 * Çekirdek hiçbir uygulamayı ve Cucumber'ı bilmez; bu sınır derlemede değil burada korunur.
 * ArchUnit'in kendi JUnit motoru @Tag'e bakmadığı için kurallar sıradan Jupiter testleriyle çalıştırılır:
 * böylece -Dgroups=unit onları da seçer.
 */
@Tag("unit")
class ArchitectureTest {

    private static JavaClasses core;

    @BeforeAll
    static void importCore() {
        core = new ClassFileImporter().withImportOption(new ImportOption.DoNotIncludeTests())
                .importPackages("com.servet.mobile.core");
    }

    @Test
    void coreIsNotEmpty() {
        assertThat(core.size()).isGreaterThan(20);
    }

    @Test
    void coreDoesNotDependOnAppModules() {
        noClasses().that().resideInAPackage("com.servet.mobile.core..")
                .should().dependOnClassesThat().resideInAPackage("com.servet.mobile.app..")
                .check(core);
    }

    @Test
    void coreHasNoAppPackageOfItsOwn() {
        noClasses().that().resideInAPackage("com.servet.mobile.core..")
                .should().resideInAPackage("..app..")
                .check(core);
    }

    @Test
    void coreDoesNotDependOnCucumber() {
        noClasses().that().resideInAPackage("com.servet.mobile.core..")
                .should().dependOnClassesThat().resideInAPackage("io.cucumber..")
                .check(core);
    }

    @Test
    void corePackagesHaveNoCycles() {
        slices().matching("com.servet.mobile.core.(*)..").should().beFreeOfCycles().check(core);
    }

    @Test
    void theRulesAreNotVacuous() {
        // aynı kalıp gerçekten var olan bir bağımlılığa (Appium) uygulanınca ihlal bulmalı
        ArchRule appium = noClasses().that().resideInAPackage("com.servet.mobile.core..")
                .should().dependOnClassesThat().resideInAPackage("io.appium..");

        assertThatThrownBy(() -> appium.check(core)).isInstanceOf(AssertionError.class);
    }
}
