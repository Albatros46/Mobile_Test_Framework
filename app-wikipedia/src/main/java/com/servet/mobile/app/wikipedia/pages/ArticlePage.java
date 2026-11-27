package com.servet.mobile.app.wikipedia.pages;

import java.time.Duration;
import java.util.List;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriverException;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.WebDriverWait;

import com.servet.mobile.app.wikipedia.WikipediaApp;
import com.servet.mobile.app.wikipedia.WikipediaDeepLinks;
import com.servet.mobile.core.context.Contexts;
import com.servet.mobile.core.pages.BasePage;

import io.appium.java_client.AppiumBy;
import io.appium.java_client.AppiumDriver;
import io.appium.java_client.android.AndroidDriver;
import io.appium.java_client.pagefactory.AndroidFindBy;
import io.appium.java_client.remote.SupportsContextSwitching;

/**
 * Wikipedia makalesi. Yalnızca Android: uygulamanın iOS sürümü bu projede yok. Metin bir WebView'dadır;
 * web* adlı yöntemler WebView bağlamında koşar, çağıran onu {@link Contexts#inWebView(String)} ile açar.
 */
public final class ArticlePage extends BasePage {

    public static final String PACKAGE = WikipediaApp.PACKAGE;

    private static final Duration TOOLTIP_WITHIN = Duration.ofSeconds(3);
    // yeni sürümler başlığı h1 olarak çizer, eskileri yalnızca belge başlığını doldurur
    private static final String TITLE_SELECTOR = "h1, .mw-page-title-main";
    private static final String HEADINGS_SCRIPT = """
            return Array.from(document.querySelectorAll('h1, h2, h3'))
                .map(e => e.textContent.trim()).filter(t => t.length > 0);
            """;

    @AndroidFindBy(id = "org.wikipedia:id/page_web_view")
    private WebElement webView;

    @AndroidFindBy(id = "org.wikipedia:id/page_toolbar_button_search")
    private WebElement searchButton;

    private final Contexts contexts;

    public ArticlePage(AppiumDriver driver) {
        super(driver);
        if (!(driver instanceof SupportsContextSwitching switching)) {
            throw new IllegalStateException("The Wikipedia app is Android only; this session cannot switch contexts");
        }
        this.contexts = new Contexts(switching);
    }

    /** Derin bağlantıyı Wikipedia izin listesinden geçirerek uygulamada açar; native bağlamda çalışır. */
    public ArticlePage openDeepLink(String url) {
        WikipediaDeepLinks.forAndroid((JavascriptExecutor) driver).open(url, PACKAGE);
        return this;
    }

    /** Native taraf: makale görünümü ekranda. */
    public boolean isDisplayed() {
        return visible(webView).isDisplayed();
    }

    /** Native taraf: araç çubuğu arama düğmesi; web ziyaretinden sonra da çalışmalı. */
    public boolean isSearchButtonDisplayed() {
        return visible(searchButton).isDisplayed();
    }

    public void tapSearchButton() {
        tap(searchButton);
    }

    public List<String> contextNames() {
        return contexts.names();
    }

    /** Uygulamanın ön planda olduğu paket; derin bağlantının uygulamada kaldığını gösterir. */
    public String currentPackage() {
        return ((AndroidDriver) driver).getCurrentPackage();
    }

    /** WebView'a geçer; close() native'e döndürür. */
    public Contexts.Scope inWebView() {
        return contexts.inWebView(PACKAGE);
    }

    /** "Customize your toolbar" ipucunu, "Got it" düğmesi görünüyorsa kapatır. */
    public void dismissTooltipIfShown() {
        try {
            // ipucu geç çıkar ve her zaman olmaz
            WebElement gotIt = new WebDriverWait(driver, TOOLTIP_WITHIN).until(d ->
                    d.findElements(AppiumBy.androidUIAutomator("new UiSelector().text(\"Got it\")"))
                            .stream().findFirst().orElse(null));
            tap(gotIt);
        } catch (TimeoutException ignored) {
            // olmayan ipucu çağıranı başarısız etmemeli
        }
    }

    /** Native bağlantı önizlemesi: "Read article" sayfada kalmak yerine hedefi açar. */
    public void readArticleFromPreview() {
        WebElement readArticle = wait.until(d ->
                d.findElement(AppiumBy.androidUIAutomator("new UiSelector().text(\"Read article\")")));
        tap(readArticle);
    }

    public String webTitle() {
        List<WebElement> titles = driver.findElements(By.cssSelector(TITLE_SELECTOR));
        if (!titles.isEmpty() && !titles.get(0).getText().isBlank()) {
            return titles.get(0).getText().trim();
        }
        return documentTitle();
    }

    public String documentTitle() {
        return String.valueOf(((JavascriptExecutor) driver).executeScript("return document.title"));
    }

    @SuppressWarnings("unchecked")
    public List<String> webHeadings() {
        return (List<String>) ((JavascriptExecutor) driver).executeScript(HEADINGS_SCRIPT);
    }

    /** Href'i parçayı içeren ilk bağlantıya tıklar, örneğin "Node.js". */
    public void webFollowLink(String hrefFragment) {
        requireSafeFragment(hrefFragment);
        WebElement link = wait.until(d -> d.findElements(By.cssSelector("a[href*='" + hrefFragment + "']"))
                .stream().findFirst().orElse(null));
        // bağlantı sayfanın çok aşağısında ve ekran dışında olabilir
        ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block: 'center'})", link);
        link.click();
    }

    /**
     * Açık makalenin başlığı metni içerene kadar bekler. Makale yüklenirken WebView değiştirilir; bu yüzden
     * her yoklama yeniden girer ve eksik bağlam yalnızca "henüz değil" demektir.
     */
    public void waitForTitleContaining(String text) {
        wait.until(d -> titleQuietly().contains(text));
    }

    private String titleQuietly() {
        if (contexts.findWebView(PACKAGE).isEmpty()) {
            return "";
        }
        try (Contexts.Scope web = contexts.inWebView(PACKAGE)) {
            return webTitle();
        } catch (WebDriverException e) {
            return "";
        }
    }

    // parça CSS seçicisine girer; tırnak ve ters bölü seçiciyi bozardı
    private static void requireSafeFragment(String fragment) {
        if (fragment == null || fragment.isBlank() || fragment.matches(".*['\"\\\\\\]].*")) {
            throw new IllegalArgumentException("Link fragment must be a plain text without quotes: " + fragment);
        }
    }
}
