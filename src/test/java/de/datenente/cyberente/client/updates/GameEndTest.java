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

import de.datenente.cyberente.start.JavaProgram;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.jar.JarFile;
import java.util.stream.Stream;
import net.fabricmc.loader.api.Version;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

/** With real programs: one plays the game and holds its mod open, which locks the file on Windows. */
class GameEndTest {

    private static final String OLD = "CyberEnte-fabric-2.5.0-mc26.3.jar";
    private static final String NEW = "CyberEnte-fabric-2.6.0-mc26.3.jar";
    private static final long SECONDS = 30;

    @TempDir
    private Path folder;

    enum End {
        NORMAL,
        CRASH
    }

    /** The game: opens its mod, lets the new version wait, and ends when somebody says so. */
    static final class Game {

        public static void main(String[] args) throws Exception {
            Path mods = Path.of("mods").toAbsolutePath();
            GameEnd end = args[0].equals("program") ? new GameEnd.OwnProgram() : new GameEnd.LastStep();
            try (JarFile mod = new JarFile(mods.resolve(OLD).toFile())) {
                ModFile file = ModFile.of(List.of(mods.resolve(OLD)), mods, end).orElseThrow();
                file.replaceWith(FakeGitHub.mod("new"), Version.parse("2.6.0"), NEW);
                System.out.println("ready " + mod.size());
                int command = System.in.read();
                if (command == 'c') Runtime.getRuntime().halt(1);
                System.exit(0);
            }
        }
    }

    private Path play(String how, End end) throws Exception {
        Path mods =
                Files.createDirectories(this.folder.resolve("Jörg \u0416\u732b").resolve("mods"));
        Files.write(mods.resolve(OLD), FakeGitHub.mod("old"));
        Process game = new ProcessBuilder(
                        JavaProgram.path().toString().replace("javaw", "java"),
                        "-cp",
                        absolute(System.getProperty("java.class.path")),
                        Game.class.getName(),
                        how)
                .directory(mods.getParent().toFile())
                .redirectError(ProcessBuilder.Redirect.INHERIT)
                .start();
        assertEquals("ready 1", game.inputReader().readLine());
        Thread.sleep(1000);
        assertTrue(contains(mods.resolve(OLD), "old"), "The file stays while the game runs");
        game.getOutputStream().write(end == End.CRASH ? 'c' : 'q');
        game.getOutputStream().flush();
        assertTrue(game.waitFor(SECONDS, TimeUnit.SECONDS));
        return mods;
    }

    private static String absolute(String classPath) {
        return Stream.of(classPath.split(File.pathSeparator))
                .map(path -> Path.of(path).toAbsolutePath().toString())
                .reduce((all, next) -> all + File.pathSeparator + next)
                .orElseThrow();
    }

    private static boolean contains(Path mod, String text) throws IOException {
        try (JarFile jar = new JarFile(mod.toFile())) {
            return new String(
                            jar.getInputStream(jar.getEntry("fabric.mod.json")).readAllBytes())
                    .equals(text);
        }
    }

    private static void hasOnlyTheNewOne(Path mods) throws Exception {
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(SECONDS);
        while (Files.exists(mods.resolve(ModSwap.FOLDER)) && System.nanoTime() < end) Thread.sleep(100);
        try (Stream<Path> files = Files.list(mods)) {
            assertEquals(
                    List.of(NEW),
                    files.map(file -> file.getFileName().toString()).toList());
        }
        assertTrue(contains(mods.resolve(NEW), "new"));
        // Windows only deletes the folder of the test once the program is gone
        Thread.sleep(1000);
    }

    @Test
    void aProgramSwapsAfterTheGame() throws Exception {
        hasOnlyTheNewOne(play("program", End.NORMAL));
    }

    @Test
    void aProgramSwapsAfterACrash() throws Exception {
        hasOnlyTheNewOne(play("program", End.CRASH));
    }

    @Test
    @DisabledOnOs(OS.WINDOWS)
    void theGameSwapsAsItsLastStep() throws Exception {
        hasOnlyTheNewOne(play("step", End.NORMAL));
    }

    @Test
    @DisabledOnOs(OS.WINDOWS)
    void afterACrashTheLastStepComesTheNextTime() throws Exception {
        Path mods = play("step", End.CRASH);
        assertTrue(contains(mods.resolve(OLD), "old"));
        assertFalse(Files.exists(mods.resolve(NEW)));
        ModFile next = ModFile.of(List.of(mods.resolve(OLD)), mods, end -> {}).orElseThrow();
        assertEquals("2.6.0", next.waiting(Version.parse("2.5.0")).orElseThrow().getFriendlyString());
        ModSwap.swap(mods);
        hasOnlyTheNewOne(mods);
    }
}
