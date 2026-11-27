package com.servet.mobile.tests.steps;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.servet.mobile.app.wikipedia.pages.ArticlePage;
import com.servet.mobile.app.wikipedia.pages.OnboardingPage;
import com.servet.mobile.core.context.Contexts;
import com.servet.mobile.tests.support.World;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

/** Wikipedia adımları: derin bağlantı ve makalenin WebView'ı (yalnızca Android). */
public final class WikipediaSteps {

    private final World world;
    private ArticlePage article;

    public WikipediaSteps(World world) {
        this.world = world;
    }

    // temiz kurulumda uygulama önce karşılama ekranını açar; her senaryo onun arkasından başlar
    @Given("the Wikipedia app is open")
    public void theWikipediaAppIsOpen() {
        world.page(OnboardingPage::new).skipIfShown();
        article = world.page(ArticlePage::new);
    }

    @When("I open the deep link {string}")
    public void iOpenTheDeepLink(String url) {
        article.openDeepLink(url);
    }

    @Then("opening the deep link {string} is refused")
    public void openingTheDeepLinkIsRefused(String url) {
        // izin listesi cihaza hiç gitmeden reddeder
        assertThatThrownBy(() -> article.openDeepLink(url)).isInstanceOf(IllegalArgumentException.class);
    }

    @Then("the article {string} is shown")
    public void theArticleIsShown(String title) {
        article.waitForTitleContaining(title);
        try (Contexts.Scope web = article.inWebView()) {
            assertThat(article.webTitle()).contains(title);
        }
    }

    @Then("the article is not titled {string}")
    public void theArticleIsNotTitled(String title) {
        try (Contexts.Scope web = article.inWebView()) {
            assertThat(article.webTitle()).doesNotContain(title);
        }
    }

    @Then("the app stays in the Wikipedia package")
    public void theAppStaysInTheWikipediaPackage() {
        assertThat(article.currentPackage()).isEqualTo(ArticlePage.PACKAGE);
    }

    @Then("the article has a heading containing {string}")
    public void theArticleHasAHeadingContaining(String text) {
        try (Contexts.Scope web = article.inWebView()) {
            assertThat(article.webHeadings()).anyMatch(heading -> heading.contains(text));
        }
    }

    @When("I follow the link {string} inside the article")
    public void iFollowTheLinkInsideTheArticle(String hrefFragment) {
        article.dismissTooltipIfShown();
        try (Contexts.Scope web = article.inWebView()) {
            // ilk başlık makale başlığıdır; sonrakiler bölüm başlıklarıdır
            assertThat(article.webHeadings()).hasSizeGreaterThan(1);
            article.webFollowLink(hrefFragment);
        }
    }

    // web tıklaması native bir önizlemeyle sürer: testin denetlediği hibrit devir budur
    @When("I read the article from the preview")
    public void iReadTheArticleFromThePreview() {
        article.dismissTooltipIfShown();
        article.readArticleFromPreview();
    }

    @Then("the native controls still work")
    public void theNativeControlsStillWork() {
        assertThat(article.contextNames()).contains("NATIVE_APP");
        assertThat(article.isSearchButtonDisplayed()).isTrue();
    }
}
