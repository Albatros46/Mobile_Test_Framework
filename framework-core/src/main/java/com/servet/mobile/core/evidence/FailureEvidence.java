package com.servet.mobile.core.evidence;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Consumer;
import java.util.function.Supplier;

import org.openqa.selenium.OutputType;

import com.servet.mobile.core.config.Config;
import com.servet.mobile.core.security.Secrets;

import io.appium.java_client.AppiumDriver;
import io.appium.java_client.remote.SupportsContextSwitching;

/**
 * Başarısız bir senaryonun kanıtı: ekran görüntüsü ve sayfa kaynağı (locator hatası buradan görülür).
 * WebView bağlamında ayrıca güncel URL ve ardından native ağaç alınır. Cucumber'a bağlı değildir;
 * hook'lar capture + save çağırır. Her metin kimlik bilgilerinden arındırılır ve hiçbir hata fırlatılmaz:
 * kanıt, raporlanan asıl başarısızlığı gizlememelidir.
 */
public final class FailureEvidence {

    private static final String NATIVE_CONTEXT = "NATIVE_APP";

    private FailureEvidence() {
    }

    /**
     * Alınabilen her şey; alınamayan alan null kalır.
     *
     * @param screenshot PNG baytları
     * @param pageSource bağlamın kaynağı: native ise XML, WebView ise HTML
     * @param nativeSource yalnızca WebView'daysa native XML
     * @param url yalnızca WebView'daysa güncel sayfa adresi
     * @param problem alma sırasında oluşan sorunun tek satırlık özeti, yoksa null
     */
    public record Evidence(byte[] screenshot, String pageSource, String nativeSource, String url, String problem) {
    }

    public static Evidence capture(AppiumDriver driver, Config config) {
        // AndroidDriver ve IOSDriver bağlam değiştirebilir; başka sürücü her zaman native sayılır
        SupportsContextSwitching switching = driver instanceof SupportsContextSwitching s ? s : null;
        return capture(() -> driver.getScreenshotAs(OutputType.BYTES),
                () -> switching == null ? NATIVE_CONTEXT : switching.getContext(), driver::getPageSource,
                driver::getCurrentUrl, name -> switching.context(name), config);
    }

    /** Sürücüden bağımsız çekirdek; cihaz olmadan test edilebilsin diye ayrıdır. */
    static Evidence capture(Supplier<byte[]> screenshot, Supplier<String> context, Supplier<String> source,
            Supplier<String> currentUrl, Consumer<String> switchContext, Config config) {
        byte[] png = null;
        String page = null;
        String nativeXml = null;
        String url = null;
        String problem = null;
        try {
            png = screenshot.get();
            boolean web = String.valueOf(context.get()).startsWith("WEBVIEW");
            page = Secrets.redact(source.get(), config);
            if (web) {
                url = Secrets.strip(currentUrl.get(), config);
                switchContext.accept(NATIVE_CONTEXT);
                nativeXml = Secrets.redact(source.get(), config);
            }
        } catch (RuntimeException e) {
            problem = e.getClass().getSimpleName() + ": " + Secrets.strip(e.getMessage(), config);
        }
        return new Evidence(png, page, nativeXml, url, problem);
    }

    /** Kanıtı klasöre yazar: .png, .xml veya .html + .xml, .url.txt. Ad güvenli karakterlere indirilir. */
    public static void save(Evidence evidence, Path folder, String name) throws IOException {
        String safe = name.replaceAll("[^A-Za-z0-9._-]", "_");
        Files.createDirectories(folder);
        if (evidence.screenshot() != null) {
            Files.write(folder.resolve(safe + ".png"), evidence.screenshot());
        }
        boolean web = evidence.url() != null;
        if (evidence.pageSource() != null) {
            Files.writeString(folder.resolve(safe + (web ? ".html" : ".xml")), evidence.pageSource(),
                    StandardCharsets.UTF_8);
        }
        if (evidence.nativeSource() != null) {
            Files.writeString(folder.resolve(safe + ".xml"), evidence.nativeSource(), StandardCharsets.UTF_8);
        }
        if (web) {
            Files.writeString(folder.resolve(safe + ".url.txt"), evidence.url(), StandardCharsets.UTF_8);
        }
    }
}
