package gg.biki.mod;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;

/** All network calls are async so the render thread is never blocked. */
public final class BikiApi {
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(6)).build();
    private final String base, token;
    public BikiApi(BikiConfig c) { this.base = c.apiUrl.replaceAll("/$", ""); this.token = c.token; }

    public CompletableFuture<JsonObject> request(String method, String path, JsonObject body) {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(base + path)).timeout(Duration.ofSeconds(8)).header("Content-Type", "application/json");
        if (token != null && !token.isBlank()) b.header("Authorization", "Bearer " + token);
        b.method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body.toString()));
        return http.sendAsync(b.build(), HttpResponse.BodyHandlers.ofString()).thenApply((r) -> {
            JsonObject o = new JsonObject();
            try { o = JsonParser.parseString(r.body()).getAsJsonObject(); } catch (Exception ignored) {}
            o.addProperty("_status", r.statusCode());
            return o;
        });
    }

    /** Only paths under /assets/ of our own API, max 1 MB. */
    public CompletableFuture<byte[]> asset(String path) {
        if (!path.startsWith("/assets/") || path.contains("..")) return CompletableFuture.failedFuture(new IllegalArgumentException("bad asset path"));
        HttpRequest r = HttpRequest.newBuilder(URI.create(base + path)).timeout(Duration.ofSeconds(10)).build();
        return http.sendAsync(r, HttpResponse.BodyHandlers.ofByteArray()).thenApply((x) -> {
            if (x.statusCode() != 200 || x.body().length > 1_048_576) throw new IllegalStateException("asset " + x.statusCode());
            return x.body();
        });
    }
}
