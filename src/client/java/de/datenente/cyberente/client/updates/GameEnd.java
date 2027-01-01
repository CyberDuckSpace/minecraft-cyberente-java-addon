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

import de.datenente.cyberente.start.JavaProgram;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Runs {@link ModSwap} when the game ends. */
interface GameEnd {

    /** More than once is no problem. */
    void prepare(Path mods) throws IOException;

    static GameEnd ofThisSystem() {
        boolean isWindows =
                System.getProperty("os.name").toLowerCase(Locale.ROOT).startsWith("windows");
        return isWindows ? new OwnProgram() : new LastStep();
    }

    /**
     * macOS and Linux: the last step of the game itself. A file in use can be replaced there, but not earlier: the game
     * still loads parts of the mod while it runs.
     */
    final class LastStep implements GameEnd {

        private static final Logger LOGGER = LoggerFactory.getLogger("CyberEnte");

        private final AtomicBoolean prepared = new AtomicBoolean();

        @Override
        public void prepare(Path mods) {
            if (!this.prepared.compareAndSet(false, true)) return;
            Runtime.getRuntime().addShutdownHook(new Thread(() -> swap(mods), "CyberEnte update"));
        }

        private static void swap(Path mods) {
            try {
                ModSwap.swap(mods);
            } catch (IOException e) {
                LOGGER.warn("The new version could not be put in place, next try at the end of the next game", e);
            }
        }
    }

    /**
     * Windows locks the file as long as the game runs. So a small program waits for the end of the game, also for a crash.
     * It is a copy outside the mod, otherwise it would lock the file itself.
     */
    final class OwnProgram implements GameEnd {

        private static final String CLASS_FILE = ModSwap.class.getName().replace('.', '/') + ".class";

        private final AtomicBoolean prepared = new AtomicBoolean();

        @Override
        public void prepare(Path mods) throws IOException {
            Path copy = mods.resolve(ModSwap.FOLDER).resolve(CLASS_FILE);
            Files.createDirectories(copy.getParent());
            try (InputStream program = ModSwap.class.getClassLoader().getResourceAsStream(CLASS_FILE)) {
                if (program == null) throw new IOException("No " + CLASS_FILE);
                Files.copy(program, copy, StandardCopyOption.REPLACE_EXISTING);
            }
            if (!this.prepared.compareAndSet(false, true)) return;
            try {
                new ProcessBuilder(command(ProcessHandle.current().pid()))
                        .directory(mods.toFile())
                        .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                        .redirectError(ProcessBuilder.Redirect.DISCARD)
                        .start();
            } catch (IOException e) {
                this.prepared.set(false);
                throw e;
            }
        }

        /** Only names without a path: not every character of a folder survives the command line of Windows. */
        static List<String> command(long game) {
            return List.of(
                    JavaProgram.path().toString(),
                    "-Xmx64m",
                    "-XX:+UseSerialGC",
                    "-cp",
                    ModSwap.FOLDER,
                    ModSwap.class.getName(),
                    Long.toString(game));
        }
    }
}
