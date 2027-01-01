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

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.annotations.SerializedName;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.VersionParsingException;
import net.fabricmc.loader.api.metadata.version.VersionPredicate;
import org.jspecify.annotations.Nullable;

/**
 * A release on GitHub with a file for the Minecraft that runs.
 *
 * @param fileName of the mod
 * @param files all files by their name
 * @param changes what is new, for the window; nobody signed it
 */
record Release(String tag, Version version, String fileName, Map<String, URI> files, List<String> changes) {

    static final String SUMS = "SHA256SUMS.txt";
    static final String SIGNATURE = SUMS + ".sig";

    /** Names the release without asking GitHub for it, so no address from the answer is opened. */
    private static final String PAGE = "https://github.com/" + GitHub.REPOSITORY + "/releases/tag/";

    /** Not for versions with a suffix: they are for testing. */
    private static final Pattern TAG = Pattern.compile("v(\\d+\\.\\d+\\.\\d+)");

    /** What {@code build.gradle} calls the file. */
    private static final Pattern FILE =
            Pattern.compile("CyberEnte-fabric-(\\d+\\.\\d+\\.\\d+)-mc(\\d+(?:\\.\\d+)+)\\.jar");

    // region JSON of GitHub
    private record Json(
            @SerializedName("tag_name") @Nullable String tag,
            boolean draft,
            boolean prerelease,
            @Nullable String body,
            Asset @Nullable [] assets) {}

    private record Asset(
            @Nullable String name,

            @SerializedName("browser_download_url") @Nullable String url) {}
    // endregion

    URI page() {
        return URI.create(PAGE + this.tag);
    }

    /** The newest release that is newer than {@code running} and made for {@code minecraft}. */
    static Optional<Release> newest(byte[] json, Version running, Version minecraft) throws IOException {
        Json[] releases;
        try {
            releases = new Gson().fromJson(new String(json, StandardCharsets.UTF_8), Json[].class);
        } catch (JsonParseException e) {
            throw new IOException("GitHub did not answer with a list of releases", e);
        }
        if (releases == null) return Optional.empty();
        return Arrays.stream(releases)
                .filter(Objects::nonNull)
                .filter(release -> !release.draft() && !release.prerelease())
                .flatMap(release -> of(release, minecraft).stream())
                .filter(release -> release.version().compareTo(running) > 0)
                .max(Comparator.comparing(Release::version));
    }

    private static Optional<Release> of(Json json, Version minecraft) {
        Matcher tag = TAG.matcher(Objects.requireNonNullElse(json.tag(), ""));
        if (!tag.matches() || json.assets() == null) return Optional.empty();
        Map<String, URI> files = new LinkedHashMap<>();
        for (Asset asset : json.assets()) {
            if (asset == null || asset.name() == null || asset.url() == null) continue;
            try {
                files.put(asset.name(), URI.create(asset.url()));
            } catch (IllegalArgumentException e) {
                // A file without a usable address is as good as none
            }
        }
        return files.keySet().stream()
                .filter(name -> isFor(name, tag.group(1), minecraft))
                .findFirst()
                .flatMap(name -> version(tag.group(1))
                        .map(version -> new Release(tag.group(), version, name, files, Changes.of(json.body()))));
    }

    private static boolean isFor(String fileName, String version, Version minecraft) {
        Matcher file = FILE.matcher(fileName);
        return file.matches() && file.group(1).equals(version) && fits("~" + file.group(2), minecraft);
    }

    static boolean fits(String range, Version version) {
        try {
            return VersionPredicate.parse(range).test(version);
        } catch (VersionParsingException e) {
            return false;
        }
    }

    static Optional<Version> version(String text) {
        try {
            return Optional.of(Version.parse(text));
        } catch (VersionParsingException e) {
            return Optional.empty();
        }
    }

    static boolean isUsualFileName(String name) {
        return name.startsWith("CyberEnte-fabric-");
    }
}
