package com.servet.mobile.app.mydemo.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebElement;

import com.servet.mobile.app.mydemo.MyDemoApp;
import com.servet.mobile.core.config.Platform;
import com.servet.mobile.core.context.Contexts;
import com.servet.mobile.core.pages.BasePage;
import com.servet.mobile.core.pages.OnlyOn;

import io.appium.java_client.AppiumDriver;
import io.appium.java_client.pagefactory.AndroidFindBy;
import io.appium.java_client.remote.SupportsContextSwitching;

/**
 * WebView'lı ekran. Yalnızca Android. nativeHeaderIsUsable() native'dir; web* yöntemleri WebView
 * bağlamında koşar, çağıran onu Contexts#inWebView ile açar.
 */
public final class WebViewPage extends BasePage {

    @OnlyOn(value = Platform.ANDROID, reason = "the WebView screen was only verified on Android")
    @AndroidFindBy(id = AndroidIds.PREFIX + "menuIV")
    private WebElement menuButton;

    private final Contexts contexts;

    public WebViewPage(AppiumDriver driver) {
        super(driver);
        if (!(driver instanceof SupportsContextSwitching switching)) {
            throw new IllegalStateException("The WebView screen is Android only; this session cannot switch contexts");
        }
        this.contexts = new Contexts(switching);
    }

    /** WebView bağlamına geçer; close() native'e döndürür. */
    public Contexts.Scope inWebView() {
        return contexts.inWebView(MyDemoApp.ANDROID_PACKAGE);
    }

    /** WebView düğümü bağlam geçişinden sonra yok olur; kullanılabilir kalan başlıktır. */
    public boolean nativeHeaderIsUsable() {
        return visible(menuButton).isDisplayed();
    }

    public String webDocumentTitle() {
        return String.valueOf(((JavascriptExecutor) driver).executeScript("return document.title"));
    }

    /** Sayfa ilk h1'ini çizene kadar bekler, sonra metnini döndürür. */
    public String webHeading() {
        return wait.until(d -> d.findElements(By.tagName("h1")).stream().findFirst().orElse(null)).getText();
    }
}
