package com.servet.mobile.core.cloud;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.servet.mobile.core.config.Config;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Uygulamayı JVM başına bir kez BrowserStack'e yükler; her senaryo aynı bs:// url'sini alır. */
public final class AppUploader {

    static final URI UPLOAD_URL = URI.create("https://api-cloud.browserstack.com/app-automate/upload");
    private static final JsonMapper JSON = JsonMapper.builder().build();

    /** Uygulama başına önbellek: bir JVM'de birden fazla uygulama olabilir. */
    private static final Map<String, String> UPLOADED = new HashMap<>();

    /** Gerçek yükleme ile testteki sahte yüklemeyi ayıran dikiş. */
    @FunctionalInterface
    interface Uploader {
        String upload(Path app, String customId);
    }

    private AppUploader() {
    }

    /** bs:// verilmişse olduğu gibi döner; dosya yoluysa ilk çağıran yükler, diğerleri kilitte bekler. */
    public static synchronized String appUrl(Config config, String app) {
        return appUrl(config, app,
                (path, id) -> upload(HttpClient.newHttpClient(), UPLOAD_URL, config, path, id));
    }

    static synchronized String appUrl(Config config, String app, Uploader uploader) {
        if (app == null || app.isBlank()) {
            throw new IllegalStateException("No app to upload: set the 'app' config key or the app module's AppSpec");
        }
        if (app.startsWith("bs://")) {
            return app;
        }
        Path path = Path.of(app).toAbsolutePath();
        if (!Files.isRegularFile(path)) {
            throw new IllegalStateException(path + " is not a file: BrowserStack needs an .apk/.ipa/.zip or a bs:// url");
        }
        String key = path.toString();
        String cached = UPLOADED.get(key);
        if (cached == null) {
            cached = uploader.upload(path, customId(path));
            UPLOADED.put(key, cached);
        }
        return cached;
    }

    static synchronized void clearCache() {
        UPLOADED.clear();
    }

    /** -Dbrowserstack.custom.id verilmişse o, yoksa uzantısız dosya adı. */
    static String customId(Path app) {
        String id = System.getProperty("browserstack.custom.id");
        if (id != null && !id.isBlank()) {
            return id.trim();
        }
        String name = app.getFileName().toString();
        int dot = name.lastIndexOf('.');
        return dot > 0 ? name.substring(0, dot) : name;
    }

    static String upload(HttpClient client, URI url, Config config, Path app, String customId) {
        try {
            String boundary = "----upload" + UUID.randomUUID();
            HttpRequest request = HttpRequest.newBuilder(url)
                    .timeout(Duration.ofMinutes(5))
                    .header("Authorization", basicAuth(config.userName(), config.accessKey()))
                    .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                    .POST(HttpRequest.BodyPublishers.ofByteArray(multipart(boundary, app, customId)))
                    .build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() / 100 != 2) {
                // yalnızca durum: gövde veya istek başlıkları kimlik bilgilerini geri yansıtabilir
                throw new IllegalStateException("BrowserStack app upload failed: HTTP " + response.statusCode());
            }
            return parseAppUrl(response.body());
        } catch (IOException e) {
            throw new IllegalStateException("BrowserStack app upload failed: " + e.getClass().getSimpleName());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted during BrowserStack app upload");
        }
    }

    /** Yükleme yanıtından app_url okur, örn. {"app_url":"bs://abc","custom_id":"mda"}. */
    static String parseAppUrl(String body) {
        JsonNode root;
        try {
            root = JSON.readTree(body);
        } catch (RuntimeException e) {
            throw new IllegalStateException("BrowserStack upload response is not JSON");
        }
        String url = root.path("app_url").asString("");
        if (!url.startsWith("bs://")) {
            throw new IllegalStateException("BrowserStack upload response has no app_url");
        }
        return url;
    }

    static byte[] multipart(String boundary, Path app, String customId) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        String fileHeader = "--" + boundary + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\""
                + app.getFileName() + "\"\r\nContent-Type: application/octet-stream\r\n\r\n";
        out.write(fileHeader.getBytes(StandardCharsets.UTF_8));
        out.write(Files.readAllBytes(app));
        String idPart = "\r\n--" + boundary + "\r\nContent-Disposition: form-data; name=\"custom_id\"\r\n\r\n"
                + customId + "\r\n--" + boundary + "--\r\n";
        out.write(idPart.getBytes(StandardCharsets.UTF_8));
        return out.toByteArray();
    }

    private static String basicAuth(String user, String key) {
        return "Basic " + Base64.getEncoder().encodeToString((user + ":" + key).getBytes(StandardCharsets.UTF_8));
    }
}
