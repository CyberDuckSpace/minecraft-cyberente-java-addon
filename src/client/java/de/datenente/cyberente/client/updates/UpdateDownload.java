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
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import de.datenente.cyberente.CyberEnte;
import de.datenente.cyberente.client.updates.UpdateRefused.Reason;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.StreamSupport;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import net.fabricmc.loader.api.Version;

/**
 * Downloads the mod of a release and only gives it out if everything fits: signature, checksum, and that the file is this
 * mod in the promised version and will start with the Minecraft, Fabric and Java that are there.
 *
 * @param installed the version of a mod, Minecraft and Java included
 */
record UpdateDownload(
        GitHub github, ReleaseSignatures signatures, Version running, Function<String, Optional<Version>> installed) {

    static final String MINECRAFT = "minecraft";

    private static final int MAX_SUMS = 64 * 1024;
    private static final int MAX_SIGNATURE = 4 * 1024;

    /** The mod has less than one MB. */
    private static final int MAX_MOD = 32 * 1024 * 1024;

    private static final int MAX_METADATA = 256 * 1024;
    private static final Duration SMALL_TIME = Duration.ofSeconds(20);
    private static final Duration MOD_TIME = Duration.ofMinutes(3);
    private static final String METADATA = "fabric.mod.json";

    /** One line of {@code sha256sum}: hash, white space, optional {@code *}, file name. */
    private static final Pattern SUM = Pattern.compile("([0-9a-fA-F]{64})\\s+\\*?(.+)");

    byte[] load(Release release) throws UpdateRefused {
        if (release.version().compareTo(this.running) <= 0) {
            throw new UpdateRefused(Reason.NOT_NEWER, release.version() + " after " + this.running);
        }
        byte[] sums = file(release, Release.SUMS, MAX_SUMS, SMALL_TIME, Reason.NOT_SIGNED);
        byte[] signature = file(release, Release.SIGNATURE, MAX_SIGNATURE, SMALL_TIME, Reason.NOT_SIGNED);
        if (!this.signatures.isSigned(
                GitHub.REPOSITORY, release.tag(), sums, new String(signature, StandardCharsets.UTF_8))) {
            throw new UpdateRefused(Reason.WRONG_SIGNATURE, release.tag());
        }
        String expected = sumOf(release.fileName(), new String(sums, StandardCharsets.UTF_8));
        byte[] mod = file(release, release.fileName(), MAX_MOD, MOD_TIME, Reason.WRONG_FILE);
        if (!ModSwap.sha256(mod).equalsIgnoreCase(expected)) {
            throw new UpdateRefused(Reason.WRONG_CHECKSUM, release.fileName());
        }
        checkMetadata(metadata(mod), release);
        return mod;
    }

    private byte[] file(Release release, String name, int maxBytes, Duration time, Reason ifMissing)
            throws UpdateRefused {
        URI uri = release.files().get(name);
        if (uri == null) throw new UpdateRefused(ifMissing, "no " + name + " in " + release.tag());
        try {
            return this.github.get(uri, maxBytes, time);
        } catch (IOException e) {
            throw new UpdateRefused(Reason.NO_CONNECTION, e);
        }
    }

    private static String sumOf(String fileName, String sums) throws UpdateRefused {
        return sums.lines()
                .map(line -> SUM.matcher(line.strip()))
                .filter(line -> line.matches() && line.group(2).equals(fileName))
                .map(line -> line.group(1))
                .findFirst()
                .orElseThrow(() -> new UpdateRefused(Reason.WRONG_FILE, fileName + " is not signed"));
    }

    // region What is in the file
    private static JsonObject metadata(byte[] mod) throws UpdateRefused {
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(mod))) {
            for (ZipEntry entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
                if (!entry.getName().equals(METADATA)) continue;
                String json = new String(zip.readNBytes(MAX_METADATA), StandardCharsets.UTF_8);
                return JsonParser.parseString(json).getAsJsonObject();
            }
        } catch (IOException | JsonParseException | IllegalStateException e) {
            throw new UpdateRefused(Reason.WRONG_FILE, e);
        }
        throw new UpdateRefused(Reason.WRONG_FILE, "no " + METADATA);
    }

    private void checkMetadata(JsonObject metadata, Release release) throws UpdateRefused {
        if (!CyberEnte.MOD_ID.equals(text(metadata.get("id")))) {
            throw new UpdateRefused(Reason.WRONG_FILE, "another mod");
        }
        boolean isPromised = Release.version(text(metadata.get("version")))
                .filter(version -> version.compareTo(release.version()) == 0)
                .isPresent();
        if (!isPromised) throw new UpdateRefused(Reason.WRONG_FILE, "another version than " + release.version());
        if (!(metadata.get("depends") instanceof JsonObject depends) || !depends.has(MINECRAFT)) {
            throw new UpdateRefused(Reason.WRONG_FILE, "no version of Minecraft");
        }
        // Otherwise Fabric would not start any more
        for (Map.Entry<String, JsonElement> needed : depends.entrySet()) {
            if (isThere(needed.getKey(), needed.getValue())) continue;
            Reason reason = needed.getKey().equals(MINECRAFT) ? Reason.WRONG_MINECRAFT : Reason.NEEDS_MORE;
            throw new UpdateRefused(reason, needed.getKey() + " " + needed.getValue());
        }
    }

    /** @param ranges one, or a list of which one is enough */
    private boolean isThere(String mod, JsonElement ranges) {
        JsonArray all = new JsonArray();
        if (ranges instanceof JsonArray list) all.addAll(list);
        else all.add(ranges);
        return this.installed
                .apply(mod)
                .filter(version -> StreamSupport.stream(all.spliterator(), false)
                        .anyMatch(range -> Release.fits(text(range), version)))
                .isPresent();
    }

    private static String text(JsonElement json) {
        boolean isText = json != null
                && json.isJsonPrimitive()
                && json.getAsJsonPrimitive().isString();
        return isText ? json.getAsString() : "";
    }
    // endregion
}
