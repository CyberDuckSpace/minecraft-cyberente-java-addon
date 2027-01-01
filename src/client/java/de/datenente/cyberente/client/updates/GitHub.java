/*
 * MIT License
 *
 * Copyright (c) 2025 - 2026 KeksGauner, CyberEnte
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package de.datenente.cyberente.client.updates;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Duration;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Predicate;

/**
 * Asks GitHub: only with HTTPS and only its own hosts, also after a redirect, with a limit for size and time. Says
 * nothing about the player, only which software asks.
 */
final class GitHub implements AutoCloseable {

    static final String REPOSITORY = "CyberDuckSpace/minecraft-cyberente-java-addon";

    private static final URI API = URI.create("https://api.github.com");
    private static final Set<String> HOSTS = Set.of("github.com", "api.github.com");

    /** GitHub keeps the files of releases on changing hosts below this one. */
    private static final String FILE_HOSTS = ".githubusercontent.com";

    private static final String USER_AGENT = "CyberEnte-Updater (+https://github.com/" + REPOSITORY + ")";
    private static final int OK = 200;
    private static final Set<Integer> REDIRECTS = Set.of(301, 302, 303, 307, 308);
    private static final int MAX_REDIRECTS = 5;
    private static final int RELEASES = 20;
    private static final int MAX_LIST = 4 * 1024 * 1024;
    private static final Duration LIST_TIME = Duration.ofSeconds(20);

    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();

    private final URI api;
    private final Predicate<URI> allowed;

    GitHub() {
        this(API, GitHub::isGitHub);
    }

    /** For tests. */
    GitHub(URI api, Predicate<URI> allowed) {
        this.api = api;
        this.allowed = allowed;
    }

    static boolean isGitHub(URI uri) {
        if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null) return false;
        boolean isUsualPort = uri.getPort() == -1 || uri.getPort() == 443;
        String host = uri.getHost().toLowerCase(Locale.ROOT);
        return isUsualPort && uri.getUserInfo() == null && (HOSTS.contains(host) || host.endsWith(FILE_HOSTS));
    }

    /** The newest releases as JSON. */
    byte[] releases() throws IOException {
        return get(this.api.resolve("/repos/" + REPOSITORY + "/releases?per_page=" + RELEASES), MAX_LIST, LIST_TIME);
    }

    /** @param time for everything together, also the redirects */
    byte[] get(URI start, int maxBytes, Duration time) throws IOException {
        long end = System.nanoTime() + time.toNanos();
        URI uri = start;
        for (int hop = 0; hop <= MAX_REDIRECTS; hop++) {
            if (!this.allowed.test(uri)) throw new IOException("Not an address of GitHub: " + uri.getHost());
            HttpResponse<byte[]> response = send(uri, maxBytes, end - System.nanoTime());
            if (response.statusCode() == OK) return response.body();
            Optional<String> location = response.headers().firstValue("Location");
            if (!REDIRECTS.contains(response.statusCode()) || location.isEmpty()) {
                throw new IOException("HTTP " + response.statusCode() + " from " + uri.getHost());
            }
            try {
                uri = uri.resolve(location.get());
            } catch (IllegalArgumentException e) {
                throw new IOException("Broken redirect from " + uri.getHost(), e);
            }
        }
        throw new IOException("Too many redirects from " + start.getHost());
    }

    private HttpResponse<byte[]> send(URI uri, int maxBytes, long nanos) throws IOException {
        HttpRequest request =
                HttpRequest.newBuilder(uri).header("User-Agent", USER_AGENT).build();
        CompletableFuture<HttpResponse<byte[]>> answer =
                this.client.sendAsync(request, BodyHandlers.limiting(BodyHandlers.ofByteArray(), maxBytes));
        try {
            return answer.get(nanos, TimeUnit.NANOSECONDS);
        } catch (TimeoutException e) {
            throw new IOException("No complete answer in time from " + uri.getHost(), e);
        } catch (ExecutionException e) {
            throw new IOException("No answer from " + uri.getHost() + ": " + e.getCause(), e.getCause());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted", e);
        } finally {
            // Ends the transfer if it is still going
            answer.cancel(true);
        }
    }

    @Override
    public void close() {
        this.client.shutdownNow();
    }
}
