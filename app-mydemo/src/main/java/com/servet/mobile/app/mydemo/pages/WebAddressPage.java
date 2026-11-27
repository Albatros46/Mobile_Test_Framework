package com.servet.mobile.app.mydemo.pages;

import org.openqa.selenium.WebElement;

import com.servet.mobile.core.config.Platform;
import com.servet.mobile.core.pages.BasePage;
import com.servet.mobile.core.pages.OnlyOn;

import io.appium.java_client.AppiumDriver;
import io.appium.java_client.pagefactory.AndroidFindBy;

/** Uygulamanın WebView'ı açmadan önce adres sorduğu ekran. Yalnızca Android (hibrit akış orada doğrulandı). */
public final class WebAddressPage extends BasePage {

    private static final String REASON = "the WebView screen was only verified on Android";

    @OnlyOn(value = Platform.ANDROID, reason = REASON)
    @AndroidFindBy(id = AndroidIds.PREFIX + "menuIV")
    private WebElement menuButton;

    @OnlyOn(value = Platform.ANDROID, reason = REASON)
    @AndroidFindBy(uiAutomator = "new UiSelector().text(\"WebView\")")
    private WebElement webViewEntry;

    @OnlyOn(value = Platform.ANDROID, reason = REASON)
    @AndroidFindBy(id = AndroidIds.PREFIX + "urlET")
    private WebElement urlField;

    @OnlyOn(value = Platform.ANDROID, reason = REASON)
    @AndroidFindBy(id = AndroidIds.PREFIX + "goBtn")
    private WebElement goButton;

    @OnlyOn(value = Platform.ANDROID, reason = REASON)
    @AndroidFindBy(id = AndroidIds.PREFIX + "urlErrorTV")
    private WebElement urlError;

    public WebAddressPage(AppiumDriver driver) {
        super(driver);
    }

    /** Menüden WebView girişini açar; adres alanı görünene kadar bekler. */
    public WebAddressPage openFromMenu() {
        tap(menuButton);
        tap(webViewEntry);
        visible(urlField);
        return this;
    }

    public WebAddressPage enterUrl(String url) {
        type(urlField, url);
        return this;
    }

    public void tapGo() {
        tap(goButton);
    }

    public String errorText() {
        return textOf(urlError);
    }

    /** Adresi yazar, Go'ya basar ve WebView'ı tutan ekranı döndürür. */
    public WebViewPage load(String url) {
        enterUrl(url).tapGo();
        return new WebViewPage(driver);
    }
}
