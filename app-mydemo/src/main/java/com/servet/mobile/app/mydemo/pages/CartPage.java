package com.servet.mobile.app.mydemo.pages;

import java.util.List;

import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebElement;

import com.servet.mobile.core.config.Platform;
import com.servet.mobile.core.pages.BasePage;
import com.servet.mobile.core.pages.OnlyOn;

import io.appium.java_client.AppiumDriver;
import io.appium.java_client.pagefactory.AndroidFindBy;
import io.appium.java_client.pagefactory.iOSXCUITFindBy;

/** Sepet ekranı: adet metni, ürün adları, silme ve boş sepet. */
public final class CartPage extends BasePage {

    @AndroidFindBy(id = AndroidIds.PREFIX + "itemsTV")
    @iOSXCUITFindBy(iOSNsPredicate = "label MATCHES '[0-9]+ Items'") // ENDSWITH gizli "No Items" öğesini de eşliyordu
    private WebElement itemCount;

    @OnlyOn(value = Platform.IOS, reason = "iOS waits for the screen id, Android waits for the item count")
    @iOSXCUITFindBy(accessibility = "Cart-screen")
    private WebElement iosCartScreen;

    @AndroidFindBy(id = AndroidIds.PREFIX + "titleTV")
    // iOS adlarında kimlik yok: ad, "$ " ile başlayan fiyattan hemen önceki görünür metindir
    @iOSXCUITFindBy(xpath = "//XCUIElementTypeOther[@name='Cart-screen']"
            + "//XCUIElementTypeStaticText[@visible='true']"
            + "[following::XCUIElementTypeStaticText[1][starts-with(@name,'$ ')]]")
    private List<WebElement> names;

    @AndroidFindBy(id = AndroidIds.PREFIX + "removeBt")
    // bir statik metin de "Remove Item" okur, bu yüzden yalnızca düğmeler eşlenir
    @iOSXCUITFindBy(iOSClassChain = "**/XCUIElementTypeButton[`name == \"Remove Item\"`]")
    private List<WebElement> removeButtons;

    @AndroidFindBy(uiAutomator = "new UiSelector().text(\"No Items\")")
    @iOSXCUITFindBy(accessibility = "No Items")
    private WebElement noItems;

    public CartPage(AppiumDriver driver) {
        super(driver);
    }

    /** Sepet ekranı görünene kadar bekler, sonraki okuma bu ekranı görür. */
    public CartPage waitUntilShown() {
        if (isAndroid()) {
            visible(itemCount);
        } else {
            visible(iosCartScreen);
        }
        return this;
    }

    public String itemCountText() {
        return textOf(itemCount);
    }

    public List<String> productNames() {
        return textsOf(names, 1);
    }

    /** Sepette bir ürün eksilene kadar bekler, sonraki okuma değişikliği görür. */
    public void removeFirst() {
        int before = atLeast(names, 1).size();
        tap(atLeast(removeButtons, 1).get(0));
        // adları doğrudan okur: productNames() ürün bekler, boşalan sepette ise hiç ürün olmaz
        wait.until(d -> names.size() < before);
    }

    public boolean isEmpty() {
        try {
            visible(noItems);
            return true;
        } catch (TimeoutException e) {
            return false;
        }
    }
}
