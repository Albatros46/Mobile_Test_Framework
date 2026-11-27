package com.servet.mobile.app.mydemo.pages;

import java.util.List;
import java.util.regex.Pattern;

import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebElement;

import com.servet.mobile.core.config.Platform;
import com.servet.mobile.core.pages.BasePage;
import com.servet.mobile.core.pages.OnlyOn;

import io.appium.java_client.AppiumBy;
import io.appium.java_client.AppiumDriver;
import io.appium.java_client.pagefactory.AndroidFindBy;
import io.appium.java_client.pagefactory.iOSXCUITFindBy;

/** Ürün detayı: ad, fiyat, adet ve sepete ekleme. */
public final class ProductPage extends BasePage {

    private static final Pattern INTEGER = Pattern.compile("\\d+");
    private static final int STALE_RETRIES = 3;

    @OnlyOn(value = Platform.ANDROID, reason = "Android shows the name in its own text view")
    @AndroidFindBy(id = AndroidIds.PREFIX + "productTV")
    private WebElement androidName;

    // iOS ada kimlik vermez: ad bu ekranın ilk statik metnidir, bkz. name()
    @OnlyOn(value = Platform.IOS, reason = "the screen has an accessibility id, the name has none")
    @iOSXCUITFindBy(accessibility = "ProductDetails-screen")
    private WebElement iosDetailsScreen;

    @AndroidFindBy(id = AndroidIds.PREFIX + "priceTV")
    @iOSXCUITFindBy(accessibility = "Price")
    private WebElement priceLabel;

    @AndroidFindBy(id = AndroidIds.PREFIX + "noTV")
    @iOSXCUITFindBy(accessibility = "Amount")
    private WebElement quantityLabel;

    @AndroidFindBy(id = AndroidIds.PREFIX + "plusIV")
    @iOSXCUITFindBy(accessibility = "AddPlus Icons")
    private WebElement plusButton;

    @AndroidFindBy(id = AndroidIds.PREFIX + "minusIV")
    @iOSXCUITFindBy(accessibility = "SubtractMinus Icons")
    private WebElement minusButton;

    @AndroidFindBy(id = AndroidIds.PREFIX + "cartBt")
    @iOSXCUITFindBy(accessibility = "AddToCart")
    private WebElement addToCartButton;

    @AndroidFindBy(id = AndroidIds.PREFIX + "cartIV")
    @iOSXCUITFindBy(accessibility = "Cart-tab-item")
    private WebElement cartIcon;

    @OnlyOn(value = Platform.IOS, reason = "iOS has a tab bar; Android goes back through the app menu")
    @iOSXCUITFindBy(accessibility = "Catalog-tab-item")
    private WebElement catalogTab;

    @OnlyOn(value = Platform.ANDROID, reason = "iOS has no header menu")
    @AndroidFindBy(id = AndroidIds.PREFIX + "menuIV")
    private WebElement androidMenuButton;

    @OnlyOn(value = Platform.ANDROID, reason = "entry of the header menu that opens the catalog")
    @AndroidFindBy(uiAutomator = "new UiSelector().text(\"Catalog\")")
    private WebElement androidCatalogMenuItem;

    public ProductPage(AppiumDriver driver) {
        super(driver);
    }

    public String name() {
        if (isAndroid()) {
            return textOf(androidName);
        }
        // ekran başlığı ve fiyat olmayan ilk statik metin; okuma yeniden çizimde stale olabilir
        return wait.until(d -> {
            try {
                return visible(iosDetailsScreen)
                        .findElements(AppiumBy.className("XCUIElementTypeStaticText"))
                        .stream()
                        .map(WebElement::getText)
                        .filter(text -> !"Products".equals(text) && !text.startsWith("$"))
                        .findFirst()
                        .orElseThrow(() -> new NoSuchElementException("no product name on the details screen"));
            } catch (StaleElementReferenceException e) {
                return null;
            }
        });
    }

    public String price() {
        return textOf(priceLabel);
    }

    public int quantity() {
        return Integer.parseInt(textOf(quantityLabel).trim());
    }

    /** Adet değişene kadar bekler, sonraki okuma yeni değeri görür. */
    public void increase() {
        changeQuantity(plusButton);
    }

    public void decrease() {
        changeQuantity(minusButton);
    }

    /** Detay ekranı görünene kadar bekler; dokunuşlar önceki ekrana değil buraya düşer. */
    public ProductPage waitUntilShown() {
        if (isAndroid()) {
            visible(androidName);
            visible(addToCartButton);
        } else {
            visible(iosDetailsScreen);
        }
        return this;
    }

    /** Sepet rozeti beklenen sayıyı gösterene kadar bekler, böylece ekleme doğrulanır. */
    public void addToCart() {
        int expected = cartCount() + quantity();
        tap(addToCartButton);
        wait.until(d -> cartCount() == expected);
    }

    public CartPage openCart() {
        tap(cartIcon);
        return new CartPage(driver).waitUntilShown();
    }

    public CatalogPage backToCatalog() {
        if (isAndroid()) {
            // sistem geri tuşu bu ekrandan uygulamayı terk ettirirdi
            tap(androidMenuButton);
            tap(androidCatalogMenuItem);
        } else {
            tap(catalogTab);
        }
        return new CatalogPage(driver).waitUntilShown();
    }

    private void changeQuantity(WebElement button) {
        int before = quantity();
        tap(button);
        wait.until(d -> quantity() != before);
    }

    /** Sepet rozeti; rozet yoksa 0. findElements kullanır, yokluk hata atmaz; stale okuma yeniden denenir. */
    private int cartCount() {
        for (int attempt = 1; ; attempt++) {
            try {
                return readCartCount();
            } catch (StaleElementReferenceException e) {
                if (attempt >= STALE_RETRIES) {
                    throw e;
                }
            }
        }
    }

    private int readCartCount() {
        if (isAndroid()) {
            List<WebElement> badges = driver.findElements(AppiumBy.id(AndroidIds.PREFIX + "cartTV"));
            return badges.isEmpty() ? 0 : parseCount(badges.get(0).getText());
        }
        // rozet sepet sekmesi düğmesinin içinde değil ve kimliği yok; simgesinin yanında bulunur,
        // adı sayıdır. Simge seçili sekmeye göre Gray veya Green olur.
        List<WebElement> badges = driver.findElements(AppiumBy.xpath(
                "//XCUIElementTypeImage[contains(@name,'RoundView Icons')]/following-sibling::XCUIElementTypeStaticText"));
        for (WebElement badge : badges) {
            String name = badge.getAttribute("name");
            if (name != null && INTEGER.matcher(name).matches()) {
                return Integer.parseInt(name);
            }
        }
        return 0;
    }

    private static int parseCount(String text) {
        return text == null || text.isBlank() ? 0 : Integer.parseInt(text.trim());
    }
}
