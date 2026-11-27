package com.servet.mobile.app.wikipedia;

import java.util.Set;

import org.openqa.selenium.JavascriptExecutor;

import com.servet.mobile.core.config.Platform;
import com.servet.mobile.core.context.DeepLinks;
import com.servet.mobile.core.context.DeepLinks.Allowlist;

/**
 * Wikipedia'nın derin bağlantı izin listesi: yalnızca https ve bilinen Wikipedia hostları.
 * Çekirdekteki izin listesi tam host eşleşmesi yapar, joker karakter bilmez; bu yüzden diller tek tek yazılır.
 */
public final class WikipediaDeepLinks {

    public static final Allowlist ALLOWLIST = Allowlist.of(Set.of("https"),
            Set.of("en.wikipedia.org", "de.wikipedia.org", "tr.wikipedia.org"));

    private WikipediaDeepLinks() {
    }

    /** Wikipedia izin listesiyle sınırlı derin bağlantı açıcı; Wikipedia yalnızca Android'de vardır. */
    public static DeepLinks forAndroid(JavascriptExecutor driver) {
        return new DeepLinks(driver, ALLOWLIST, Platform.ANDROID);
    }
}
