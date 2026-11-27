package com.servet.mobile.app.mydemo.pages;

import java.util.List;
import java.util.Map;

import org.openqa.selenium.WebElement;

import com.servet.mobile.core.pages.BasePage;

import io.appium.java_client.AppiumBy;
import io.appium.java_client.AppiumDriver;
import io.appium.java_client.pagefactory.AndroidFindBy;
import io.appium.java_client.pagefactory.iOSXCUITFindBy;

/** Ürün listesi: iki platformda da aynı sayfa, locator'lar yan yana. */
public final class CatalogPage extends BasePage {

    @AndroidFindBy(uiAutomator = "new UiSelector().text(\"Products\")")
    @iOSXCUITFindBy(accessibility = "Catalog-screen")
    private WebElement screen;

    @AndroidFindBy(id = AndroidIds.PREFIX + "titleTV")
    @iOSXCUITFindBy(accessibility = "Product Name")
    private List<WebElement> names;

    @AndroidFindBy(id = AndroidIds.PREFIX + "priceTV")
    @iOSXCUITFindBy(accessibility = "Product Price")
    private List<WebElement> prices;

    // Android ürünü resminden, iOS bütün hücreden açar
    @AndroidFindBy(id = AndroidIds.PREFIX + "productIV")
    @iOSXCUITFindBy(accessibility = "ProductItem")
    private List<WebElement> items;

    public CatalogPage(AppiumDriver driver) {
        super(driver);
    }

    public CatalogPage waitUntilShown() {
        visible(screen);
        return this;
    }

    public List<String> productNames() {
        waitUntilShown();
        return textsOf(names, 1);
    }

    /** iOS'ta fiyat etiketinin ham değeri; uygulama onu hep "Product Price" yapar (MDA-04). */
    public String priceLabelOf(int index) {
        WebElement price = atLeast(prices, index + 1).get(index);
        return visible(price).getAttribute("label");
    }

    public String priceOf(int index) {
        WebElement price = atLeast(prices, index + 1).get(index);
        if (isAndroid()) {
            return textOf(price);
        }
        // storyboard her fiyata "Product Price" etiketi verir; tutar başka bir öznitelikte olabilir
        WebElement element = visible(price);
        String text = element.getText();
        String value = element.getAttribute("value");
        String label = element.getAttribute("label");
        for (String candidate : List.of(text, value, label)) {
            if (candidate != null && candidate.startsWith("$")) {
                return candidate;
            }
        }
        throw new IllegalStateException("iOS does not expose the catalog price: text=" + text
                + ", value=" + value + ", label=" + label + ", name=" + element.getAttribute("name"));
    }

    public ProductPage openProduct(int index) {
        tapCard(index);
        return new ProductPage(driver).waitUntilShown();
    }

    /** Detay sayfası beklemeden karta dokunur; sayfa açmayabilecek dokunuşlar için. */
    public void tapCard(int index) {
        waitUntilShown();
        tap(atLeast(items, index + 1).get(index));
    }

    /** Tam bu adlı kart görünene kadar kaydırır, sonra açar. */
    public ProductPage openProduct(String name) {
        tapCard(name);
        return new ProductPage(driver).waitUntilShown();
    }

    /** Tam bu adlı kart görünene kadar kaydırır ve detay sayfasını beklemeden dokunur. */
    public void tapCard(String name) {
        waitUntilShown();
        // ad locator metnine girer; tırnak onu bozardı
        if (name.contains("\"") || name.contains("'")) {
            throw new IllegalArgumentException("Product name must not contain quotes: " + name);
        }
        if (isAndroid()) {
            // başlığa dokunmak ürünü açmadı, bu yüzden yanındaki resme dokunulur
            String title = "new UiSelector().resourceId(\"" + AndroidIds.PREFIX + "titleTV\")"
                    + ".text(\"" + name + "\")";
            visible(AppiumBy.androidUIAutomator(
                    "new UiScrollable(new UiSelector().scrollable(true)).scrollIntoView(" + title + ")"));
            tap(visible(AppiumBy.androidUIAutomator(
                    title + ".fromParent(new UiSelector().resourceId(\"" + AndroidIds.PREFIX + "productIV\"))")));
        } else {
            driver.executeScript("mobile: scroll",
                    Map.of("direction", "down", "predicateString", "label == '" + name + "'"));
            tap(visible(AppiumBy.iOSNsPredicateString("label == '" + name + "'")));
        }
    }
}
