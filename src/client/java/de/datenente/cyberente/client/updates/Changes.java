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

import java.util.ArrayList;
import java.util.List;
import org.jspecify.annotations.Nullable;

/** What players want to know from the description of a release: new features and fixes, short and without Markdown. */
final class Changes {

    private static final int MAX_LINES = 5;
    private static final int MAX_LENGTH = 90;
    private static final String HEADING = "#";
    private static final String ITEM = "- ";

    /** Headings of the release workflow ({@code release.yaml}). */
    private static final List<String> SHOWN = List.of("Neue Features", "Bugfixes", "Performance");

    private Changes() {}

    static List<String> of(@Nullable String description) {
        if (description == null) return List.of();
        List<String> changes = new ArrayList<>();
        boolean isShown = false;
        for (String line : description.lines().toList()) {
            if (line.startsWith(HEADING)) isShown = isForPlayers(line);
            else if (isShown && line.startsWith(ITEM)) changes.add(plain(line.substring(ITEM.length())));
        }
        return changes.stream()
                .filter(change -> !change.isEmpty())
                .limit(MAX_LINES)
                .toList();
    }

    private static boolean isForPlayers(String heading) {
        return SHOWN.stream().anyMatch(heading::contains);
    }

    private static String plain(String markdown) {
        String text = markdown.replaceFirst("^\\*\\*[^*]+:\\*\\*\\s*", "")
                .replaceAll("\\s*\\(\\[#\\d+]\\([^)]*\\)\\)", "")
                .replaceAll("\\[([^]]*)]\\([^)]*\\)", "$1")
                .replaceAll("[`*\\p{Cntrl}\u00a7]", "")
                .strip();
        return text.length() <= MAX_LENGTH
                ? text
                : text.substring(0, MAX_LENGTH - 1).strip() + "…";
    }
}
