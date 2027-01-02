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
package de.datenente.cyberente.client.modes;

import de.datenente.cyberente.CyberEnte;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Util;
import org.jspecify.annotations.Nullable;

/**
 * The glowing frame around the screen while the player is in a special mode of the CyberEnte server, like vanished or
 * building. The server says the colour; it lies below everything else on the screen and is gone with F1.
 */
public final class ModeFrame {

    /** In the pixels of the interface. */
    private static final int WIDTH = 12;

    private static final float BRIGHTEST = 0.75f;

    /** How much it gets darker and brighter again. */
    private static final float BREATH = 0.2f;

    private static final int BREATH_MILLIS = 3000;

    private static boolean isOn;

    /** Null while he is in no mode. */
    private static @Nullable Integer color;

    private ModeFrame() {}

    /** @param isOn whether the player wants it */
    public static void register(boolean isOn) {
        switchTo(isOn);
        HudElementRegistry.attachElementAfter(
                VanillaHudElements.MISC_OVERLAYS,
                Identifier.fromNamespaceAndPath(CyberEnte.MOD_ID, "mode_frame"),
                (graphics, time) -> draw(graphics));
        ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> show(null));
        // A proxy moves him to another server without an end of the connection
        ClientPlayConnectionEvents.JOIN.register((listener, sender, client) -> show(null));
    }

    /** The setting of the player; works at once. */
    public static void switchTo(boolean on) {
        isOn = on;
    }

    /** @param rgb null takes it away */
    public static void show(@Nullable Integer rgb) {
        color = rgb;
    }

    /** Null while there is no frame to see. */
    public static @Nullable Integer visibleColor() {
        return isOn ? color : null;
    }

    private static void draw(GuiGraphicsExtractor graphics) {
        Integer rgb = visibleColor();
        if (rgb == null) return;
        float breath = BRIGHTEST - BREATH * breath(Util.getMillis());
        for (int i = 0; i < WIDTH; i++) {
            int edge = ARGB.color(breath * strength(i), rgb);
            graphics.outline(i, i, graphics.guiWidth() - 2 * i, graphics.guiHeight() - 2 * i, edge);
        }
    }

    /** From 0 to 1 and back. */
    static float breath(long millis) {
        double turn = (double) (millis % BREATH_MILLIS) / BREATH_MILLIS;
        return (float) (1 - Math.cos(turn * 2 * Math.PI)) / 2;
    }

    /** Full at the edge, soon weaker towards the middle. */
    static float strength(int line) {
        float left = 1 - (float) line / WIDTH;
        return left * left;
    }
}
