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
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.datenente.cyberente.client.settings.ModSettings;
import de.datenente.cyberente.client.settings.ModSettings.UpdateMode;
import de.datenente.cyberente.client.settings.SettingsFile;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** What the player reads and decides. */
class UpdateTextsTest {

    private static JsonObject texts(String language) throws IOException {
        String file = "/assets/cyberente_addon/lang/" + language + ".json";
        try (InputStream input = UpdateTextsTest.class.getResourceAsStream(file)) {
            return JsonParser.parseString(new String(input.readAllBytes(), StandardCharsets.UTF_8))
                    .getAsJsonObject();
        }
    }

    @Test
    void everyReasonHasAText() throws IOException {
        List<String> keys = Stream.concat(
                        Arrays.stream(UpdateRefused.Reason.values()).map(UpdateRefused.Reason::key),
                        Arrays.stream(UpdateMode.values()).map(mode -> "cyberente_addon.update.mode." + mode.key()))
                .toList();
        for (String language : List.of("de_de", "en_us")) {
            JsonObject texts = texts(language);
            for (String key : keys) assertTrue(texts.has(key), language + ": " + key);
        }
        assertEquals(texts("de_de").keySet(), texts("en_us").keySet());
    }

    @Test
    void showsOnlyChangesForPlayers() {
        String description = """
                ## Installation
                - nicht das

                ### ✨ Neue Features

                - **start:** Eigenes Fenster, wenn die `Fabric API` fehlt ([#21](https://github.com/x/y/pull/21))
                - §4Rot und **fett**

                ### 🐛 Bugfixes

                - Mit [Link](https://example.com)

                ### 📝 Dokumentation

                - auch nicht das
                """;
        assertEquals(
                List.of("Eigenes Fenster, wenn die Fabric API fehlt", "4Rot und fett", "Mit Link"),
                Changes.of(description));
        assertEquals(List.of(), Changes.of(null));
        List<String> many = Changes.of("### Bugfixes\n" + ("- " + "x".repeat(200) + "\n").repeat(20));
        assertEquals(5, many.size());
        assertEquals(90, many.getFirst().length());
    }

    @Test
    void remembersTheDecision(@TempDir Path folder) throws IOException {
        SettingsFile file = new SettingsFile(folder.resolve("config").resolve("cyberente.json"));
        assertEquals(ModSettings.DEFAULT, file.load());
        assertTrue(Files.readString(file.path()).contains("\"updates\": \"ask\""));

        file.change(settings -> settings.skipping("2.6.0"));
        file.change(settings -> settings.with(UpdateMode.AUTOMATIC));
        assertEquals(new ModSettings(UpdateMode.AUTOMATIC, "2.6.0", true), file.load());

        // A file from before the frame
        Files.writeString(file.path(), "{\"updates\": \"off\", \"skippedVersion\": null}");
        assertEquals(new ModSettings(UpdateMode.OFF, null, true), file.load());
        Files.writeString(file.path(), "{\"updates\": \"off\", \"modeFrame\": false}");
        assertFalse(file.load().modeFrame());

        for (String broken : List.of("{", "", "[]", "{\"updates\": \"always\"}", "{\"updates\": 3}")) {
            Files.writeString(file.path(), broken);
            assertEquals(UpdateMode.ASK, file.load().updates(), broken);
            assertEquals(broken, Files.readString(file.path()));
        }
    }
}
