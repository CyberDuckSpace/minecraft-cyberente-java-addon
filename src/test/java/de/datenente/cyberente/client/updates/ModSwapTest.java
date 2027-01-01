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

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import net.fabricmc.loader.api.Version;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

/** How the file is replaced, also after an end in the middle. There is always exactly one version. */
class ModSwapTest {

    private static final String OLD = "CyberEnte-fabric-2.5.0-mc26.3.jar";
    private static final String NEW = "CyberEnte-fabric-2.6.0-mc26.3.jar";

    @TempDir
    private Path mods;

    private final List<Path> prepared = new ArrayList<>();
    private ModFile file;

    @BeforeEach
    void mod() throws IOException {
        Files.writeString(this.mods.resolve(OLD), "old");
        Files.writeString(this.mods.resolve("fabric-api.jar"), "api");
        this.file = file(OLD).orElseThrow();
    }

    private Optional<ModFile> file(String name) {
        return ModFile.of(List.of(this.mods.resolve(name)), this.mods, this.prepared::add);
    }

    private void replace() throws Exception {
        this.file.replaceWith("new".getBytes(), Version.parse("2.6.0"), NEW);
    }

    private Path waiting(String name) {
        return this.mods.resolve(ModSwap.FOLDER).resolve(name);
    }

    /** The folder has this version under this name, and nothing else of ours. */
    private void hasOnly(String name, String content) throws IOException {
        try (Stream<Path> files = Files.list(this.mods)) {
            assertEquals(
                    Stream.of("fabric-api.jar", name).sorted().toList(),
                    files.map(other -> other.getFileName().toString()).sorted().toList());
        }
        assertEquals(content, Files.readString(this.mods.resolve(name)));
    }

    @Test
    void replacesTheFile() throws Exception {
        replace();
        assertEquals(List.of(this.mods.toRealPath()), this.prepared);
        ModSwap.swap(this.mods);
        hasOnly(NEW, "new");
        // Again is no problem
        ModSwap.swap(this.mods);
        hasOnly(NEW, "new");
    }

    @Test
    void keepsTheNameOfThePlayer() throws Exception {
        Files.move(this.mods.resolve(OLD), this.mods.resolve("ente.jar"));
        this.file = file("ente.jar").orElseThrow();
        replace();
        ModSwap.swap(this.mods);
        hasOnly("ente.jar", "new");
    }

    @Test
    void takesTheLatestOfTwo() throws Exception {
        replace();
        this.file.replaceWith("newer".getBytes(), Version.parse("2.7.0"), "CyberEnte-fabric-2.7.0-mc26.3.jar");
        ModSwap.swap(this.mods);
        hasOnly("CyberEnte-fabric-2.7.0-mc26.3.jar", "newer");
    }

    // region An end in the middle
    @Test
    void ignoresAnUnfinishedDownload() throws Exception {
        replace();
        Files.delete(waiting(ModSwap.PLAN));
        ModSwap.swap(this.mods);
        assertEquals("old", Files.readString(this.mods.resolve(OLD)));
        assertEquals(Optional.empty(), this.file.waiting(Version.parse("2.5.0")));
        hasOnly(OLD, "old");
    }

    @Test
    void ignoresADamagedFile() throws Exception {
        replace();
        Files.writeString(waiting(ModSwap.NEW_FILE), "ne");
        assertEquals(Optional.empty(), this.file.waiting(Version.parse("2.5.0")));
        hasOnly(OLD, "old");

        replace();
        Files.writeString(waiting(ModSwap.NEW_FILE), "ne");
        ModSwap.swap(this.mods);
        hasOnly(OLD, "old");
    }

    @Test
    void triesAgainAfterASuddenEnd() throws Exception {
        replace();
        this.prepared.clear();
        // The next start, still with the old version
        assertEquals(
                Optional.of(Version.parse("2.6.0")), file(OLD).orElseThrow().waiting(Version.parse("2.5.0")));
        assertEquals(1, this.prepared.size());
        ModSwap.swap(this.mods);
        hasOnly(NEW, "new");
    }

    @Test
    void runsUnderTheOldNameAfterAnEndBetweenTheSteps() throws Exception {
        replace();
        Files.move(waiting(ModSwap.NEW_FILE), this.mods.resolve(OLD), StandardCopyOption.REPLACE_EXISTING);
        // The next start is the new version
        assertEquals(Optional.empty(), file(OLD).orElseThrow().waiting(Version.parse("2.6.0")));
        hasOnly(OLD, "new");
    }

    /** On Windows {@link GameEndTest} has a file that is really locked. */
    @Test
    @DisabledOnOs(OS.WINDOWS)
    void changesNothingAsLongAsItCannotReplaceTheFile() throws Exception {
        replace();
        Path folder = this.mods.toAbsolutePath();
        Files.setPosixFilePermissions(folder, PosixFilePermissions.fromString("r-xr-xr-x"));
        try {
            assertThrows(IOException.class, () -> ModSwap.swap(this.mods));
        } finally {
            Files.setPosixFilePermissions(folder, PosixFilePermissions.fromString("rwxr-xr-x"));
        }
        assertEquals("old", Files.readString(this.mods.resolve(OLD)));
        ModSwap.swap(this.mods);
        hasOnly(NEW, "new");
    }

    @Test
    void forgetsABrokenPlan() throws Exception {
        for (String plan : List.of("", "oldName=../x.jar\nnewName=x.jar", "oldName=\\u00", "version=2.6.0")) {
            replace();
            Files.writeString(waiting(ModSwap.PLAN), plan);
            assertThrows(IOException.class, () -> ModSwap.swap(this.mods));
            assertEquals(Optional.empty(), this.file.waiting(Version.parse("2.5.0")));
            hasOnly(OLD, "old");
        }
    }
    // endregion

    // region What the player does meanwhile
    @Test
    void installsNothingIfThePlayerRemovedTheMod() throws Exception {
        replace();
        Files.delete(this.mods.resolve(OLD));
        ModSwap.swap(this.mods);
        assertFalse(Files.exists(this.mods.resolve(OLD)));
        assertFalse(Files.exists(this.mods.resolve(NEW)));
        assertFalse(Files.exists(this.mods.resolve(ModSwap.FOLDER)));
    }

    @Test
    void leavesOneIfThePlayerDownloadedTheSame() throws Exception {
        replace();
        Files.writeString(this.mods.resolve(NEW), "new");
        ModSwap.swap(this.mods);
        hasOnly(NEW, "new");
    }
    // endregion

    // region Where the file is
    @Test
    void onlyReplacesAnOrdinaryFileInTheFolder(@TempDir Path other) throws Exception {
        Files.writeString(other.resolve(OLD), "old");
        assertEquals(Optional.empty(), ModFile.of(List.of(other.resolve(OLD)), this.mods, this.prepared::add));
        assertEquals(Optional.empty(), ModFile.of(List.of(other), this.mods, this.prepared::add));
        assertEquals(Optional.empty(), ModFile.of(List.of(), this.mods, this.prepared::add));
        assertEquals(
                Optional.empty(),
                ModFile.of(List.of(this.mods.resolve(OLD), other), this.mods, this.prepared::add),
                "Two places");
        assertEquals(Optional.empty(), file("missing.jar"));
        assertEquals(
                Optional.empty(), ModFile.of(List.of(other.resolve(OLD)), other.resolve("no"), this.prepared::add));
    }

    @Test
    void leavesNothingIfTheEndCannotBePrepared() throws Exception {
        ModFile broken = ModFile.of(List.of(this.mods.resolve(OLD)), this.mods, folder -> {
                    throw new IOException("no program");
                })
                .orElseThrow();
        assertThrows(IOException.class, () -> broken.replaceWith("new".getBytes(), Version.parse("2.6.0"), NEW));
        hasOnly(OLD, "old");
    }
    // endregion
}
