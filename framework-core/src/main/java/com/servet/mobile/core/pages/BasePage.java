package com.servet.mobile.core.pages;

import java.time.Duration;
import java.util.List;

import org.openqa.selenium.By;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.WebDriverWait;

import com.servet.mobile.core.config.Config;

import io.appium.java_client.AppiumBy;
import io.appium.java_client.AppiumDriver;
import io.appium.java_client.InteractsWithApps;
import io.appium.java_client.appmanagement.ApplicationState;
import io.appium.java_client.android.AndroidDriver;
import io.appium.java_client.pagefactory.AppiumFieldDecorator;
import io.appium.java_client.support.PageFactory;

/** Tüm sayfa nesnelerinin tabanı: beklemeler, stale-element yeniden denemesi ve Android ANR kapatma. */
public abstract class BasePage {

    protected final AppiumDriver driver;
    protected final WebDriverWait wait;

    protected BasePage(AppiumDriver driver) {
        this(driver, Config.current().waitTime());
    }

    protected BasePage(AppiumDriver driver, Duration timeout) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, timeout);
        this.wait.ignoring(StaleElementReferenceException.class);
        PageFactory.initElements(new AppiumFieldDecorator(driver, Duration.ZERO), this);
    }

    protected boolean isAndroid() {
        return driver instanceof AndroidDriver;
    }

    protected WebElement visible(WebElement element) {
        return wait.until(d -> {
            dismissNotResponding();
            return element.isDisplayed() ? element : null;
        });
    }

    protected WebElement visible(By locator) {
        return wait.until(d -> {
            dismissNotResponding();
            return d.findElements(locator).stream().filter(WebElement::isDisplayed).findFirst().orElse(null);
        });
    }

    protected void tap(WebElement element) {
        visible(element).click();
    }

    /** getText beklemenin içinde çalışır; yeniden çizim okumadan önce öğeyi stale yapamaz. */
    protected String textOf(WebElement element) {
        return wait.until(d -> {
            dismissNotResponding();
            try {
                return element.isDisplayed() ? element.getText() : null;
            } catch (StaleElementReferenceException e) {
                return null; // bekleme bu istisnayı yok saymasa bile yeniden dene
            }
        });
    }

    /** Boyut ve metinler tek beklemede okunur; yeniden çizim arada listeyi stale yapamaz. */
    protected List<String> textsOf(List<WebElement> elements, int atLeast) {
        return wait.until(d -> {
            dismissNotResponding();
            try {
                List<String> texts = elements.stream().map(WebElement::getText).toList();
                // liste okunurken küçülebilir, bu yüzden sayı toplananlar üzerinden denetlenir
                return texts.size() >= atLeast ? texts : null;
            } catch (StaleElementReferenceException e) {
                return null; // bekleme bu istisnayı yok saymasa bile yeniden dene
            }
        });
    }

    /** Liste en az count öğe tutana kadar bekler, sonra onu döndürür. */
    protected List<WebElement> atLeast(List<WebElement> elements, int count) {
        wait.until(d -> {
            dismissNotResponding();
            return elements.size() >= count;
        });
        return elements;
    }

    /** Arama, temizleme ve yazma tek beklemeyi paylaşır; sendKeys öncesi yeniden çizim yeniden denenir. */
    protected void type(WebElement field, String text) {
        wait.until(d -> {
            dismissNotResponding();
            try {
                if (!field.isDisplayed()) {
                    return null;
                }
                field.clear();
                if (!text.isEmpty()) { // boş girdi "alanı boş bırak" demektir
                    field.sendKeys(text);
                }
                return true;
            } catch (StaleElementReferenceException e) {
                return null; // bekleme bu istisnayı yok saymasa bile yeniden dene
            }
        });
    }

    /** Öğe süre içinde görünürse dokunur; görünmezse hata atmadan false döner (ilk açılış ekranları gibi). */
    protected boolean tapIfShown(By locator, Duration timeout) {
        try {
            new WebDriverWait(driver, timeout).until(d -> {
                dismissNotResponding();
                return d.findElements(locator).stream().filter(WebElement::isDisplayed).findFirst().orElse(null);
            }).click();
            return true;
        } catch (TimeoutException e) {
            return false;
        }
    }

    /** Uygulama ön planı terk edene kadar bekler; süre dolarken hâlâ öndeyse false. */
    public boolean appLeftForeground(String appId) {
        try {
            wait.until(d -> ((InteractsWithApps) driver).queryAppState(appId)
                    != ApplicationState.RUNNING_IN_FOREGROUND);
            return true;
        } catch (TimeoutException e) {
            return false;
        }
    }

    // yük altındaki Android emülatörü her uygulamanın üstüne "yanıt vermiyor" penceresi koyar; Wait düğmesi kapatır
    protected void dismissNotResponding() {
        if (!isAndroid()) {
            return;
        }
        List<WebElement> dialogs = driver.findElements(AppiumBy.id("android:id/aerr_wait"));
        if (!dialogs.isEmpty()) {
            dialogs.get(0).click();
        }
    }
}
