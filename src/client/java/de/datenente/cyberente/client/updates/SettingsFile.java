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
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import de.datenente.cyberente.client.updates.UpdateSettings.Mode;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.function.UnaryOperator;
import net.fabricmc.loader.api.FabricLoader;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** {@code config/cyberente.json}, for players without Mod Menu. */
record SettingsFile(Path path) {

    private static final Logger LOGGER = LoggerFactory.getLogger("CyberEnte");
    private static final Gson GSON =
            new GsonBuilder().setPrettyPrinting().serializeNulls().create();

    private record Json(@Nullable String updates, @Nullable String skippedVersion) {}

    static SettingsFile ofGame() {
        return new SettingsFile(FabricLoader.getInstance().getConfigDir().resolve("cyberente.json"));
    }

    /** Creates the file if there is none. One that is broken stays until the player chooses something in the game. */
    UpdateSettings load() {
        if (!Files.exists(this.path)) {
            save(UpdateSettings.DEFAULT);
            return UpdateSettings.DEFAULT;
        }
        try {
            Json json = GSON.fromJson(Files.readString(this.path), Json.class);
            if (json == null) return UpdateSettings.DEFAULT;
            Optional<Mode> mode = Mode.of(json.updates());
            if (mode.isEmpty())
                LOGGER.warn("{}: unknown value for \"updates\", the mod asks before updates", this.path);
            return new UpdateSettings(mode.orElse(Mode.ASK), json.skippedVersion());
        } catch (IOException | JsonParseException e) {
            LOGGER.warn("{} cannot be read, the mod asks before updates", this.path, e);
            return UpdateSettings.DEFAULT;
        }
    }

    void change(UnaryOperator<UpdateSettings> change) {
        save(change.apply(load()));
    }

    private void save(UpdateSettings settings) {
        try {
            Files.createDirectories(this.path.getParent());
            Files.writeString(
                    this.path, GSON.toJson(new Json(settings.mode().key(), settings.skippedVersion())) + "\n");
        } catch (IOException e) {
            LOGGER.warn("{} cannot be written", this.path, e);
        }
    }
}
