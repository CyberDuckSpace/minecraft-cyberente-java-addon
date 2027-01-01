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

import java.io.IOException;
import java.io.OutputStream;
import java.io.Writer;
import java.nio.channels.Channels;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.Optional;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.metadata.ModOrigin;

/**
 * The file of the running mod in the folder of the mods. A new version waits next to it until the game ends, see
 * {@link ModSwap}.
 *
 * @param mods the folder
 * @param name of the file
 * @param swap makes sure that the files are swapped at the end of the game
 */
record ModFile(Path mods, String name, GameEnd swap) {

    /** Of Fabric, for players who have another folder. */
    private static final String MODS_FOLDER = "fabric.modsFolder";

    /** Empty if the mod is not an ordinary file in the folder of the mods, as in a development environment. */
    static Optional<ModFile> of(FabricLoader fabric, ModContainer mod) {
        if (fabric.isDevelopmentEnvironment() || mod.getOrigin().getKind() != ModOrigin.Kind.PATH) {
            return Optional.empty();
        }
        String other = System.getProperty(MODS_FOLDER);
        Path mods = other == null ? fabric.getGameDir().resolve("mods") : Path.of(other);
        return of(mod.getOrigin().getPaths(), mods, GameEnd.ofThisSystem());
    }

    static Optional<ModFile> of(List<Path> origin, Path mods, GameEnd swap) {
        if (origin.size() != 1) return Optional.empty();
        Path file = origin.getFirst().toAbsolutePath();
        try {
            boolean isUsual = Files.isRegularFile(file)
                    && !Files.isSymbolicLink(file)
                    && file.getFileName().toString().endsWith(".jar")
                    && Files.isDirectory(mods)
                    && Files.isSameFile(file.getParent(), mods)
                    && Files.isWritable(mods);
            if (!isUsual) return Optional.empty();
            return Optional.of(new ModFile(mods.toRealPath(), file.getFileName().toString(), swap));
        } catch (IOException e) {
            return Optional.empty();
        }
    }

    private Path folder() {
        return this.mods.resolve(ModSwap.FOLDER);
    }

    /** Lets a new version wait for the end of the game. It has to be checked before. */
    void replaceWith(byte[] mod, Version version, String fileName) throws IOException {
        Path folder = folder();
        ModSwap.clear(folder);
        Files.createDirectory(folder);
        try {
            write(folder.resolve(ModSwap.NEW_FILE), mod);
            writePlan(folder, version, ModSwap.sha256(mod), fileName);
            this.swap.prepare(this.mods);
        } catch (IOException e) {
            ModSwap.clear(folder);
            throw e;
        }
    }

    /** With a name of his own the player keeps it. */
    private void writePlan(Path folder, Version version, String sha256, String fileName) throws IOException {
        Properties plan = new Properties();
        plan.setProperty(ModSwap.VERSION, version.getFriendlyString());
        plan.setProperty(ModSwap.SHA256, sha256);
        plan.setProperty(ModSwap.OLD_NAME, this.name);
        plan.setProperty(ModSwap.NEW_NAME, Release.isUsualFileName(this.name) ? fileName : this.name);
        Path unfinished = folder.resolve(ModSwap.PLAN + ".part");
        try (Writer writer = Files.newBufferedWriter(unfinished, StandardCharsets.UTF_8)) {
            plan.store(writer, null);
        }
        Files.move(unfinished, folder.resolve(ModSwap.PLAN), StandardCopyOption.ATOMIC_MOVE);
    }

    /** On the disk before the plan is, also if the power goes. */
    private static void write(Path file, byte[] bytes) throws IOException {
        try (FileChannel channel = FileChannel.open(file, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
                OutputStream output = Channels.newOutputStream(channel)) {
            output.write(bytes);
            channel.force(true);
        }
    }

    /**
     * At the start: a version that still waits, because the game or the computer ended too suddenly, gets its next chance.
     * Everything else is cleared away.
     */
    Optional<Version> waiting(Version running) throws IOException {
        Optional<Version> version = planned().filter(waiting -> waiting.compareTo(running) > 0);
        if (version.isPresent()) this.swap.prepare(this.mods);
        else ModSwap.clear(folder());
        return version;
    }

    /** The version that waits for this file; empty if there is none or it is not complete. */
    private Optional<Version> planned() {
        try {
            Path plan = folder().resolve(ModSwap.PLAN);
            if (!Files.isRegularFile(plan)) return Optional.empty();
            Properties properties = ModSwap.read(plan);
            boolean isComplete = this.name.equals(properties.getProperty(ModSwap.OLD_NAME))
                    && ModSwap.hasHash(folder().resolve(ModSwap.NEW_FILE), properties.getProperty(ModSwap.SHA256, ""));
            return isComplete ? Release.version(properties.getProperty(ModSwap.VERSION, "")) : Optional.empty();
        } catch (IOException e) {
            // Cleared away like one that is not complete
            return Optional.empty();
        }
    }
}
