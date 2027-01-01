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

import de.datenente.cyberente.client.menus.OwnWindow;
import de.datenente.cyberente.client.menus.OwnWindow.Content;
import net.minecraft.client.gui.screens.Screen;
import org.jspecify.annotations.Nullable;

/** Whether the mod asks before updates. A click counts at once. */
final class UpdateSettingsWindow {

    private UpdateSettingsWindow() {}

    static OwnWindow of(@Nullable Screen behind, SettingsFile file) {
        return new OwnWindow(behind, window -> content(window, file));
    }

    private static Content content(OwnWindow window, SettingsFile file) {
        return UpdateWindows.settings(
                file.load().mode(),
                mode -> {
                    file.change(settings -> settings.with(mode));
                    window.show(content(window, file));
                },
                window::onClose);
    }
}
