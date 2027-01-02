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
package de.datenente.cyberente.client.settings;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

/**
 * What the player decided.
 *
 * @param skippedVersion he does not want to be asked about; null if there is none
 * @param modeFrame whether the screen has a frame while he is in a special mode of the server
 */
public record ModSettings(UpdateMode updates, @Nullable String skippedVersion, boolean modeFrame) {

    public static final ModSettings DEFAULT = new ModSettings(UpdateMode.ASK, null, true);

    public enum UpdateMode {
        ASK,
        /** Installs without asking. */
        AUTOMATIC,
        /** Does not even look for new versions. */
        OFF;

        /** In the file and in the names of the texts. */
        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }

        static Optional<UpdateMode> of(@Nullable String key) {
            return Arrays.stream(values())
                    .filter(mode -> mode.key().equals(key))
                    .findFirst();
        }
    }

    public ModSettings with(UpdateMode next) {
        return new ModSettings(next, this.skippedVersion, this.modeFrame);
    }

    public ModSettings skipping(String version) {
        return new ModSettings(this.updates, version, this.modeFrame);
    }

    ModSettings withModeFrame(boolean isOn) {
        return new ModSettings(this.updates, this.skippedVersion, isOn);
    }
}
