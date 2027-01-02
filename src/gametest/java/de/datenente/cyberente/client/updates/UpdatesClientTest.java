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

import com.mojang.blaze3d.platform.InputConstants;
import de.datenente.cyberente.client.menus.OwnWindow;
import de.datenente.cyberente.client.settings.ModSettings.UpdateMode;
import de.datenente.cyberente.client.settings.SettingsFile;
import de.datenente.cyberente.client.settings.SettingsWindow;
import de.datenente.cyberente.client.updates.FakeGitHub.FakeRelease;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.VersionParsingException;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;

/** The windows about updates on the title screen, with a GitHub of its own. */
@SuppressWarnings("UnstableApiUsage")
public class UpdatesClientTest implements FabricClientGameTest {

    private static final int USUAL_WIDTH = 854;
    private static final int USUAL_HEIGHT = 480;
    private static final String OLD = "CyberEnte-fabric-2.5.0-mc26.3.jar";
    private static final String NEW = "CyberEnte-fabric-2.6.0-mc26.3.jar";
    private static final String NOTES = """
            ### ✨ Neue Features

            - **updates:** Die Mod aktualisiert sich auf Wunsch selbst
            - **start:** Eigenes Fenster, wenn die Fabric API fehlt

            ### 🐛 Bugfixes

            - Scheinwerfer leuchten wieder nach vorn
            """;

    @Override
    public void runTest(ClientGameTestContext context) {
        context.runOnClient(client -> client.options.languageCode = "de_de");
        context.runOnClient(client -> client.getLanguageManager().setSelected("de_de"));
        context.runOnClient(client -> client.reloadResourcePacks());
        context.waitFor(client -> client.gui.overlay() == null, 1200);
        try (FakeGitHub server = new FakeGitHub()) {
            FakeRelease release = server.release("2.6.0");
            release.body = NOTES;
            installs(context, server);
            skips(context, server);
            installsWithoutAsking(context, server);
            leadsToTheDownload(context, server);
            release.without(Release.SIGNATURE);
            refuses(context, server);
            showsSettings(context);
        } catch (IOException | VersionParsingException e) {
            throw new AssertionError(e);
        } finally {
            context.getInput().resizeWindow(USUAL_WIDTH, USUAL_HEIGHT);
            context.setScreen(TitleScreen::new);
            context.restoreDefaultGameOptions();
        }
    }

    // region A new start of the game
    private record Game(Path mods, SettingsFile settings) {}

    private static Game start(ClientGameTestContext context, FakeGitHub server, UpdateMode mode, boolean isInFolder)
            throws IOException, VersionParsingException {
        Path folder = Files.createTempDirectory("updates");
        Path mods = Files.createDirectory(folder.resolve("mods"));
        Files.writeString(mods.resolve(OLD), "old");
        SettingsFile settings = new SettingsFile(folder.resolve("cyberente.json"));
        settings.change(before -> before.with(mode));
        launch(context, server, new Game(mods, settings), isInFolder);
        return new Game(mods, settings);
    }

    private static void launch(ClientGameTestContext context, FakeGitHub server, Game game, boolean isInFolder)
            throws VersionParsingException {
        Optional<ModFile> file = ModFile.of(List.of(game.mods().resolve(OLD)), game.mods(), end -> {});
        UpdateDownload download = new UpdateDownload(
                server.client(),
                new ReleaseSignatures(List.of(server.signer.publicKey())),
                Version.parse("2.5.0"),
                id -> FabricLoader.getInstance()
                        .getModContainer(id)
                        .map(mod -> mod.getMetadata().getVersion()));
        context.setScreen(TitleScreen::new);
        context.runOnClient(client ->
                new Updates(new Updater(download, isInFolder ? file.orElseThrow() : null), game.settings()).register());
    }
    // endregion

    // region Player
    private static void waitForWindow(ClientGameTestContext context) {
        context.waitForScreen(OwnWindow.class);
        context.waitTicks(3);
    }

    private static Stream<AbstractButton> buttons(GuiEventListener parent) {
        if (parent instanceof AbstractButton button) return Stream.of(button);
        if (!(parent instanceof ContainerEventHandler container)) return Stream.empty();
        return container.children().stream().flatMap(UpdatesClientTest::buttons);
    }

    private static String label(String key) {
        return Component.translatable("cyberente_addon.update." + key).getString();
    }

    private static boolean has(Screen screen, String key) {
        return screen instanceof OwnWindow
                && buttons(screen)
                        .anyMatch(button -> button.getMessage().getString().equals(label(key)));
    }

    /** With the mouse, as a player does. */
    private static void click(ClientGameTestContext context, String key) {
        double[] at = context.computeOnClient(client -> {
            AbstractButton button = buttons(client.gui.screen())
                    .filter(there -> there.getMessage().getString().equals(label(key)))
                    .findFirst()
                    .orElseThrow(() -> new AssertionError("No button " + label(key)));
            double scale = client.getWindow().getGuiScale();
            return new double[] {
                (button.getX() + button.getWidth() / 2.0) * scale, (button.getY() + button.getHeight() / 2.0) * scale
            };
        });
        context.getInput().setCursorPos(at[0], at[1]);
        context.waitTicks(2);
        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTicks(2);
    }
    // endregion

    private static void installs(ClientGameTestContext context, FakeGitHub server)
            throws IOException, VersionParsingException {
        Game game = start(context, server, UpdateMode.ASK, true);
        waitForWindow(context);
        context.getInput().resizeWindow(1000, 560);
        context.waitTicks(3);
        context.takeScreenshot("update-offer");
        check(server.asked.size() == 1, "downloaded before the player agreed: " + server.asked);
        click(context, "now");
        context.waitFor(client -> has(client.gui.screen(), "quit"));
        context.takeScreenshot("update-ready");
        check(Files.exists(game.mods().resolve(OLD)), "the game still runs");
        ModSwap.swap(game.mods());
        check(Files.exists(game.mods().resolve(NEW)), "the new version is there");
        check(!Files.exists(game.mods().resolve(OLD)), "the old version is gone");
        check(game.settings().load().updates() == UpdateMode.ASK, "once is not for always");
        click(context, "continue");
        context.waitForScreen(TitleScreen.class);
    }

    private static void skips(ClientGameTestContext context, FakeGitHub server)
            throws IOException, VersionParsingException {
        Game game = start(context, server, UpdateMode.ASK, true);
        waitForWindow(context);
        click(context, "later");
        context.waitForScreen(TitleScreen.class);
        launch(context, server, game, true);
        waitForWindow(context);
        click(context, "skip");
        context.waitForScreen(TitleScreen.class);
        launch(context, server, game, true);
        context.waitTicks(40);
        check(context.computeOnClient(client -> client.gui.screen() instanceof TitleScreen), "asked again");
    }

    private static void installsWithoutAsking(ClientGameTestContext context, FakeGitHub server)
            throws IOException, VersionParsingException {
        Game game = start(context, server, UpdateMode.ASK, true);
        waitForWindow(context);
        click(context, "always");
        context.waitFor(client -> has(client.gui.screen(), "quit"));
        check(game.settings().load().updates() == UpdateMode.AUTOMATIC, "remembers it");
        Game next = start(context, server, UpdateMode.AUTOMATIC, true);
        Path plan = next.mods().resolve(ModSwap.FOLDER).resolve(ModSwap.PLAN);
        context.waitFor(client -> Files.exists(plan));
        context.waitTicks(20);
        check(context.computeOnClient(client -> client.gui.screen() instanceof TitleScreen), "asked");
        context.takeScreenshot("update-toast");
    }

    private static void leadsToTheDownload(ClientGameTestContext context, FakeGitHub server)
            throws IOException, VersionParsingException {
        start(context, server, UpdateMode.AUTOMATIC, false);
        waitForWindow(context);
        context.takeScreenshot("update-by-hand");
        click(context, "download");
        context.waitForScreen(ConfirmLinkScreen.class);
        context.takeScreenshot("update-link");
    }

    private static void refuses(ClientGameTestContext context, FakeGitHub server)
            throws IOException, VersionParsingException {
        Game game = start(context, server, UpdateMode.ASK, true);
        waitForWindow(context);
        click(context, "now");
        context.waitFor(client -> has(client.gui.screen(), "close") && !has(client.gui.screen(), "now"));
        context.waitTicks(20);
        context.takeScreenshot("update-refused");
        check(!Files.exists(game.mods().resolve(ModSwap.FOLDER)), "nothing waits");
        click(context, "close");
        context.waitForScreen(TitleScreen.class);
    }

    private static void showsSettings(ClientGameTestContext context) {
        context.runOnClient(
                client -> client.gui.setScreen(SettingsWindow.of(client.gui.screen(), SettingsFile.ofGame())));
        waitForWindow(context);
        click(context, "mode.automatic");
        context.takeScreenshot("update-settings");
        check(SettingsFile.ofGame().load().updates() == UpdateMode.AUTOMATIC, "chosen");
        click(context, "mode.off");
        click(context, "done");
        context.waitForScreen(TitleScreen.class);
    }

    private static void check(boolean condition, String what) {
        if (!condition) throw new AssertionError(what);
    }
}
