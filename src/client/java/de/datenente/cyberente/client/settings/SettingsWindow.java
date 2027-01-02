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

import de.datenente.cyberente.client.menus.OwnWindow;
import de.datenente.cyberente.client.menus.OwnWindow.Choice;
import de.datenente.cyberente.client.menus.OwnWindow.Content;
import de.datenente.cyberente.client.menus.OwnWindow.Style;
import de.datenente.cyberente.client.modes.ModeFrame;
import de.datenente.cyberente.client.settings.ModSettings.UpdateMode;
import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/** What can be set up in the mod. Every click is saved at once. */
public final class SettingsWindow {

    private static final String UPDATE = "cyberente_addon.update.";
    private static final String FRAME = "cyberente_addon.mode_frame";

    private SettingsWindow() {}

    /** @param behind comes back when the window closes */
    public static OwnWindow of(@Nullable Screen behind, SettingsFile file) {
        return new OwnWindow(behind, window -> content(window, file));
    }

    private static Content content(OwnWindow window, SettingsFile file) {
        ModSettings now = file.load();
        List<Choice> choices = new ArrayList<>();
        for (UpdateMode mode : UpdateMode.values()) {
            choices.add(choice(
                    UPDATE + "mode." + mode.key(),
                    null,
                    mode == now.updates(),
                    () -> change(window, file, settings -> settings.with(mode))));
        }
        boolean hasFrame = now.modeFrame();
        choices.add(choice(
                FRAME + (hasFrame ? ".on" : ".off"),
                Component.translatable(FRAME + ".hint"),
                hasFrame,
                () -> change(window, file, settings -> settings.withModeFrame(!hasFrame))));
        choices.add(new Choice(Component.translatable(UPDATE + "done"), null, Style.USUAL, window::onClose));
        return new Content(
                Component.translatable(UPDATE + "settings"),
                List.of(Component.translatable(UPDATE + "settings.about")),
                choices,
                1);
    }

    private static Choice choice(String key, @Nullable Component hint, boolean isChosen, Runnable action) {
        return new Choice(Component.translatable(key), hint, isChosen ? Style.CHOSEN_OPTION : Style.OPTION, action);
    }

    private static void change(OwnWindow window, SettingsFile file, UnaryOperator<ModSettings> change) {
        file.change(change);
        ModeFrame.switchTo(file.load().modeFrame());
        window.show(content(window, file));
    }
}
