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

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntBinaryOperator;

/**
 * Where everything of the window is, in GUI pixels. The window is as high as its content and never larger than the
 * screen; what does not fit scrolls.
 *
 * @param tabs empty if there are none
 * @param search empty if there is none
 * @param footer empty if there is none
 * @param columns of the buttons
 */
record MenuLayout(Box window, Box title, Box tabs, Box search, Box body, Box footer, int columns) {

    static final int GAP = 2;
    static final int ROW = 19;

    /** Between the window and the edge of the screen; the dark frame is in it. */
    private static final int MARGIN = 6;

    private static final int PADDING = 12;
    private static final int ONE_COLUMN = 264;
    private static final int TWO_COLUMNS = 340;

    /** For long texts on the buttons, as long as the screen has room. */
    private static final int MAX_TWO_COLUMNS = 440;

    /** Narrower buttons have no room for their text. */
    private static final int MIN_BUTTON = 114;

    private static final int TITLE = 32;

    /** On a low screen. */
    private static final int LOW = 200;

    private static final int LOW_TITLE = 20;
    private static final int TABS = 18;
    private static final int SEARCH = 22;
    private static final int FOOTER = 26;
    private static final int BOTTOM = 8;
    private static final int MAX_BODY = 300;

    /** For a list with pages or a search, so the window does not jump. */
    private static final int STEADY_ROWS = 7;

    record Box(int x, int y, int width, int height) {

        int right() {
            return this.x + this.width;
        }

        int bottom() {
            return this.y + this.height;
        }

        boolean isEmpty() {
            return this.height == 0;
        }
    }

    /**
     * @param buttonWidth of the button with the longest text
     * @param steady the body keeps its height if there is less in it
     */
    record Parts(boolean tabs, boolean search, boolean footer, int columns, int buttonWidth, boolean steady) {}

    /** @param content the height of what is in the body, for its width and the number of columns */
    static MenuLayout of(int screenWidth, int screenHeight, Parts parts, IntBinaryOperator content) {
        int width = Math.min(screenWidth - 2 * MARGIN, parts.columns() > 1 ? twoColumns(parts) : ONE_COLUMN);
        int inner = width - 2 * PADDING;
        int columns = parts.columns() > 1 && (inner - GAP) / 2 >= MIN_BUTTON ? 2 : 1;

        int title = screenHeight < LOW ? LOW_TITLE : TITLE;
        int tabs = parts.tabs() ? TABS : 0;
        int search = parts.search() ? SEARCH : 0;
        int footer = parts.footer() ? FOOTER : 0;
        int around = title + tabs + search + footer + BOTTOM;
        int wanted = Math.min(MAX_BODY, content.applyAsInt(inner, columns));
        if (parts.steady()) wanted = Math.max(wanted, STEADY_ROWS * (ROW + GAP));
        int body = Math.max(ROW, Math.min(wanted, screenHeight - 2 * MARGIN - around));

        int x = (screenWidth - width) / 2;
        int y = Math.max(0, (screenHeight - around - body) / 2);
        int left = x + PADDING;
        Box window = new Box(x, y, width, around + body);
        Box titleBox = new Box(left, y, inner, title);
        Box tabBox = new Box(left, titleBox.bottom(), inner, tabs);
        Box searchBox = new Box(left, tabBox.bottom(), inner, search);
        Box bodyBox = new Box(left, searchBox.bottom(), inner, body);
        Box footerBox = new Box(left, bodyBox.bottom() + (footer == 0 ? 0 : BOTTOM / 2), inner, footer);
        return new MenuLayout(window, titleBox, tabBox, searchBox, bodyBox, footerBox, columns);
    }

    private static int twoColumns(Parts parts) {
        return Math.clamp(2 * parts.buttonWidth() + GAP + 2 * PADDING, TWO_COLUMNS, MAX_TWO_COLUMNS);
    }

    /**
     * How wide the tabs are.
     *
     * @param full with picture and text
     * @param small of a tab with only its picture; the chosen one keeps its text as long as it fits
     */
    static List<Integer> tabWidths(List<Integer> full, int small, int chosen, int width) {
        int gaps = GAP * (full.size() - 1);
        if (full.stream().mapToInt(Integer::intValue).sum() + gaps <= width) return full;
        int others = small * (full.size() - 1);
        List<Integer> widths = new ArrayList<>();
        for (int i = 0; i < full.size(); i++) {
            int rest = width - gaps - others;
            widths.add(i == chosen ? Math.max(small, Math.min(full.get(i), rest)) : small);
        }
        return widths;
    }
}
