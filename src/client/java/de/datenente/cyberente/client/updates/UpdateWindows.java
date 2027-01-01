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

import de.datenente.cyberente.client.menus.OwnWindow.Choice;
import de.datenente.cyberente.client.menus.OwnWindow.Content;
import de.datenente.cyberente.client.menus.OwnWindow.Style;
import de.datenente.cyberente.client.updates.UpdateSettings.Mode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/** What the windows about updates say. */
final class UpdateWindows {

    private static final String TEXT = "cyberente_addon.update.";

    private UpdateWindows() {}

    /** What the buttons of {@link #offer} do. */
    interface Answers {
        void now();

        void always();

        void later();

        void skip();

        void download();
    }

    static Component text(String key, Object... values) {
        return Component.translatable(TEXT + key, values);
    }

    private static Choice button(String key, Style style, Runnable action) {
        return new Choice(text(key), null, style, action);
    }

    private static Choice withHint(String key, Runnable action) {
        return new Choice(text(key), text(key + ".hint"), Style.USUAL, action);
    }

    /** @param canInstall otherwise the player has to download it himself */
    static Content offer(Release release, String running, boolean canInstall, Answers answers) {
        List<Component> texts = new ArrayList<>();
        texts.add(text("offer", release.version().getFriendlyString(), running));
        release.changes().stream()
                .map(change -> Component.literal("• " + change))
                .reduce((all, next) -> all.append("\n").append(next))
                .ifPresent(changes -> texts.add(changes.withStyle(ChatFormatting.GRAY)));
        if (!canInstall) texts.add(text("by_hand"));
        List<Choice> choices = canInstall
                ? List.of(button("now", Style.MAIN, answers::now), withHint("always", answers::always))
                : List.of(button("download", Style.MAIN, answers::download));
        List<Choice> others = List.of(withHint("later", answers::later), withHint("skip", answers::skip));
        return new Content(
                text("title"),
                texts,
                Stream.concat(choices.stream(), others.stream()).toList(),
                canInstall ? 2 : 1);
    }

    static Content loading(Release release, Runnable close) {
        return new Content(
                text("title"),
                List.of(text("loading", release.version().getFriendlyString())),
                List.of(button("close", Style.USUAL, close)),
                1);
    }

    static Content ready(Release release, Runnable quit, Runnable close) {
        return new Content(
                text("title"),
                List.of(text("ready", release.version().getFriendlyString())),
                List.of(button("continue", Style.MAIN, close), button("quit", Style.USUAL, quit)),
                2);
    }

    static Content refused(UpdateRefused.Reason reason, Runnable download, Runnable close) {
        Choice end = button("close", Style.USUAL, close);
        return new Content(
                text("title"),
                List.of(text("nothing_installed"), Component.translatable(reason.key())),
                reason.canDownload() ? List.of(button("download", Style.MAIN, download), end) : List.of(end),
                reason.canDownload() ? 2 : 1);
    }

    static Content settings(Mode chosen, Consumer<Mode> choose, Runnable close) {
        Stream<Choice> modes = Arrays.stream(Mode.values())
                .map(mode -> new Choice(
                        text("mode." + mode.key()),
                        null,
                        mode == chosen ? Style.CHOSEN_OPTION : Style.OPTION,
                        () -> choose.accept(mode)));
        return new Content(
                text("settings"),
                List.of(text("settings.about")),
                Stream.concat(modes, Stream.of(button("done", Style.USUAL, close)))
                        .toList(),
                1);
    }
}
