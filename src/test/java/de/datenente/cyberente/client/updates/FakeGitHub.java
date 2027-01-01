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

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** GitHub on this computer, with signed releases. Files come after a redirect, as on the real one. */
final class FakeGitHub implements AutoCloseable {

    final TestSigner signer = new TestSigner();

    /** What was asked for, and the headers of the last question. */
    final List<String> asked = new CopyOnWriteArrayList<>();

    final Map<String, List<String>> headers = new ConcurrentHashMap<>();

    private final HttpServer server;
    private final Map<String, byte[]> contents = new ConcurrentHashMap<>();
    private final List<FakeRelease> releases = new ArrayList<>();

    FakeGitHub() throws IOException {
        this.server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        this.server.createContext("/", this::answer);
        this.server.start();
    }

    URI address() {
        return URI.create("http://127.0.0.1:" + this.server.getAddress().getPort());
    }

    /** A client that only knows this server. */
    GitHub client() {
        return new GitHub(
                address(), uri -> uri.getPort() == this.server.getAddress().getPort());
    }

    FakeRelease release(String version) {
        FakeRelease release = new FakeRelease(version);
        this.releases.add(release);
        return release;
    }

    byte[] json() {
        JsonArray all = new JsonArray();
        this.releases.forEach(release -> all.add(release.json()));
        return all.toString().getBytes(StandardCharsets.UTF_8);
    }

    private void answer(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        this.asked.add(path);
        this.headers.clear();
        this.headers.putAll(exchange.getRequestHeaders());
        byte[] content = path.endsWith("/releases") ? json() : this.contents.get(path);
        if (content != null && path.startsWith("/download/")) {
            exchange.getResponseHeaders().add("Location", path.replaceFirst("/download/", "/storage/"));
            exchange.sendResponseHeaders(302, -1);
        } else if (content == null) {
            exchange.sendResponseHeaders(404, -1);
        } else {
            exchange.sendResponseHeaders(200, content.length);
            exchange.getResponseBody().write(content);
        }
        exchange.close();
    }

    @Override
    public void close() {
        this.server.stop(0);
    }

    /** The mod as a file that only has its {@code fabric.mod.json}. */
    static byte[] mod(String metadata) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
            zip.putNextEntry(new ZipEntry("fabric.mod.json"));
            zip.write(metadata.getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        return bytes.toByteArray();
    }

    static String metadata(String id, String version, String minecraft) {
        return """
                {"id": "%s", "version": "%s", "depends": {"minecraft": "~%s", "fabricloader": ">=0.20.1", "java": ">=25"}}""".formatted(id, version, minecraft);
    }

    /** Everything is right at first, the tests break one thing. */
    final class FakeRelease {

        final String tag;
        final String fileName;
        final Map<String, byte[]> files = new LinkedHashMap<>();
        boolean prerelease;
        String body = "";

        private FakeRelease(String version) {
            this.tag = "v" + version;
            this.fileName = "CyberEnte-fabric-" + version + "-mc26.3.jar";
            file(this.fileName, mod(metadata("cyberente", version, "26.3")));
            sign();
        }

        FakeRelease file(String name, byte[] content) {
            this.files.put(name, content);
            return this;
        }

        FakeRelease without(String name) {
            this.files.remove(name);
            return this;
        }

        /** With the checksums of the files that are there now. */
        FakeRelease sign() {
            return sign(FakeGitHub.this.signer, GitHub.REPOSITORY, this.tag);
        }

        FakeRelease sign(TestSigner signer, String repository, String tag) {
            StringBuilder sums = new StringBuilder();
            this.files.forEach((name, content) -> {
                if (!name.startsWith(Release.SUMS)) {
                    sums.append(ModSwap.sha256(content))
                            .append("  ")
                            .append(name)
                            .append("\n");
                }
            });
            byte[] bytes = sums.toString().getBytes(StandardCharsets.UTF_8);
            file(Release.SUMS, bytes);
            return file(Release.SIGNATURE, signer.sign(repository, tag, bytes).getBytes(StandardCharsets.UTF_8));
        }

        private JsonObject json() {
            JsonObject json = new JsonObject();
            json.addProperty("tag_name", this.tag);
            json.addProperty("draft", false);
            json.addProperty("prerelease", this.prerelease);
            json.addProperty("body", this.body);
            JsonArray assets = new JsonArray();
            this.files.forEach((name, content) -> {
                String path = this.tag + "/" + name;
                FakeGitHub.this.contents.put("/download/" + path, content);
                FakeGitHub.this.contents.put("/storage/" + path, content);
                JsonObject asset = new JsonObject();
                asset.addProperty("name", name);
                asset.addProperty("browser_download_url", address() + "/download/" + path);
                assets.add(asset);
            });
            json.add("assets", assets);
            return json;
        }
    }
}
