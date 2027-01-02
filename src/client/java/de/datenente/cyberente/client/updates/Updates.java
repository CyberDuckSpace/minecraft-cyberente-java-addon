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

import de.datenente.cyberente.CyberEnte;
import de.datenente.cyberente.client.menus.OwnWindow;
import de.datenente.cyberente.client.menus.OwnWindow.Content;
import de.datenente.cyberente.client.settings.ModSettings;
import de.datenente.cyberente.client.settings.ModSettings.UpdateMode;
import de.datenente.cyberente.client.settings.SettingsFile;
import java.io.IOException;
import java.util.Optional;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.Version;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * New versions of the mod: looks for one in the background when the game starts and asks on the title screen. Nothing is
 * downloaded before the player agreed, once or for always.
 */
public final class Updates {

    private static final Logger LOGGER = LoggerFactory.getLogger("CyberEnte");
    private static final SystemToast.SystemToastId TOAST = new SystemToast.SystemToastId();

    private final Updater updater;
    private final SettingsFile file;

    /** One after the other, and it does not keep the game from ending. */
    private final Executor background = Executors.newSingleThreadExecutor(
            Thread.ofPlatform().daemon().name("CyberEnte updates").factory());

    // region Only in the thread of the game
    /** Waits for the title screen. */
    private @Nullable Release offered;

    private @Nullable OwnWindow window;
    // endregion

    Updates(Updater updater, SettingsFile file) {
        this.updater = updater;
        this.file = file;
    }

    public static void start() {
        FabricLoader fabric = FabricLoader.getInstance();
        ModContainer mod = fabric.getModContainer(CyberEnte.MOD_ID).orElseThrow();
        UpdateDownload download = new UpdateDownload(
                new GitHub(),
                new ReleaseSignatures(ReleaseKeys.TRUSTED),
                mod.getMetadata().getVersion(),
                id -> fabric.getModContainer(id)
                        .map(other -> other.getMetadata().getVersion()));
        new Updates(new Updater(download, ModFile.of(fabric, mod).orElse(null)), SettingsFile.ofGame()).register();
    }

    void register() {
        ClientTickEvents.END_CLIENT_TICK.register(this::showOffer);
        this.background.execute(() -> look(this.file.load()));
    }

    // region In the background
    private void look(ModSettings decided) {
        try {
            Optional<Version> waiting = this.updater.waiting();
            waiting.ifPresent(version -> inGame(client -> toast(client, "toast.ready", version.getFriendlyString())));
            if (decided.updates() == UpdateMode.OFF) return;
            Optional<Release> newest = this.updater
                    .newest()
                    .filter(release -> waiting.isEmpty() || release.version().compareTo(waiting.get()) > 0);
            if (newest.isEmpty()) return;
            Release release = newest.get();
            if (decided.updates() == UpdateMode.AUTOMATIC && this.updater.canInstall()) install(release);
            else if (!release.version().getFriendlyString().equals(decided.skippedVersion()))
                inGame(client -> this.offered = release);
        } catch (IOException e) {
            // Without the internet this is normal, so nobody has to see it
            LOGGER.info("No look for a new version of the mod: {}", e.getMessage());
        }
    }

    private void install(Release release) {
        String version = release.version().getFriendlyString();
        try {
            this.updater.install(release);
            LOGGER.info("Version {} of the mod is checked and waits for the end of the game", version);
            inGame(client ->
                    tell(client, UpdateWindows.ready(release, client::stop, this::close), "toast.ready", version));
        } catch (UpdateRefused e) {
            LOGGER.warn("Version {} of the mod is not installed", version, e);
            inGame(client -> tell(
                    client,
                    UpdateWindows.refused(e.reason(), () -> openPage(release), this::close),
                    "toast.refused",
                    version));
        }
    }
    // endregion

    private static void inGame(Consumer<Minecraft> action) {
        Minecraft client = Minecraft.getInstance();
        client.execute(() -> action.accept(client));
    }

    /** In the window if the player waits there, else with a toast. */
    private void tell(Minecraft client, Content content, String toast, String version) {
        if (this.window != null && client.gui.screen() == this.window) this.window.show(content);
        else toast(client, toast, version);
    }

    private static void toast(Minecraft client, String key, String version) {
        SystemToast.addOrUpdate(
                client.gui.toastManager(), TOAST, Component.literal("CyberEnte " + version), UpdateWindows.text(key));
    }

    // region Windows
    private void showOffer(Minecraft client) {
        if (this.offered == null || client.gui.overlay() != null) return;
        if (!(client.gui.screen() instanceof TitleScreen title)) return;
        Release release = this.offered;
        this.offered = null;
        String running = this.updater.download().running().getFriendlyString();
        this.window = new OwnWindow(
                title,
                window -> UpdateWindows.offer(release, running, this.updater.canInstall(), new PlayerAnswers(release)));
        client.gui.setScreen(this.window);
    }

    private final class PlayerAnswers implements UpdateWindows.Answers {

        private final Release release;

        PlayerAnswers(Release release) {
            this.release = release;
        }

        @Override
        public void now() {
            Updates.this.window.show(UpdateWindows.loading(this.release, Updates.this::close));
            Updates.this.background.execute(() -> install(this.release));
        }

        @Override
        public void always() {
            Updates.this.file.change(settings -> settings.with(UpdateMode.AUTOMATIC));
            now();
        }

        @Override
        public void later() {
            close();
        }

        @Override
        public void skip() {
            String version = this.release.version().getFriendlyString();
            Updates.this.file.change(settings -> settings.skipping(version));
            close();
        }

        @Override
        public void download() {
            openPage(this.release);
        }
    }

    private void close() {
        if (this.window != null) this.window.onClose();
    }

    private void openPage(Release release) {
        ConfirmLinkScreen.confirmLinkNow(this.window, release.page());
    }
    // endregion
}
