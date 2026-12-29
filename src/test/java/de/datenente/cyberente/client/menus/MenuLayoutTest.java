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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.client.menus.MenuLayout.Box;
import de.datenente.cyberente.client.menus.MenuLayout.Parts;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class MenuLayoutTest {

    private static final Parts EVERYTHING = new Parts(true, true, true, 2, 500, true);

    /** From a small window up to a large screen without any scale. */
    @Test
    void everythingStaysInTheWindowAndTheWindowOnTheScreen() {
        for (int width : List.of(214, 320, 427, 640, 1920)) {
            for (int height : List.of(150, 180, 240, 360, 1080)) {
                for (int content : List.of(0, 100, 5000)) {
                    MenuLayout layout = MenuLayout.of(width, height, EVERYTHING, (inner, columns) -> content);
                    Box window = layout.window();
                    String size = width + "x" + height + " " + layout;
                    assertTrue(window.x() >= 0 && window.right() <= width, size);
                    assertTrue(window.y() >= 0 && window.bottom() <= height, size);
                    int bottom = window.y();
                    for (Box part :
                            List.of(layout.title(), layout.tabs(), layout.search(), layout.body(), layout.footer())) {
                        assertTrue(part.y() >= bottom, size);
                        assertTrue(part.x() >= window.x() && part.right() <= window.right(), size);
                        bottom = part.bottom();
                    }
                    assertTrue(bottom <= window.bottom(), size);
                }
            }
        }
    }

    @Test
    void theWindowIsAsHighAsItsContent() {
        Parts list = new Parts(false, false, true, 1, 0, false);
        int small =
                MenuLayout.of(640, 360, list, (inner, columns) -> 50).window().height();
        assertEquals(
                small + 30,
                MenuLayout.of(640, 360, list, (inner, columns) -> 80).window().height());
        assertTrue(
                MenuLayout.of(640, 360, list, (inner, columns) -> 50).search().isEmpty());
    }

    @Test
    void aListWithPagesDoesNotJump() {
        Parts pages = new Parts(false, false, true, 1, 0, true);
        assertEquals(
                MenuLayout.of(640, 360, pages, (inner, columns) -> 140).window(),
                MenuLayout.of(640, 360, pages, (inner, columns) -> 20).window());
    }

    @Test
    void aNarrowScreenHasOneColumn() {
        assertEquals(
                2, MenuLayout.of(320, 240, EVERYTHING, (inner, columns) -> 0).columns());
        assertEquals(
                1, MenuLayout.of(214, 240, EVERYTHING, (inner, columns) -> 0).columns());
        assertEquals(
                1,
                MenuLayout.of(640, 240, new Parts(false, false, true, 1, 0, false), (inner, columns) -> 0)
                        .columns());
    }

    @Test
    void longTextsMakeTheWindowWider() {
        assertEquals(340, widthFor(640, 100));
        assertEquals(26 + 2 * 180, widthFor(640, 180));
        assertEquals(440, widthFor(640, 900));
        assertEquals(320 - 12, widthFor(320, 180));
    }

    private static int widthFor(int screen, int button) {
        Parts parts = new Parts(false, false, true, 2, button, false);
        return MenuLayout.of(screen, 360, parts, (inner, columns) -> 0).window().width();
    }

    @Test
    void tabsWithoutRoomOnlyShowTheirPictures() {
        assertEquals(List.of(60, 70), MenuLayout.tabWidths(List.of(60, 70), 28, 0, 200));
        assertEquals(List.of(28, 70, 28), MenuLayout.tabWidths(List.of(60, 70, 80), 28, 1, 150));
        List<Integer> seven =
                MenuLayout.tabWidths(Stream.generate(() -> 90).limit(7).toList(), 28, 3, 240);
        assertEquals(60, seven.get(3));
        assertTrue(seven.stream().mapToInt(Integer::intValue).sum() + 6 * MenuLayout.GAP <= 240);
    }
}
