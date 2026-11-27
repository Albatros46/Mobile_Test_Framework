package com.servet.mobile.app.wikipedia;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class WikipediaDeepLinksTest {

    @Test
    void acceptsAnHttpsArticleOnAKnownHost() {
        assertThat(WikipediaDeepLinks.ALLOWLIST.check("https://en.wikipedia.org/wiki/Appium").getHost())
                .isEqualTo("en.wikipedia.org");
        assertThat(WikipediaDeepLinks.ALLOWLIST.check("https://TR.wikipedia.org/wiki/Appium").getHost())
                .isEqualTo("TR.wikipedia.org");
    }

    @Test
    void rejectsPlainHttp() {
        assertThatThrownBy(() -> WikipediaDeepLinks.ALLOWLIST.check("http://en.wikipedia.org/wiki/Appium"))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("scheme");
    }

    @Test
    void rejectsForeignAndLookAlikeHosts() {
        assertThatThrownBy(() -> WikipediaDeepLinks.ALLOWLIST.check("https://example.com/wiki/Appium"))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("host");
        assertThatThrownBy(() -> WikipediaDeepLinks.ALLOWLIST.check("https://en.wikipedia.org.evil.example/x"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> WikipediaDeepLinks.ALLOWLIST.check("https://evil.example@en.wikipedia.org/x"))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("user info");
    }

    @Test
    void rejectsOtherSchemes() {
        assertThatThrownBy(() -> WikipediaDeepLinks.ALLOWLIST.check("intent://en.wikipedia.org/wiki/Appium"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
