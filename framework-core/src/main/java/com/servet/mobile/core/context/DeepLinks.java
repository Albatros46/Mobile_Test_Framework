package com.servet.mobile.core.context;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Collection;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.openqa.selenium.JavascriptExecutor;

import com.servet.mobile.core.config.Platform;

/**
 * "mobile: deepLink" komutuyla bir uygulamada URL açar. URL önce doğrulanır ve uygulama modülünün
 * verdiği şema/host izin listesine karşı denetlenir: sabit bir hedef dışına yönlendirme olmasın.
 */
public final class DeepLinks {

    private static final int MAX_URL_LENGTH = 2048;
    private static final Pattern APP_ID = Pattern.compile("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_-]*)+");

    private final JavascriptExecutor driver;
    private final Allowlist allowlist;
    private final Platform platform;

    public DeepLinks(JavascriptExecutor driver, Allowlist allowlist, Platform platform) {
        this.driver = driver;
        this.allowlist = allowlist;
        this.platform = platform;
    }

    /** Native bağlamda çalışmalıdır; komut bir intent/URL açar, sayfa gezinmesi değildir. */
    public void open(String url, String appId) {
        driver.executeScript("mobile: deepLink", arguments(url, appId, allowlist, platform));
    }

    static Map<String, Object> arguments(String url, String appId, Allowlist allowlist, Platform platform) {
        URI uri = allowlist.check(url);
        if (appId == null || !APP_ID.matcher(appId).matches()) {
            throw new IllegalArgumentException("not a valid package or bundle id: " + appId);
        }
        // Android paket adını "package", iOS paket kimliğini "bundleId" anahtarıyla bekler
        return Map.of("url", uri.toString(), platform == Platform.ANDROID ? "package" : "bundleId", appId);
    }

    /** İzin verilen şemalar ve hostlar; ikisi de boş olamaz, eşleşme büyük/küçük harfe duyarsızdır. */
    public record Allowlist(Set<String> schemes, Set<String> hosts) {

        public Allowlist {
            schemes = lower(schemes);
            hosts = lower(hosts);
            if (schemes.isEmpty() || hosts.isEmpty()) {
                throw new IllegalArgumentException("an allowlist needs at least one scheme and one host");
            }
        }

        public static Allowlist of(Collection<String> schemes, Collection<String> hosts) {
            return new Allowlist(Set.copyOf(schemes), Set.copyOf(hosts));
        }

        /** URL'yi doğrular ve ayrıştırılmış halini döndürür; hata mesajı sorgu parametrelerini içermez. */
        public URI check(String url) {
            if (url == null || url.isBlank()) {
                throw new IllegalArgumentException("url must not be blank");
            }
            if (url.length() > MAX_URL_LENGTH) {
                throw new IllegalArgumentException("url is longer than " + MAX_URL_LENGTH + " characters");
            }
            URI uri;
            try {
                uri = new URI(url);
            } catch (URISyntaxException e) {
                throw new IllegalArgumentException("not a valid URL: " + e.getReason(), e);
            }
            String scheme = uri.getScheme() == null ? null : uri.getScheme().toLowerCase(Locale.ROOT);
            if (scheme == null) {
                throw new IllegalArgumentException("URL needs a scheme");
            }
            if (!schemes.contains(scheme)) {
                throw new IllegalArgumentException("scheme '" + scheme + "' is not allowed; allowed: " + schemes);
            }
            if (uri.getUserInfo() != null) {
                throw new IllegalArgumentException("URL must not carry user info");
            }
            String host = uri.getHost() == null ? null : uri.getHost().toLowerCase(Locale.ROOT);
            if (host == null || !hosts.contains(host)) {
                throw new IllegalArgumentException("host '" + host + "' is not allowed; allowed: " + hosts);
            }
            return uri;
        }

        private static Set<String> lower(Set<String> values) {
            return values == null ? Set.of() : values.stream()
                    .filter(v -> v != null && !v.isBlank())
                    .map(v -> v.trim().toLowerCase(Locale.ROOT))
                    .collect(Collectors.toUnmodifiableSet());
        }
    }
}
