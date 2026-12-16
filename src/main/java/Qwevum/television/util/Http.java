package Qwevum.television.util;

import net.dv8tion.jda.api.utils.data.DataObject;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;

public final class Http {
    private static final HttpClient CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    private Http() {}

    /** Thrown (inside a CompletionException) when the server answers with a non-2xx status. */
    public static final class StatusException extends IllegalStateException {
        private final int status;

        public StatusException(int status, String url) {
            super("HTTP " + status + " from " + url);
            this.status = status;
        }

        public int status() {
            return status;
        }
    }

    /** The HTTP status of a failed {@link #getJson} call, or -1 if it failed some other way (timeout, bad JSON). */
    public static int statusOf(Throwable error) {
        Throwable cause = error;

        while (cause != null) {
            if (cause instanceof StatusException e) {
                return e.status();
            }

            cause = cause.getCause();
        }

        return -1;
    }

    /** Fetches a URL and parses the body as JSON. Fails if the status isn't 2xx. */
    public static CompletableFuture<DataObject> getJson(String url) {
        return get(url, "Television Discord Bot").thenApply(DataObject::fromJson);
    }

    /** Fetches a URL as text, naming the bot with the given User-Agent. Fails if the status isn't 2xx. */
    public static CompletableFuture<String> get(String url, String userAgent) {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(10))
                .header("User-Agent", userAgent)
                .header("Accept", "application/json")
                .build();

        return CLIENT.sendAsync(request, HttpResponse.BodyHandlers.ofString()).thenApply((response) -> {
            if (response.statusCode() / 100 != 2) {
                throw new StatusException(response.statusCode(), url);
            }

            return response.body();
        });
    }
}
