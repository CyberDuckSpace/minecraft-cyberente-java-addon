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

import de.datenente.cyberente.client.updates.UpdateRefused.Reason;
import java.io.IOException;
import java.util.Optional;
import net.fabricmc.loader.api.Version;
import org.jspecify.annotations.Nullable;

/**
 * Looks for a new version and installs it. Slow: everything here needs the network or the disk.
 *
 * @param file null if the mod cannot replace itself
 */
record Updater(UpdateDownload download, @Nullable ModFile file) {

    boolean canInstall() {
        return this.file != null;
    }

    /** A version of the last time that still waits for the end of the game. */
    Optional<Version> waiting() throws IOException {
        return this.file == null ? Optional.empty() : this.file.waiting(this.download.running());
    }

    Optional<Release> newest() throws IOException {
        Optional<Version> minecraft = this.download.installed().apply(UpdateDownload.MINECRAFT);
        if (minecraft.isEmpty()) return Optional.empty();
        return Release.newest(this.download.github().releases(), this.download.running(), minecraft.get());
    }

    /** Afterwards the new version takes its place when the game ends. */
    void install(Release release) throws UpdateRefused {
        if (this.file == null) throw new UpdateRefused(Reason.NOT_SAVED, "the mod is not in the folder of the mods");
        byte[] mod = this.download.load(release);
        try {
            this.file.replaceWith(mod, release.version(), release.fileName());
        } catch (IOException e) {
            throw new UpdateRefused(Reason.NOT_SAVED, e);
        }
    }
}
