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

import java.util.List;
import java.util.stream.Stream;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/**
 * A menu of the server, ready to be drawn.
 *
 * @param number names it in the answers
 * @param page from 1
 * @param exit the way out at the bottom; null for a question
 * @param search null if there is none
 */
record ServerMenu(
        int number,
        Kind kind,
        Component title,
        List<Component> texts,
        List<Input> inputs,
        List<Entry> tabs,
        List<Entry> buttons,
        int columns,
        int page,
        int pages,
        @Nullable Entry previous,
        @Nullable Entry next,
        @Nullable Entry exit,
        @Nullable Search search) {

    enum Kind {
        LIST,
        /** Texts or inputs with a single button; closing the window is a click on it, as in Minecraft. */
        PAGE,
        /** Like a page, but long. */
        TEXT,
        /** Yes and no. */
        QUESTION
    }

    /**
     * A button.
     *
     * @param number names it in the answers
     * @param hint for the mouse over it
     * @param closes the server does not need to know about a click, the window only closes
     */
    record Entry(
            int number,
            Component label,
            @Nullable Component hint,
            @Nullable Icon icon,
            boolean chosen,
            boolean locked,
            boolean closes) {}

    /**
     * @param item id of the item of Minecraft
     * @param data the item with its own look as compressed NBT; null if there is none
     */
    record Icon(String item, byte @Nullable [] data) {}

    /** @param start looks for the text; an empty one shows everything again */
    record Search(Entry start, Input.Text field) {}

    /** Something to fill in. */
    sealed interface Input {

        String key();

        Component label();

        /** What is there at first. */
        Object initial();

        record Text(String key, Component label, String initial, int max) implements Input {}

        record Choice(String key, Component label, String initial, List<Option> options) implements Input {}

        record Range(String key, Component label, Float initial, float min, float max, float step) implements Input {}
    }

    record Option(String id, Component label) {}

    /** Whether this is the same menu again, for example after a switch in it: then the player stays where he is. */
    boolean continues(ServerMenu before) {
        return this.kind == before.kind && this.title.equals(before.title);
    }

    /** What closing the window means: a click on this button; null if nothing. */
    @Nullable Entry onEscape() {
        return this.kind == Kind.QUESTION ? this.buttons.getLast() : this.exit;
    }

    /** Whether closing the whole window at once is a click, too. */
    boolean isPage() {
        return this.kind == Kind.PAGE || this.kind == Kind.TEXT;
    }

    Stream<Entry> turns() {
        return Stream.of(this.previous, this.next).filter(entry -> entry != null);
    }
}
