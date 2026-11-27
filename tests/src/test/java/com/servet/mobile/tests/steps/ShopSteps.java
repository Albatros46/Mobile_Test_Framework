package com.servet.mobile.tests.steps;

import static org.assertj.core.api.Assertions.assertThat;

import com.servet.mobile.app.mydemo.MyDemoApp;
import com.servet.mobile.app.mydemo.pages.CartPage;
import com.servet.mobile.app.mydemo.pages.CatalogPage;
import com.servet.mobile.app.mydemo.pages.ProductPage;
import com.servet.mobile.tests.support.World;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

/** Katalog, ürün ve sepet adımları; yalnızca sayfa nesneleri üzerinden. */
public final class ShopSteps {

    private final World world;
    private CatalogPage catalog;
    private ProductPage product;
    private CartPage cart;
    private String firstProductName;
    private String firstProductPrice;

    public ShopSteps(World world) {
        this.world = world;
    }

    @Given("the My Demo catalog is shown")
    public void theCatalogIsShown() {
        catalog = world.page(CatalogPage::new).waitUntilShown();
    }

    @Then("the catalog lists more than one product")
    public void theCatalogListsMoreThanOneProduct() {
        assertThat(catalog.productNames()).hasSizeGreaterThan(1);
    }

    @Then("the first product name starts with {string}")
    public void theFirstProductNameStartsWith(String prefix) {
        // iOS adın sonuna " - Black" ekler; önek iki platformda da tutar
        assertThat(catalog.productNames().get(0)).startsWith(prefix);
    }

    @When("I open the first product")
    public void iOpenTheFirstProduct() {
        firstProductName = catalog.productNames().get(0);
        product = catalog.openProduct(0);
    }

    @When("I note the price of the first product and open it")
    public void iNoteThePriceAndOpenTheFirstProduct() {
        firstProductName = catalog.productNames().get(0);
        firstProductPrice = catalog.priceOf(0);
        product = catalog.openProduct(0);
    }

    @Then("the product page shows the name of the first product")
    public void theProductPageShowsTheNameOfTheFirstProduct() {
        assertThat(product.name()).isEqualTo(firstProductName);
    }

    @Then("the product page shows the noted price")
    public void theProductPageShowsTheNotedPrice() {
        assertThat(product.price()).isEqualTo(firstProductPrice);
    }

    @When("I increase the quantity")
    public void iIncreaseTheQuantity() {
        product.increase();
    }

    @When("I decrease the quantity")
    public void iDecreaseTheQuantity() {
        product.decrease();
    }

    @Then("the quantity is {int}")
    public void theQuantityIs(int expected) {
        assertThat(product.quantity()).isEqualTo(expected);
    }

    @When("I add the product to the cart")
    public void iAddTheProductToTheCart() {
        product.addToCart();
    }

    @When("I open the cart")
    public void iOpenTheCart() {
        cart = product.openCart();
    }

    @Then("the cart contains the first product")
    public void theCartContainsTheFirstProduct() {
        assertThat(cart.productNames()).containsExactly(firstProductName);
    }

    @Then("the cart shows {string}")
    public void theCartShows(String text) {
        assertThat(cart.itemCountText()).isEqualTo(text);
    }

    @When("I remove the product from the cart")
    public void iRemoveTheProductFromTheCart() {
        cart.removeFirst();
    }

    @Then("the cart is empty")
    public void theCartIsEmpty() {
        assertThat(cart.isEmpty()).as("the cart shows \"No Items\"").isTrue();
    }

    // bilinen hata MDA-03: Android'de ilk kart dışındaki karta dokunmak uygulamayı çökertir
    @When("I tap the catalog card {string}")
    public void iTapTheCatalogCard(String name) {
        catalog.tapCard(name);
    }

    @Then("the My Demo app is no longer in the foreground")
    public void theAppIsNoLongerInTheForeground() {
        assertThat(catalog.appLeftForeground(MyDemoApp.ANDROID_PACKAGE))
                .as("MDA-03: the app leaves the foreground after the tap").isTrue();
    }

    // bilinen hata MDA-04: iOS fiyat etiketine tutar yerine "Product Price" yazar
    @Then("the label of the first catalog price is {string}")
    public void theLabelOfTheFirstCatalogPriceIs(String label) {
        assertThat(catalog.priceLabelOf(0)).as("MDA-04: the amount is absent from the accessibility tree")
                .isEqualTo(label);
    }
}
