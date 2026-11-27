package com.servet.mobile.core.cloud;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.servet.mobile.core.config.Config;
import com.servet.mobile.core.config.TestConfigs;
import com.sun.net.httpserver.HttpServer;

@Tag("unit")
class AppUploaderTest {

    private static final String KEY = TestConfigs.KEY;
    private static final String USER = TestConfigs.USER;
    private static final String RESPONSE =
            "{\"app_url\":\"bs://a1b2c3d4e5f6a1b2c3d4e5f6a1b2c3d4e5f6a1b2\",\"custom_id\":\"mda\"}";

    private final Config config = TestConfigs.cloud(Map.of());

    @AfterEach
    void resetCache() {
        AppUploader.clearCache();
    }

    @Test
    void appUrlIsReadFromTheUploadResponse() {
        assertThat(AppUploader.parseAppUrl(RESPONSE)).isEqualTo("bs://a1b2c3d4e5f6a1b2c3d4e5f6a1b2c3d4e5f6a1b2");
    }

    @Test
    void responsesWithoutAnAppUrlAreRejected() {
        assertThatThrownBy(() -> AppUploader.parseAppUrl("{\"error\":\"bad\"}")).hasMessageContaining("no app_url");
        assertThatThrownBy(() -> AppUploader.parseAppUrl("<html>")).hasMessageContaining("not JSON");
    }

    @Test
    void customIdIsTheFileNameWithoutExtension() {
        assertThat(AppUploader.customId(Path.of("apps", "mda-2.3.0-27.apk"))).isEqualTo("mda-2.3.0-27");
        assertThat(AppUploader.customId(Path.of("apps", "app.ipa"))).isEqualTo("app");
    }

    @Test
    void multipartCarriesTheFileAndTheCustomId(@TempDir Path dir) throws IOException {
        Path apk = Files.write(dir.resolve("app.apk"), new byte[] {1, 2, 3});

        String body = new String(AppUploader.multipart("B", apk, "mda-2.3.0-27"), StandardCharsets.ISO_8859_1);

        assertThat(body).contains("name=\"file\"; filename=\"app.apk\"", "name=\"custom_id\"", "mda-2.3.0-27")
                .endsWith("--B--\r\n");
    }

    @Test
    void uploadPostsWithBasicAuthToTheLoopbackServerAndReturnsTheAppUrl(@TempDir Path dir) throws Exception {
        Path apk = Files.write(dir.resolve("app.apk"), new byte[] {1, 2, 3});
        AtomicReference<String> auth = new AtomicReference<>();
        AtomicInteger calls = new AtomicInteger();
        HttpServer server = serve(200, RESPONSE, auth, calls);
        try {
            String url = AppUploader.upload(HttpClient.newHttpClient(), uri(server), config, apk, "mda");

            assertThat(url).startsWith("bs://");
            assertThat(calls.get()).isEqualTo(1);
            assertThat(auth.get()).startsWith("Basic ");
        } finally {
            server.stop(0);
        }
    }

    @Test
    void failedUploadReportsOnlyTheStatus(@TempDir Path dir) throws Exception {
        Path apk = Files.write(dir.resolve("app.apk"), new byte[] {1});
        HttpServer server = serve(401, "{\"error\":\"" + KEY + " " + USER + "\"}", new AtomicReference<>(),
                new AtomicInteger());
        try {
            assertThatThrownBy(() -> AppUploader.upload(HttpClient.newHttpClient(), uri(server), config, apk, "id"))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("BrowserStack app upload failed: HTTP 401");
        } finally {
            server.stop(0);
        }
    }

    @Test
    void bsUrlIsUsedAsIsWithoutUploading() {
        AtomicInteger uploads = new AtomicInteger();

        String url = AppUploader.appUrl(config, "bs://already", (path, id) -> {
            uploads.incrementAndGet();
            return "bs://never";
        });

        assertThat(url).isEqualTo("bs://already");
        assertThat(uploads.get()).isZero();
    }

    @Test
    void eachAppIsUploadedOncePerJvm(@TempDir Path dir) throws IOException {
        Path first = Files.write(dir.resolve("first.apk"), new byte[] {1});
        Path second = Files.write(dir.resolve("second.apk"), new byte[] {2});
        AtomicInteger uploads = new AtomicInteger();
        AppUploader.Uploader fake = (path, id) -> "bs://" + id + "-" + uploads.incrementAndGet();

        String a1 = AppUploader.appUrl(config, first.toString(), fake);
        String a2 = AppUploader.appUrl(config, first.toString(), fake);
        String b = AppUploader.appUrl(config, second.toString(), fake);

        assertThat(a1).isEqualTo("bs://first-1").isEqualTo(a2);
        assertThat(b).isEqualTo("bs://second-2");
        assertThat(uploads.get()).isEqualTo(2);
    }

    @Test
    void missingFileAndBlankAppFailClearly(@TempDir Path dir) {
        assertThatThrownBy(() -> AppUploader.appUrl(config, dir.resolve("none.apk").toString(), (p, i) -> "bs://x"))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("none.apk");
        assertThatThrownBy(() -> AppUploader.appUrl(config, " ", (p, i) -> "bs://x"))
                .isInstanceOf(IllegalStateException.class);
    }

    private static URI uri(HttpServer server) {
        return URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/upload");
    }

    private static HttpServer serve(int status, String body, AtomicReference<String> auth, AtomicInteger calls)
            throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/upload", exchange -> {
            calls.incrementAndGet();
            auth.set(exchange.getRequestHeaders().getFirst("Authorization"));
            exchange.getRequestBody().readAllBytes();
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
        return server;
    }
}
