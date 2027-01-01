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
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Properties;

/**
 * Puts the new file in the place of the old one, once the game has ended. On Windows this is a program of its own
 * ({@link #main}), because the game locks its mods: so this class only uses Java and has no other class in its file.
 *
 * <p>The new file first takes the <em>name of the old one</em> in a single step, then it gets its own name in a second one.
 * Whatever happens in between, there is always exactly one version in the folder.
 */
final class ModSwap {

    /** In the folder of the mods, so that moving is a single step. Fabric does not look into folders. */
    static final String FOLDER = ".cyberente-update";

    static final String NEW_FILE = "mod.new";

    /** Written last: without it there is nothing to do. */
    static final String PLAN = "plan.properties";

    /** The name of the file that runs, and the one the new file gets. */
    static final String OLD_NAME = "oldName";

    static final String NEW_NAME = "newName";
    static final String SHA256 = "sha256";
    static final String VERSION = "version";

    /** A virus scanner may hold the files for a moment after the end of the game. */
    private static final int TRIES = 60;

    private static final long PAUSE_MILLIS = 500;

    private ModSwap() {}

    /**
     * Runs in the folder of the mods, so that no path has to go through the command line.
     *
     * @param args the process of the game
     */
    public static void main(String[] args) throws InterruptedException {
        ProcessHandle.of(Long.parseLong(args[0]))
                .ifPresent(game -> game.onExit().join());
        for (int i = 0; i < TRIES; i++) {
            try {
                swap(Path.of("").toAbsolutePath());
                return;
            } catch (IOException e) {
                // Still locked. If it stays like this, the game tries it again the next time.
                Thread.sleep(PAUSE_MILLIS);
            }
        }
    }

    /**
     * @param mods the folder of the mods
     * @throws IOException if a file is locked; then nothing has changed and it can be tried again
     */
    static void swap(Path mods) throws IOException {
        Path folder = mods.resolve(FOLDER);
        Path plan = folder.resolve(PLAN);
        if (!Files.isRegularFile(plan)) return;
        Properties properties = read(plan);
        Path fresh = folder.resolve(NEW_FILE);
        Path old = mods.resolve(name(properties, OLD_NAME));
        Path target = mods.resolve(name(properties, NEW_NAME));
        String sha256 = properties.getProperty(SHA256, "");
        // Without the old file the player has removed the mod himself
        if (Files.isRegularFile(old) && hasHash(fresh, sha256)) {
            if (!old.equals(target) && hasHash(target, sha256)) {
                // The player was faster and put the same file there
                Files.delete(old);
            } else {
                Files.move(fresh, old, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                rename(old, target);
            }
        }
        clear(folder);
    }

    /** Only the name: if it does not work, the new version runs under the old one. */
    private static void rename(Path from, Path to) {
        if (Files.exists(to)) return;
        try {
            Files.move(from, to, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            System.err.println("The updated mod keeps its old name: " + e);
        }
    }

    static Properties read(Path plan) throws IOException {
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(plan)) {
            properties.load(reader);
        } catch (IllegalArgumentException e) {
            throw new IOException("Broken plan", e);
        }
        return properties;
    }

    /** Names a file directly in the folder of the mods, nothing else. */
    private static String name(Properties plan, String key) throws IOException {
        String name = plan.getProperty(key, "");
        boolean isName = name.endsWith(".jar") && !name.contains("/") && !name.contains("\\");
        if (!isName) throw new IOException("Broken plan");
        return name;
    }

    /** The plan goes first: without it the rest means nothing. */
    static void clear(Path folder) throws IOException {
        Files.deleteIfExists(folder.resolve(PLAN));
        if (!Files.isDirectory(folder)) return;
        List<Path> files;
        try (var all = Files.walk(folder)) {
            files = all.toList().reversed();
        }
        for (Path file : files) Files.deleteIfExists(file);
    }

    static boolean hasHash(Path file, String sha256) throws IOException {
        return Files.isRegularFile(file) && sha256(Files.readAllBytes(file)).equalsIgnoreCase(sha256);
    }

    static String sha256(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Every Java has SHA-256", e);
        }
    }
}
