package com.servet.mobile.app.wikipedia.pages;

import java.time.Duration;

import com.servet.mobile.core.pages.BasePage;

import io.appium.java_client.AppiumBy;
import io.appium.java_client.AppiumDriver;

/** İlk açılış karşılama ekranı. Yalnızca Android: Wikipedia uygulamasının iOS sürümü bu projede yok. */
public final class OnboardingPage extends BasePage {

    // karşılama ekranı yalnızca kurulumdan sonraki ilk açılışta çıkar
    private static final Duration SHOWN_WITHIN = Duration.ofSeconds(10);

    public OnboardingPage(AppiumDriver driver) {
        super(driver);
    }

    /** İlk açılış karşılamasını atlar; gösterilmediyse false. */
    public boolean skipIfShown() {
        return tapIfShown(AppiumBy.id("org.wikipedia:id/fragment_onboarding_skip_button"), SHOWN_WITHIN);
    }
}
