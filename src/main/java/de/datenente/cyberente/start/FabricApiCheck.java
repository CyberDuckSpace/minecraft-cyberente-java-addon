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
package de.datenente.cyberente.start;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Says what to do when the Fabric API is missing, and ends the game. It is no dependency in {@code fabric.mod.json}: then
 * Fabric would show its own window. Starting without our cars is no way out either, the worlds would lose them.
 */
public final class FabricApiCheck implements PreLaunchEntrypoint {

    private static final Logger LOGGER = LoggerFactory.getLogger("CyberEnte");
    private static final String MOD = "cyberente";
    private static final String FABRIC_API = "fabric-api";

    @Override
    public void onPreLaunch() {
        FabricLoader fabric = FabricLoader.getInstance();
        if (fabric.isModLoaded(FABRIC_API)) return;

        String minecraft = version(fabric, "minecraft");
        MissingApiText text = MissingApiText.of(Locale.getDefault(), minecraft);
        LOGGER.error("{} {}", text.title(), text.message());
        LOGGER.error(MissingApiText.download(minecraft));
        if (fabric.getEnvironmentType() == EnvType.CLIENT) showWindow(fabric, minecraft);
        System.exit(1);
    }

    /** In a process of its own: on macOS the game keeps the thread for windows to itself. */
    private static void showWindow(FabricLoader fabric, String minecraft) {
        try {
            new ProcessBuilder(command(
                            ownFiles(fabric),
                            minecraft,
                            fabric.getGameDir().resolve("mods").toAbsolutePath()))
                    .inheritIO()
                    .start()
                    .waitFor();
        } catch (IOException e) {
            LOGGER.error("The window could not be opened", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    static List<String> command(String classPath, String minecraft, Path mods) {
        Path bin = Path.of(System.getProperty("java.home"), "bin");
        // Without a black console on Windows
        Path windows = bin.resolve("javaw.exe");
        String java = (Files.exists(windows) ? windows : bin.resolve("java")).toString();
        return List.of(java, "-cp", classPath, MissingApiWindow.class.getName(), minecraft, mods.toString());
    }

    private static String ownFiles(FabricLoader fabric) {
        ModContainer own = fabric.getModContainer(MOD).orElseThrow();
        return own.getOrigin().getPaths().stream()
                .map(path -> path.toAbsolutePath().toString())
                .collect(Collectors.joining(System.getProperty("path.separator")));
    }

    private static String version(FabricLoader fabric, String mod) {
        return fabric.getModContainer(mod)
                .orElseThrow()
                .getMetadata()
                .getVersion()
                .getFriendlyString();
    }
}
