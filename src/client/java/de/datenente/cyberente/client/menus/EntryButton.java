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

import com.mojang.blaze3d.platform.cursor.CursorTypes;
import de.datenente.cyberente.client.menus.ServerMenu.Entry;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.TextAlignment;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.ItemStack;

/** A button of the server. What it looks like depends on where it is in the window. */
final class EntryButton extends AbstractButton {

    static final int KEY_HEIGHT = 18;

    private static final int ICON = 16;
    private static final int PADDING = 6;
    private static final int SIGN = 7;
    private static final String CHOSEN = "cyberente_addon.menu.chosen";
    private static final String LOCKED = "cyberente_addon.menu.locked";

    enum Place {
        /** In the list, with picture, mark and lock. */
        ROW,
        TAB,
        /** At the bottom. */
        KEY,
        /** The only button of a page. */
        MAIN_KEY,
        PREVIOUS,
        NEXT,
        /** Ends the search. */
        CROSS
    }

    private final Font font = Minecraft.getInstance().font;
    private final Entry entry;
    private final Place place;
    private final ItemStack icon;
    private final Consumer<Entry> onPress;

    EntryButton(Entry entry, Place place, ItemStack icon, Consumer<Entry> onPress) {
        super(0, 0, 0, place == Place.TAB || place == Place.ROW ? MenuLayout.ROW : KEY_HEIGHT, entry.label());
        this.entry = entry;
        this.place = place;
        this.icon = icon;
        this.onPress = onPress;
    }

    Entry entry() {
        return this.entry;
    }

    /** With everything in it. */
    int fullWidth() {
        return this.font.width(this.entry.label()) + textLeft() + PADDING;
    }

    /** What a button in the list needs, with picture and sign. */
    static int rowWidth(Entry entry, Font font) {
        int sign = entry.chosen() || entry.locked() ? SIGN + PADDING / 2 : 0;
        return ICON + PADDING + 2 + font.width(entry.label()) + sign + PADDING;
    }

    /** For a tab that only has room for its picture. */
    static int smallWidth() {
        return ICON + 2 * PADDING;
    }

    /** The hint, and the whole text if the button cuts it off. After the width is known. */
    EntryButton withTooltip() {
        boolean isSign = this.place == Place.PREVIOUS || this.place == Place.NEXT || this.place == Place.CROSS;
        boolean isCut = isSign || this.font.width(this.entry.label()) > textRight() - textLeft();
        Component hint = this.entry.hint();
        if (isCut) {
            Component label = this.entry.label();
            Component both = hint == null
                    ? label
                    : Component.empty()
                            .append(label)
                            .append(CommonComponents.NEW_LINE)
                            .append(hint);
            // The label is read out anyway
            setTooltip(Tooltip.create(both, hint == null ? CommonComponents.EMPTY : hint));
        } else if (hint != null) {
            setTooltip(Tooltip.create(hint));
        }
        return this;
    }

    @Override
    public void onPress(InputWithModifiers input) {
        if (!this.entry.locked()) this.onPress.accept(this.entry);
    }

    @Override
    public void playDownSound(SoundManager sounds) {
        if (!this.entry.locked()) super.playDownSound(sounds);
    }

    // region Drawing
    private int textLeft() {
        return this.icon.isEmpty() ? PADDING : ICON + PADDING + 2;
    }

    private int textRight() {
        boolean hasSign = this.place == Place.ROW && (this.entry.chosen() || this.entry.locked());
        return getWidth() - PADDING - (hasSign ? SIGN + PADDING / 2 : 0);
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        int signY = getY() + (getHeight() - SIGN) / 2;
        int signX = getX() + (getWidth() - SIGN / 2) / 2;
        switch (this.place) {
            case ROW -> row(graphics, signY);
            case TAB -> tab(graphics);
            case KEY, MAIN_KEY -> {
                Look.key(graphics, this, this.place == Place.MAIN_KEY);
                text(graphics, PADDING, Look.TEXT, true);
            }
            case PREVIOUS, NEXT -> {
                Look.key(graphics, this, false);
                Look.arrow(graphics, signX, signY, this.place == Place.PREVIOUS, Look.TEXT);
            }
            case CROSS ->
                Look.cross(
                        graphics,
                        getX() + (getWidth() - SIGN) / 2,
                        signY,
                        isHoveredOrFocused() ? Look.TEXT : Look.MUTED);
        }
    }

    private void row(GuiGraphicsExtractor graphics, int signY) {
        Look.row(graphics, this, this.entry.chosen());
        icon(graphics);
        text(graphics, textLeft(), Look.TEXT, false);
        int signX = getRight() - PADDING - SIGN;
        if (this.entry.locked()) {
            Look.locked(graphics, this);
            Look.lock(graphics, signX, signY - 1, Look.MUTED);
        } else if (this.entry.chosen()) {
            Look.check(graphics, signX, signY - 1, Look.TURQUOISE);
        }
    }

    private void tab(GuiGraphicsExtractor graphics) {
        icon(graphics);
        boolean bright = this.entry.chosen() || isHoveredOrFocused();
        boolean hasText = this.icon.isEmpty() || getWidth() > smallWidth();
        if (hasText) text(graphics, textLeft(), bright ? Look.TEXT : Look.MUTED, false);
        int line = this.entry.chosen() ? Look.TURQUOISE : isFocused() ? Look.TEXT : isHovered() ? Look.LINE : 0;
        if (line != 0) graphics.fill(getX(), getBottom() - 3, getRight(), getBottom() - 1, line);
    }

    private void icon(GuiGraphicsExtractor graphics) {
        if (!this.icon.isEmpty()) graphics.item(this.icon, getX() + PADDING - 2, getY() + (getHeight() - ICON) / 2);
    }

    /** One that is too long moves. */
    private void text(GuiGraphicsExtractor graphics, int left, int color, boolean centered) {
        Component text = Component.empty().withColor(ARGB.opaque(color)).append(this.entry.label());
        int from = getX() + left;
        int to = getX() + textRight();
        ActiveTextCollector output = graphics.textRenderer(GuiGraphicsExtractor.HoveredTextEffects.NONE);
        if (centered || this.font.width(text) > to - from) {
            output.acceptScrollingWithDefaultCenter(text, from, to, getY(), getBottom());
        } else {
            output.accept(TextAlignment.LEFT, from, getY() + (getHeight() - 8) / 2, text);
        }
    }

    @Override
    protected void handleCursor(GuiGraphicsExtractor graphics) {
        if (this.entry.locked() && isHovered()) graphics.requestCursor(CursorTypes.NOT_ALLOWED);
        else super.handleCursor(graphics);
    }
    // endregion

    // region Narrator
    @Override
    protected MutableComponent createNarrationMessage() {
        Component label = this.entry.label();
        if (this.entry.locked()) label = Component.translatable(LOCKED, label);
        else if (this.entry.chosen()) label = Component.translatable(CHOSEN, label);
        return wrapDefaultNarrationMessage(label);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
    // endregion
}
