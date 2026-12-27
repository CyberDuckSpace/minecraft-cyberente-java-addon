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
package de.datenente.cyberente;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Checks the built fabric.mod.json. */
class ModMetadataTest {

    private static final String VERSION = System.getProperty("mod.version");
    private static JsonObject metadata;

    @BeforeAll
    static void read() throws IOException {
        try (Reader reader = new InputStreamReader(
                CyberEnte.class.getResourceAsStream("/fabric.mod.json"), StandardCharsets.UTF_8)) {
            metadata = JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    @Test
    void descriptionStartsWithTheVersion() {
        assertEquals(VERSION, metadata.get("version").getAsString());
        assertTrue(metadata.get("description").getAsString().startsWith("v" + VERSION + " für Minecraft "));
    }

    @Test
    void languagesHaveTheSameTexts() throws IOException {
        assertEquals(texts("en_us").keySet(), texts("de_de").keySet());
    }

    private static JsonObject texts(String language) throws IOException {
        String path = "/assets/cyberente_addon/lang/" + language + ".json";
        try (Reader reader = new InputStreamReader(CyberEnte.class.getResourceAsStream(path), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    @Test
    void idAndEntrypointMatchTheCode() {
        assertEquals(CyberEnte.MOD_ID, metadata.get("id").getAsString());
        assertEquals(
                CyberEnte.class.getName(),
                metadata.getAsJsonObject("entrypoints")
                        .getAsJsonArray("main")
                        .get(0)
                        .getAsString());
    }
}
