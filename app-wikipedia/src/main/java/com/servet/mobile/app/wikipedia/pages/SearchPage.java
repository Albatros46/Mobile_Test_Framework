package com.servet.mobile.app.wikipedia.pages;

import org.openqa.selenium.WebElement;

import com.servet.mobile.core.pages.BasePage;

import io.appium.java_client.AppiumDriver;
import io.appium.java_client.pagefactory.AndroidFindBy;

/** Arama ekranı. Yalnızca Android: Wikipedia uygulamasının iOS sürümü bu projede yok. */
public final class SearchPage extends BasePage {

    @AndroidFindBy(id = "org.wikipedia:id/search_container")
    private WebElement searchBox;

    @AndroidFindBy(id = "org.wikipedia:id/search_src_text")
    private WebElement searchInput;

    @AndroidFindBy(id = "org.wikipedia:id/page_list_item_title")
    private WebElement firstResultTitle;

    public SearchPage(AppiumDriver driver) {
        super(driver);
    }

    /** Ana ekranda girdi metin kabul etmeden önce arama kutusuna dokunmak gerekir. */
    public SearchPage open() {
        tap(searchBox);
        return this;
    }

    public SearchPage search(String query) {
        type(searchInput, query);
        return this;
    }

    public String firstResult() {
        return textOf(firstResultTitle);
    }

    public void openFirstResult() {
        tap(firstResultTitle);
    }
}
