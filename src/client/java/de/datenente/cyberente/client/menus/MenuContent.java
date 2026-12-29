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

import de.datenente.cyberente.client.menus.ServerMenu.Entry;
import de.datenente.cyberente.client.menus.ServerMenu.Input;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;

/**
 * Puts the texts, inputs and buttons of a menu below each other.
 *
 * @param values what is filled in, by the key of the input; changes with the inputs
 * @param onLink for a link in a text
 */
record MenuContent(ServerMenu menu, Map<String, Object> values, Font font, Consumer<ClickEvent> onLink) {

    private static final int LABEL = 11;
    private static final int GAP = 6;
    private static final int ROW = MenuLayout.ROW + MenuLayout.GAP;

    int height(int width, int columns) {
        int height = 0;
        for (Component text : this.menu.texts()) height += MenuText.height(text, width, this.font) + GAP;
        for (Input input : this.menu.inputs()) height += (hasLabel(input) ? LABEL : 0) + MenuInputs.HEIGHT + GAP;
        int rows = Math.ceilDiv(this.menu.buttons().size(), columns);
        return rows == 0 ? height : height + rows * ROW - MenuLayout.GAP;
    }

    void fill(MenuBody body, MenuLayout layout, Function<Entry, EntryButton> buttons) {
        int width = layout.body().width();
        int top = 0;
        for (Component text : this.menu.texts()) {
            top = add(body, text(text, this.menu.isPage() ? Look.TEXT : Look.MUTED, width), top);
        }
        for (Input input : this.menu.inputs()) {
            if (hasLabel(input)) {
                body.add(text(input.label(), Look.MUTED, width), 0, top);
                top += LABEL;
            }
            AbstractWidget control =
                    MenuInputs.of(input, this.values.get(input.key()), value -> this.values.put(input.key(), value));
            control.setWidth(width);
            top = add(body, control, top);
        }
        int columns = layout.columns();
        int buttonWidth = (width - (columns - 1) * MenuLayout.GAP) / columns;
        for (int i = 0; i < this.menu.buttons().size(); i++) {
            EntryButton button = buttons.apply(this.menu.buttons().get(i));
            button.setWidth(buttonWidth);
            body.add(button.withTooltip(), i % columns * (buttonWidth + MenuLayout.GAP), top + i / columns * ROW);
        }
    }

    private MenuText text(Component text, int color, int width) {
        return new MenuText(text, color, width, this.font, this.onLink);
    }

    private static int add(MenuBody body, AbstractWidget widget, int top) {
        body.add(widget, 0, top);
        return top + widget.getHeight() + GAP;
    }

    /** The others have it in the control. */
    private static boolean hasLabel(Input input) {
        return input instanceof Input.Text;
    }
}
