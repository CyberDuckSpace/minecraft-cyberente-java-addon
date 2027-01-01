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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class GitHubTest {

    private static final Duration TIME = Duration.ofSeconds(5);

    private HttpServer server;
    private URI address;
    private GitHub client;

    @BeforeEach
    void start() throws IOException {
        this.server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        this.server.start();
        this.address = URI.create("http://127.0.0.1:" + this.server.getAddress().getPort());
        this.client = new GitHub(this.address, uri -> uri.getHost().equals("127.0.0.1"));
    }

    @AfterEach
    void stop() {
        this.client.close();
        this.server.stop(0);
    }

    private void redirect(String path, String target) {
        this.server.createContext(path, exchange -> {
            exchange.getResponseHeaders().add("Location", target);
            exchange.sendResponseHeaders(302, -1);
            exchange.close();
        });
    }

    private String failure(String path, int maxBytes, Duration time) {
        return assertThrows(IOException.class, () -> this.client.get(this.address.resolve(path), maxBytes, time))
                .getMessage();
    }

    @Test
    void knowsTheHostsOfGitHub() {
        for (String good : List.of(
                "https://github.com/a",
                "https://api.github.com/a",
                "https://release-assets.githubusercontent.com/a?b",
                "https://objects.githubusercontent.com:443/a")) {
            assertTrue(GitHub.isGitHub(URI.create(good)), good);
        }
        for (String bad : List.of(
                "http://github.com/a",
                "https://github.com.evil.example/a",
                "https://evilgithub.com/a",
                "https://evilgithubusercontent.com/a",
                "https://github.com:8443/a",
                "https://github.com@evil.example/a",
                "https://someone@github.com/a",
                "https://pages.github.io/a",
                "file:///etc/passwd",
                "//github.com/a")) {
            assertFalse(GitHub.isGitHub(URI.create(bad)), bad);
        }
    }

    @Test
    void neverOpensAnotherAddress() {
        try (GitHub real = new GitHub()) {
            IOException refused = assertThrows(IOException.class, () -> real.get(this.address, 10, TIME));
            assertEquals("Not an address of GitHub: 127.0.0.1", refused.getMessage());
        }
    }

    @Test
    void checksTheAddressAfterARedirect() {
        redirect("/away", "https://evil.example/mod.jar");
        assertEquals("Not an address of GitHub: evil.example", failure("/away", 10, TIME));
    }

    @Test
    void doesNotRunInCircles() {
        redirect("/circle", "/circle");
        assertEquals("Too many redirects from 127.0.0.1", failure("/circle", 10, TIME));
    }

    @Test
    void stopsAtTheLimit() throws IOException {
        this.server.createContext("/large", exchange -> {
            exchange.sendResponseHeaders(200, 0);
            exchange.getResponseBody().write(new byte[1000]);
            exchange.close();
        });
        assertEquals(1000, this.client.get(this.address.resolve("/large"), 1000, TIME).length);
        failure("/large", 999, TIME);
    }

    @Test
    void stopsASlowDownload() {
        this.server.createContext("/slow", exchange -> {
            exchange.sendResponseHeaders(200, 0);
            exchange.getResponseBody().write(1);
            exchange.getResponseBody().flush();
            // And nothing more comes
        });
        String message = assertTimeoutPreemptively(TIME, () -> failure("/slow", 1000, Duration.ofMillis(300)));
        assertEquals("No complete answer in time from 127.0.0.1", message);
    }

    @Test
    void saysWhatGitHubAnswered() {
        this.server.createContext("/limit", exchange -> {
            exchange.sendResponseHeaders(403, -1);
            exchange.close();
        });
        assertEquals("HTTP 403 from 127.0.0.1", failure("/limit", 10, TIME));
    }
}
