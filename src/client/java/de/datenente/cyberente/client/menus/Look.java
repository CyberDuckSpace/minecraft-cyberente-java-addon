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
package de.datenente.cyberente.client.menus;

import de.datenente.cyberente.cars.CarContent;
import de.datenente.cyberente.client.menus.MenuLayout.Box;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

/** A screen of a spaceship: dark, with turquoise lines and cut corners like the hexagon of the logo. */
final class Look {

    static final int TURQUOISE = 0xFF19D3FF;
    static final int LINE = 0x7019D3FF;
    static final int GOLD = 0xFFFFC93A;
    static final int TEXT = 0xFFF2FAFF;
    static final int MUTED = 0xFF8FA5BC;
    static final int INK = 0xFF07111F;

    private static final int TOP = 0xFF16304F;
    private static final int BOTTOM = 0xFF0A1525;
    private static final int ROW = 0xFF1B3553;
    private static final int ROW_HOVERED = 0xFF244668;
    private static final int ROW_CHOSEN = 0xFF14506E;
    private static final int KEY = 0xFF10243C;
    private static final int KEY_LINE = 0xFF2F87A8;
    private static final int GOLD_ROW = 0xFF3A3524;
    private static final int FIELD_LINE = 0xFF2A5470;

    /** Over a button that cannot be used now. */
    private static final int LOCKED = 0x900A1525;

    /** A picture and no item: on the title screen there are no items yet. */
    private static final Identifier DUCK = CarContent.id("textures/item/server_tab.png");

    private static final int DUCK_SIZE = 32;
    private static final int LOGO = 16;
    private static final int TITLE_GAP = 6;
    private static final int LINE_HEIGHT = 9;
    private static final int WINDOW_CORNER = 10;
    private static final int CORNER = 3;

    private Look() {}

    // region Shapes
    /** A box without its corners, with a gradient from top to bottom. */
    static void cut(GuiGraphicsExtractor graphics, Box box, int corner, int top, int bottom) {
        int cut = Math.min(corner, box.height() / 2);
        for (int i = 0; i < cut; i++) {
            int inset = cut - i;
            float part = (float) i / box.height();
            graphics.fill(
                    box.x() + inset,
                    box.y() + i,
                    box.right() - inset,
                    box.y() + i + 1,
                    ARGB.srgbLerp(part, top, bottom));
            graphics.fill(
                    box.x() + inset,
                    box.bottom() - i - 1,
                    box.right() - inset,
                    box.bottom() - i,
                    ARGB.srgbLerp(1 - part, top, bottom));
        }
        float part = (float) cut / box.height();
        graphics.fillGradient(
                box.x(),
                box.y() + cut,
                box.right(),
                box.bottom() - cut,
                ARGB.srgbLerp(part, top, bottom),
                ARGB.srgbLerp(1 - part, top, bottom));
    }

    private static void framed(GuiGraphicsExtractor graphics, Box box, int fill, int line) {
        cut(graphics, box, CORNER, line, line);
        cut(graphics, inside(box, 1), CORNER, fill, fill);
    }

    private static Box inside(Box box, int by) {
        return new Box(box.x() + by, box.y() + by, box.width() - 2 * by, box.height() - 2 * by);
    }

    private static Box of(AbstractWidget widget) {
        return new Box(widget.getX(), widget.getY(), widget.getWidth(), widget.getHeight());
    }
    // endregion

    static void window(GuiGraphicsExtractor graphics, Box window) {
        cut(graphics, inside(window, -3), WINDOW_CORNER + 2, INK, INK);
        cut(graphics, window, WINDOW_CORNER, TURQUOISE, TURQUOISE);
        cut(graphics, inside(window, 2), WINDOW_CORNER - 1, TOP, BOTTOM);
    }

    /** The duck, the title and a line below, for the box at the top of a window. */
    static void title(GuiGraphicsExtractor graphics, Font font, Component title, Box box) {
        int middle = box.y() + box.height() / 2 + 1;
        graphics.blit(
                RenderPipelines.GUI_TEXTURED,
                DUCK,
                box.x(),
                middle - LOGO / 2,
                0,
                0,
                LOGO,
                LOGO,
                DUCK_SIZE,
                DUCK_SIZE,
                DUCK_SIZE,
                DUCK_SIZE);
        int left = box.x() + LOGO + TITLE_GAP;
        // A long title takes the place of the signal
        boolean hasSignal = LOGO + TITLE_GAP + font.width(title) + 56 < box.width();
        int right = box.right() - (hasSignal ? 50 : 4);
        Component text = Component.empty().withColor(TEXT).append(title);
        int end = Math.min(right, left + font.width(text));
        graphics.textRenderer(GuiGraphicsExtractor.HoveredTextEffects.NONE)
                .acceptScrollingWithDefaultCenter(
                        text, left, end, middle - LINE_HEIGHT / 2 - 1, middle + LINE_HEIGHT / 2 + 1);
        if (hasSignal) signal(graphics, box.right() - 4, middle);
        graphics.fill(box.x(), box.bottom() - 3, box.right(), box.bottom() - 2, LINE);
    }

    /** The line of the logo that looks like a signal. */
    private static void signal(GuiGraphicsExtractor graphics, int right, int y) {
        graphics.fill(right - 26, y, right, y + 1, LINE);
        graphics.fill(right - 36, y, right - 30, y + 1, LINE);
        graphics.fill(right - 43, y, right - 40, y + 1, LINE);
    }

    /** The frame around a place for an item. */
    static void slot(GuiGraphicsExtractor graphics, int x, int y) {
        cut(graphics, new Box(x - 1, y - 1, 18, 18), 1, FIELD_LINE, FIELD_LINE);
        graphics.fill(x, y, x + 16, y + 16, ROW);
    }

    static void row(GuiGraphicsExtractor graphics, AbstractWidget row, boolean chosen) {
        int fill = chosen ? ROW_CHOSEN : row.isHovered() ? ROW_HOVERED : ROW;
        if (chosen || row.isFocused()) framed(graphics, of(row), fill, row.isFocused() ? TEXT : TURQUOISE);
        else cut(graphics, of(row), CORNER, fill, fill);
    }

    static void locked(GuiGraphicsExtractor graphics, AbstractWidget row) {
        cut(graphics, of(row), CORNER, LOCKED, LOCKED);
    }

    /** @param main the one button of a page */
    static void key(GuiGraphicsExtractor graphics, AbstractWidget key, boolean main) {
        int line = key.isFocused() ? TEXT : main ? GOLD : key.isHovered() ? TURQUOISE : KEY_LINE;
        int fill = main ? GOLD_ROW : key.isHovered() ? ROW : KEY;
        framed(graphics, of(key), fill, line);
    }

    static void field(GuiGraphicsExtractor graphics, AbstractWidget field) {
        framed(graphics, of(field), INK, field.isFocused() ? TURQUOISE : FIELD_LINE);
    }

    static void slider(GuiGraphicsExtractor graphics, AbstractWidget slider, double part, boolean moving) {
        field(graphics, slider);
        int room = slider.getWidth() - 2;
        int end = slider.getX() + 1 + (int) Math.round(part * room);
        graphics.fill(slider.getX() + 1, slider.getBottom() - 4, end, slider.getBottom() - 2, TURQUOISE);
        int handle = Math.clamp(end - 2, slider.getX() + 2, slider.getRight() - 6);
        graphics.fill(
                handle,
                slider.getBottom() - 7,
                handle + 4,
                slider.getBottom() - 1,
                moving || slider.isHovered() ? TEXT : TURQUOISE);
    }

    // region Signs
    static void check(GuiGraphicsExtractor graphics, int x, int y, int color) {
        int[] heights = {3, 4, 5, 4, 3, 2, 1};
        for (int i = 0; i < heights.length; i++) {
            graphics.fill(x + i, y + heights[i], x + i + 1, y + heights[i] + 2, color);
        }
    }

    static void lock(GuiGraphicsExtractor graphics, int x, int y, int color) {
        graphics.fill(x, y + 4, x + 7, y + 9, color);
        graphics.fill(x + 1, y + 1, x + 2, y + 4, color);
        graphics.fill(x + 5, y + 1, x + 6, y + 4, color);
        graphics.fill(x + 2, y, x + 5, y + 1, color);
    }

    static void arrow(GuiGraphicsExtractor graphics, int x, int y, boolean left, int color) {
        for (int i = 0; i < 7; i++) {
            int out = 3 - Math.abs(3 - i);
            int at = left ? x + 3 - out : x + out;
            graphics.fill(at, y + i, at + 1, y + i + 1, color);
        }
    }

    static void cross(GuiGraphicsExtractor graphics, int x, int y, int color) {
        for (int i = 0; i < 7; i++) {
            graphics.fill(x + i, y + i, x + i + 1, y + i + 1, color);
            graphics.fill(x + 6 - i, y + i, x + 7 - i, y + i + 1, color);
        }
    }
    // endregion
}
