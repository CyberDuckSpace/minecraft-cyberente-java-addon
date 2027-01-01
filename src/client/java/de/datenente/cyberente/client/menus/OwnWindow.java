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

import de.datenente.cyberente.client.menus.EntryButton.Place;
import de.datenente.cyberente.client.menus.MenuLayout.Parts;
import de.datenente.cyberente.client.menus.ServerMenu.Entry;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.IntStream;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** A window of the mod itself in the look of {@link MenuScreen}: texts and buttons, without a server. */
public final class OwnWindow extends Screen {

    /** How a button looks. */
    public enum Style {
        /** The one most players want. */
        MAIN,
        USUAL,
        OPTION,
        CHOSEN_OPTION
    }

    /** @param hint for the mouse over it */
    public record Choice(Component label, @Nullable Component hint, Style style, Runnable action) {}

    /** @param columns of the buttons, 1 or 2 */
    public record Content(Component title, List<Component> texts, List<Choice> choices, int columns) {}

    private final @Nullable Screen behind;
    private Content content;
    private @Nullable MenuLayout layout;

    /**
     * @param behind comes back when the window closes
     * @param first what is in it at first; the buttons may need the window
     */
    public OwnWindow(@Nullable Screen behind, Function<OwnWindow, Content> first) {
        // Changes with the content, see getTitle
        super(CommonComponents.EMPTY);
        this.behind = behind;
        this.content = first.apply(this);
    }

    /** Something else in the same window. */
    public void show(Content next) {
        this.content = next;
        rebuildWidgets();
        triggerImmediateNarration(false);
    }

    @Override
    protected void init() {
        List<Entry> entries = IntStream.range(0, this.content.choices().size())
                .mapToObj(this::entry)
                .toList();
        ServerMenu menu = new ServerMenu(
                0,
                ServerMenu.Kind.PAGE,
                this.content.title(),
                this.content.texts(),
                List.of(),
                List.of(),
                entries,
                this.content.columns(),
                1,
                1,
                null,
                null,
                null,
                null);
        int longest = entries.stream()
                .mapToInt(entry -> EntryButton.rowWidth(entry, this.font))
                .max()
                .orElse(0);
        MenuContent inside = new MenuContent(menu, Map.of(), this.font, link -> {});
        this.layout = MenuLayout.of(
                this.width,
                this.height,
                new Parts(false, false, false, menu.columns(), longest, false),
                inside::height);
        MenuBody body = new MenuBody(this.layout.body());
        inside.fill(body, this.layout, this::button);
        addRenderableWidget(body);
    }

    private Entry entry(int number) {
        Choice choice = this.content.choices().get(number);
        boolean isChosen = choice.style() == Style.CHOSEN_OPTION;
        return new Entry(number, choice.label(), choice.hint(), null, isChosen, false, false);
    }

    private EntryButton button(Entry entry) {
        Choice choice = this.content.choices().get(entry.number());
        Place place = switch (choice.style()) {
            case MAIN -> Place.MAIN_KEY;
            case USUAL -> Place.KEY;
            case OPTION, CHOSEN_OPTION -> Place.ROW;
        };
        return new EntryButton(
                entry, place, ItemStack.EMPTY, pressed -> choice.action().run());
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(this.behind);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractBackground(graphics, mouseX, mouseY, a);
        Look.window(graphics, this.layout.window());
        Look.title(graphics, this.font, this.content.title(), this.layout.title());
    }

    @Override
    public Component getTitle() {
        return this.content.title();
    }

    /** The title and what is written above the buttons. */
    @Override
    public Component getNarrationMessage() {
        List<Component> parts = new ArrayList<>(List.of(this.content.title()));
        parts.addAll(this.content.texts());
        return CommonComponents.joinForNarration(parts.toArray(Component[]::new));
    }
}
