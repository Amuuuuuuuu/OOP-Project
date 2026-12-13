package client.http;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

/**
 * Small HTTP transport shared by the CiviTrack API classes.
 * Authentication tokens are added only when explicitly supplied.
 */
public final class ApiClient {

    private static final String DEFAULT_BASE_URL = "http://127.0.0.1:8080";

    private final HttpClient httpClient;
    private final URI baseUri;

    public ApiClient() {
        this(System.getenv().getOrDefault("CIVITRACK_API_BASE_URL", DEFAULT_BASE_URL));
    }

    public ApiClient(String baseUrl) {
        Objects.requireNonNull(baseUrl, "baseUrl must not be null");
        String normalized = baseUrl.endsWith("/")
                ? baseUrl.substring(0, baseUrl.length() - 1)
                : baseUrl;
        this.baseUri = URI.create(normalized);
        if (!"http".equalsIgnoreCase(baseUri.getScheme())
                && !"https".equalsIgnoreCase(baseUri.getScheme())) {
            throw new IllegalArgumentException("API base URL must use HTTP or HTTPS");
        }
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
    }

    public HttpResponse<String> get(String path, String bearerToken)
            throws IOException, InterruptedException {
        HttpRequest.Builder builder = request(path).GET();
        addBearerToken(builder, bearerToken);
        return httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    public CompletableFuture<HttpResponse<String>> getAsync(String path, String bearerToken) {
        HttpRequest.Builder builder = request(path).GET();
        addBearerToken(builder, bearerToken);
        return httpClient.sendAsync(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    public HttpResponse<String> postJson(String path, String jsonBody, String bearerToken)
            throws IOException, InterruptedException {
        Objects.requireNonNull(jsonBody, "jsonBody must not be null");
        HttpRequest.Builder builder = request(path)
                .header("Content-Type", "application/json; charset=utf-8")
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody));
        addBearerToken(builder, bearerToken);
        return httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    public CompletableFuture<HttpResponse<String>> postJsonAsync(
            String path, String jsonBody, String bearerToken) {
        Objects.requireNonNull(jsonBody, "jsonBody must not be null");
        HttpRequest.Builder builder = request(path)
                .header("Content-Type", "application/json; charset=utf-8")
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody));
        addBearerToken(builder, bearerToken);
        return httpClient.sendAsync(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpRequest.Builder request(String path) {
        Objects.requireNonNull(path, "path must not be null");
        if (!path.startsWith("/") || path.startsWith("//")) {
            throw new IllegalArgumentException("API path must be an absolute path on the configured host");
        }
        return HttpRequest.newBuilder(baseUri.resolve(path))
                .timeout(Duration.ofSeconds(20))
                .header("Accept", "application/json")
                .header("Cache-Control", "no-store");
    }

    private static void addBearerToken(HttpRequest.Builder builder, String token) {
        if (token != null && !token.isBlank()) {
            builder.header("Authorization", "Bearer " + token);
        }
    }

    public URI getBaseUri() {
        return baseUri;
    }
}
