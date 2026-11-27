package com.servet.mobile.app.mydemo.pages;

import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebElement;

import com.servet.mobile.core.config.Platform;
import com.servet.mobile.core.pages.BasePage;
import com.servet.mobile.core.pages.OnlyOn;

import io.appium.java_client.AppiumBy;
import io.appium.java_client.AppiumDriver;
import io.appium.java_client.pagefactory.AndroidFindBy;

/** Giriş ekranı. Yalnızca Android: iOS giriş akışı hiç doğrulanmadı, bu yüzden iOS locator'ı yok. */
public final class LoginPage extends BasePage {

    private static final String REASON = "the iOS login flow was never verified, so it has no locators";

    @OnlyOn(value = Platform.ANDROID, reason = REASON)
    @AndroidFindBy(id = AndroidIds.PREFIX + "menuIV")
    private WebElement menuButton;

    @OnlyOn(value = Platform.ANDROID, reason = REASON)
    @AndroidFindBy(uiAutomator = "new UiSelector().text(\"Log In\")")
    private WebElement logInMenuItem;

    @OnlyOn(value = Platform.ANDROID, reason = REASON)
    @AndroidFindBy(id = AndroidIds.PREFIX + "nameET")
    private WebElement username;

    @OnlyOn(value = Platform.ANDROID, reason = REASON)
    @AndroidFindBy(id = AndroidIds.PREFIX + "passwordET")
    private WebElement password;

    @OnlyOn(value = Platform.ANDROID, reason = REASON)
    @AndroidFindBy(id = AndroidIds.PREFIX + "loginBtn")
    private WebElement loginButton;

    public LoginPage(AppiumDriver driver) {
        super(driver);
    }

    public LoginPage openFromMenu() {
        tap(menuButton);
        tap(logInMenuItem);
        visible(loginButton);
        return this;
    }

    public void logIn(String user, String pass) {
        type(username, user);
        type(password, pass);
        tap(loginButton);
    }

    /** Mesaj ekranda ise true; metne göre eşlenir, hangi alanın gösterdiğine bağlı değildir. */
    public boolean showsMessage(String message) {
        requireNoQuote(message);
        try {
            visible(AppiumBy.androidUIAutomator("new UiSelector().text(\"" + message + "\")"));
            return true;
        } catch (TimeoutException e) {
            return false;
        }
    }

    /** Giriş yapmış kullanıcı menüde "Log In" yerine "Log Out" görür. */
    public boolean isLoggedIn() {
        try {
            tap(menuButton);
            visible(AppiumBy.androidUIAutomator("new UiSelector().text(\"Log Out\")"));
            return true;
        } catch (TimeoutException e) {
            return false;
        }
    }

    // metin locator dizisine girer; tırnak onu bozardı
    private static void requireNoQuote(String text) {
        if (text.contains("\"")) {
            throw new IllegalArgumentException("Message must not contain quotes: " + text);
        }
    }
}
