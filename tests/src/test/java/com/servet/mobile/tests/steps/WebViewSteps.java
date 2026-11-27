package com.servet.mobile.tests.steps;

import static org.assertj.core.api.Assertions.assertThat;

import com.servet.mobile.app.mydemo.pages.WebAddressPage;
import com.servet.mobile.app.mydemo.pages.WebViewPage;
import com.servet.mobile.core.context.Contexts;
import com.servet.mobile.tests.support.World;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

/** My Demo App'in WebView ekranı (yalnızca Android). */
public final class WebViewSteps {

    private final World world;
    private WebAddressPage address;
    private WebViewPage webView;

    public WebViewSteps(World world) {
        this.world = world;
    }

    @Given("the WebView address screen is open")
    public void theWebViewAddressScreenIsOpen() {
        address = world.page(WebAddressPage::new).openFromMenu();
    }

    @When("I enter the address {string} and tap Go")
    public void iEnterTheAddressAndTapGo(String url) {
        address.enterUrl(url).tapGo();
    }

    @Then("the address error is {string}")
    public void theAddressErrorIs(String message) {
        assertThat(address.errorText()).isEqualTo(message);
    }

    @When("I load the address {string}")
    public void iLoadTheAddress(String url) {
        webView = address.load(url);
    }

    @Then("the web page has the title {string} and the heading {string}")
    public void theWebPageHasTheTitleAndTheHeading(String title, String heading) {
        try (Contexts.Scope web = webView.inWebView()) {
            assertThat(webView.webDocumentTitle()).isEqualTo(title);
            assertThat(webView.webHeading()).isEqualTo(heading);
        }
    }

    @Then("the app header is usable again")
    public void theAppHeaderIsUsableAgain() {
        assertThat(webView.nativeHeaderIsUsable()).as("back in native, the app's own controls are usable").isTrue();
    }
}
