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

import com.mojang.blaze3d.platform.InputConstants;
import de.datenente.cyberente.client.menus.EntryButton.Place;
import de.datenente.cyberente.client.menus.MenuLayout.Box;
import de.datenente.cyberente.client.menus.MenuLayout.Parts;
import de.datenente.cyberente.client.menus.ServerMenu.Entry;
import de.datenente.cyberente.client.menus.ServerMenu.Input;
import de.datenente.cyberente.client.menus.ServerMenu.Search;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.navigation.FocusNavigationEvent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * The window of the server's menus. It stays the same while the player goes from one menu to the next: {@link #show}
 * replaces what is in it. A click only goes to the server, which answers with the next menu or closes the window.
 *
 * <p>Keys: arrows and Tab move, Enter presses, Escape goes back, the key of the inventory closes everything, Page Up
 * and Page Down turn the pages, Ctrl+Tab the tabs, Ctrl+F searches.
 */
final class MenuScreen extends Screen {

    /** Without an answer of the server the buttons work again after this time. */
    private static final int MAX_WAIT_TICKS = 100;

    /**
     * How long the window stays after the server ended a menu because of a click. Many of the next menus need the
     * database first and come a moment later; without this time the world would flash up in between.
     */
    private static final int CLOSING_TICKS = 6;

    private static final int LOGO = 16;
    private static final int TEXT_GAP = 6;
    private static final int LINE_HEIGHT = 9;
    private static final int SMALL_KEY = 20;
    private static final int MIN_KEY = 90;

    private final Consumer<String> server;
    private final ItemStack logo = MenuIcons.logo();

    private ServerMenu menu;

    /** What is filled in, by the key of the input. */
    private final Map<String, Object> values = new HashMap<>();

    private String searched = "";

    private @Nullable MenuLayout layout;
    private @Nullable MenuBody body;
    private MenuInputs.@Nullable Field searchField;

    /** Counts up while the server has not answered a click; 0 if there is none. */
    private int waiting;

    /** The server knows that this menu is over. */
    private boolean closedByServer;

    /** Counts down to the end of the window, after {@link #closedByServer}. */
    private int closing;

    /** This window is gone, also for the server. A dialog above it would bring it back. */
    private boolean over;

    /** The game sets this window again after it ran the command of a link. */
    private boolean clickingLink;

    /** The player closed everything; the page still had to tell the server. */
    private boolean leaving;

    /** @param server gets the answers ({@link MenuAnswer}) */
    MenuScreen(ServerMenu menu, Consumer<String> server) {
        super(menu.title());
        this.server = server;
        this.menu = menu;
        fillIn(menu, null);
    }

    ServerMenu menu() {
        return this.menu;
    }

    // region Next menu
    /** Another menu, or this one again after a click. */
    void show(ServerMenu next) {
        if (this.leaving) {
            this.closedByServer = false;
            this.menu = next;
            this.minecraft.gui.setScreen(null);
            return;
        }
        ServerMenu before = this.menu;
        boolean same = next.continues(before);
        boolean samePage = same && next.page() == before.page() && this.searched.equals(searchedIn(next));
        double scrolled = this.body == null ? 0 : this.body.scrollAmount();
        int focused = focusedNumber();
        boolean searching = this.searchField != null && this.searchField.isFocused();

        fillIn(next, same ? before : null);
        this.menu = next;
        this.waiting = 0;
        this.closedByServer = false;
        rebuildWidgets();
        if (samePage) this.body.setScrollAmount(scrolled);
        if (same && searching && this.searchField != null) focus(this.searchField);
        else if (samePage && focused >= 0) focusNumber(focused);
        triggerImmediateNarration(samePage);
    }

    private static String searchedIn(ServerMenu menu) {
        return menu.search() == null ? "" : menu.search().field().initial();
    }

    /** @param before the same menu, so what the player filled in stays; null for another one */
    private void fillIn(ServerMenu next, @Nullable ServerMenu before) {
        Map<String, Object> old = Map.copyOf(this.values);
        this.values.clear();
        for (Input input : next.inputs()) {
            boolean unchanged = before != null && before.inputs().contains(input);
            this.values.put(input.key(), unchanged ? old.get(input.key()) : input.initial());
        }
        this.searched = searchedIn(next);
    }

    private Stream<EntryButton> buttons() {
        return Stream.concat(children().stream(), this.body == null ? Stream.empty() : this.body.children().stream())
                .filter(EntryButton.class::isInstance)
                .map(EntryButton.class::cast);
    }

    /** -1 if no button has the focus. */
    private int focusedNumber() {
        return buttons()
                .filter(EntryButton::isFocused)
                .mapToInt(button -> button.entry().number())
                .findFirst()
                .orElse(-1);
    }

    private void focusNumber(int number) {
        buttons()
                .filter(button -> button.entry().number() == number)
                .findFirst()
                .ifPresent(this::focus);
    }

    private void focus(GuiEventListener target) {
        ComponentPath leaf = ComponentPath.leaf(target);
        boolean inBody = this.body != null && this.body.children().contains(target);
        changeFocus(ComponentPath.path(this, inBody ? ComponentPath.path(this.body, leaf) : leaf));
    }
    // endregion

    // region Content
    @Override
    protected void init() {
        if (this.over) {
            this.minecraft.gui.setScreen(null);
            return;
        }
        boolean hasTabs = !this.menu.tabs().isEmpty();
        boolean isSteady = this.menu.pages() > 1 || this.menu.search() != null;
        Parts parts = new Parts(
                hasTabs,
                this.menu.search() != null,
                this.menu.exit() != null,
                this.menu.columns(),
                longestButton(),
                isSteady);
        MenuContent content = new MenuContent(this.menu, this.values, this.font, this::clickLink);
        this.layout = MenuLayout.of(this.width, this.height, parts, content::height);
        this.body = new MenuBody(this.layout.body());
        content.fill(this.body, this.layout, entry -> button(entry, Place.ROW));
        // In the order Tab goes through them
        addSearch();
        addTabs();
        addRenderableWidget(this.body);
        addFooter();
    }

    private int longestButton() {
        return this.menu.buttons().stream()
                .mapToInt(entry -> EntryButton.rowWidth(entry, this.font))
                .max()
                .orElse(0);
    }

    /** With a mouse nothing has the focus at first, except a text to type. */
    @Override
    protected void setInitialFocus() {
        if (this.over) return;
        this.body.children().stream()
                .filter(MenuInputs.Field.class::isInstance)
                .findFirst()
                .ifPresentOrElse(this::focus, this::focusFirstForKeys);
    }

    private void focusFirstForKeys() {
        if (!this.minecraft.getLastInputType().isKeyboard()) return;
        ComponentPath first = this.body.nextFocusPath(new FocusNavigationEvent.TabNavigation(true));
        if (first != null) changeFocus(ComponentPath.path(this, first));
        else super.setInitialFocus();
    }

    private EntryButton button(Entry entry, Place place) {
        boolean hasIcon = place == Place.ROW || place == Place.TAB;
        ItemStack icon = hasIcon ? MenuIcons.of(entry.icon(), this.minecraft) : ItemStack.EMPTY;
        return new EntryButton(entry, place, icon, this::press);
    }

    private void addTabs() {
        List<EntryButton> tabs =
                this.menu.tabs().stream().map(tab -> button(tab, Place.TAB)).toList();
        if (tabs.isEmpty()) return;
        Box box = this.layout.tabs();
        int chosen = tabs.stream()
                .map(EntryButton::entry)
                .map(Entry::chosen)
                .toList()
                .indexOf(true);
        List<Integer> widths = MenuLayout.tabWidths(
                tabs.stream().map(EntryButton::fullWidth).toList(), EntryButton.smallWidth(), chosen, box.width());
        int x = box.x();
        for (int i = 0; i < tabs.size(); i++) {
            EntryButton tab = tabs.get(i);
            tab.setWidth(widths.get(i));
            tab.setPosition(x, box.y() - 1);
            addRenderableWidget(tab.withTooltip());
            x += widths.get(i) + MenuLayout.GAP;
        }
    }

    private void addSearch() {
        Search search = this.menu.search();
        this.searchField = null;
        if (search == null) return;
        Box box = this.layout.search();
        boolean isSearching = !search.field().initial().isEmpty();
        this.searchField = new MenuInputs.Field(search.field(), this.searched, text -> this.searched = (String) text);
        this.searchField.setHint(ComponentUtils.mergeStyles(
                search.field().label(), Component.empty().withColor(Look.MUTED).getStyle()));
        this.searchField.setRectangle(
                box.width() - (isSearching ? SMALL_KEY : 0), EntryButton.KEY_HEIGHT, box.x(), box.y());
        this.searchField.setWidth(this.searchField.getWidth());
        addRenderableWidget(this.searchField);
        if (!isSearching) return;
        EntryButton end = new EntryButton(search.start(), Place.CROSS, ItemStack.EMPTY, start -> search(""));
        end.setWidth(SMALL_KEY);
        end.setPosition(this.searchField.getRight(), box.y());
        addRenderableWidget(end);
    }

    private void addFooter() {
        Entry exit = this.menu.exit();
        if (exit == null) return;
        Box box = this.layout.footer();
        boolean hasPages = this.menu.pages() > 1;
        boolean isMain = this.menu.isPage() && !exit.closes();
        EntryButton key = button(exit, isMain ? Place.MAIN_KEY : Place.KEY);
        int most = hasPages ? box.width() / 2 : box.width();
        key.setWidth(Math.clamp(key.fullWidth() + SMALL_KEY, Math.min(MIN_KEY, most), most));
        key.setPosition(hasPages ? box.x() : box.x() + (box.width() - key.getWidth()) / 2, box.y());
        addRenderableWidget(key.withTooltip());
        turn(this.menu.previous(), Place.PREVIOUS, pagesLeft() - SMALL_KEY);
        turn(this.menu.next(), Place.NEXT, box.right() - SMALL_KEY);
    }

    private void turn(@Nullable Entry entry, Place place, int x) {
        if (entry == null) return;
        EntryButton button = button(entry, place);
        button.setWidth(SMALL_KEY);
        button.setPosition(x, this.layout.footer().y());
        addRenderableWidget(button.withTooltip());
    }

    /** Where the number of the page starts. */
    private int pagesLeft() {
        return this.layout.footer().right() - SMALL_KEY - this.font.width(pages()) - TEXT_GAP * 2;
    }

    private String pages() {
        return this.menu.page() + " / " + this.menu.pages();
    }
    // endregion

    // region Clicks
    private void press(Entry entry) {
        if (entry.closes()) this.minecraft.gui.setScreen(null);
        else send(entry, this.values);
    }

    /** There is nothing to click until the next menu comes. */
    private boolean isBusy() {
        return this.waiting > 0 || this.closedByServer;
    }

    private void send(Entry entry, Map<String, Object> filled) {
        if (isBusy()) return;
        this.waiting = 1;
        this.server.accept(MenuAnswer.click(this.menu.number(), entry.number(), filled));
    }

    private void search(String text) {
        Search search = this.menu.search();
        if (search == null || isBusy()) return;
        this.searched = text;
        send(search.start(), Map.of(search.field().key(), text));
    }

    /** Links in texts do what they do in the chat. The question before a website ends the menu. */
    private void clickLink(ClickEvent event) {
        this.clickingLink = true;
        defaultHandleGameClickEvent(event, this.minecraft, event instanceof ClickEvent.OpenUrl ? null : this);
        this.clickingLink = false;
        if (this.minecraft.gui.screen() != this) removed();
    }

    /** Escape: one menu back. If the server does not answer, a second time closes the window. */
    @Override
    public void onClose() {
        Entry exit = this.menu.onEscape();
        if (exit == null || exit.locked() || isBusy()) this.minecraft.gui.setScreen(null);
        else press(exit);
    }

    /** All at once. Closing a page is a click, but the menu that follows does not open any more. */
    private void leave() {
        this.leaving = this.menu.isPage() && !isBusy();
        if (this.leaving) onClose();
        else this.minecraft.gui.setScreen(null);
    }

    /** At once, but after a click the next menu may still come. */
    void closeByServer() {
        this.closedByServer = true;
        this.closing = CLOSING_TICKS;
        if (this.waiting == 0) this.minecraft.gui.setScreen(null);
    }

    /** Also if another window takes its place. */
    @Override
    public void removed() {
        if (this.over || this.clickingLink) return;
        this.over = true;
        if (!this.closedByServer) this.server.accept(MenuAnswer.closed(this.menu.number()));
    }

    @Override
    public void tick() {
        if (this.closedByServer) {
            if (--this.closing <= 0) this.minecraft.gui.setScreen(null);
            return;
        }
        if (this.waiting > 0 && ++this.waiting > MAX_WAIT_TICKS) this.waiting = 0;
    }
    // endregion

    // region Keys
    @Override
    public boolean keyPressed(KeyEvent event) {
        boolean isTyping = focusedField() != null;
        if (event.isConfirmation() && isTyping) return confirm();
        if (event.hasControlDown() && pressWithControl(event)) return true;
        if (!isTyping && this.minecraft.options.keyInventory.matches(event)) {
            leave();
            return true;
        }
        return turnPage(event.key()) || super.keyPressed(event);
    }

    private MenuInputs.@Nullable Field focusedField() {
        GuiEventListener focused = getFocused() == this.body ? this.body.getFocused() : getFocused();
        return focused instanceof MenuInputs.Field field ? field : null;
    }

    /** Enter in a text: searches, or presses the only button. */
    private boolean confirm() {
        if (focusedField() == this.searchField) search(this.searched);
        else if (this.menu.isPage()) onClose();
        return true;
    }

    private boolean pressWithControl(KeyEvent event) {
        if (event.shortcutKey() == InputConstants.KEYCODE_F && this.searchField != null) {
            focus(this.searchField);
            return true;
        }
        if (!event.isCycleFocus() || this.menu.tabs().isEmpty()) return false;
        List<Entry> tabs = this.menu.tabs();
        int chosen = tabs.stream().map(Entry::chosen).toList().indexOf(true);
        press(tabs.get(Math.floorMod(chosen + (event.hasShiftDown() ? -1 : 1), tabs.size())));
        return true;
    }

    private boolean turnPage(int key) {
        boolean back = key == InputConstants.KEY_PAGEUP;
        if (!back && key != InputConstants.KEY_PAGEDOWN) return false;
        Entry page = back ? this.menu.previous() : this.menu.next();
        double seen = this.body.getHeight();
        boolean atEnd = back ? this.body.scrollAmount() <= 0 : this.body.scrollAmount() >= this.body.maxScrollAmount();
        if (!atEnd) this.body.setScrollAmount(this.body.scrollAmount() + (back ? -seen : seen));
        else if (page != null) press(page);
        return true;
    }
    // endregion

    // region Drawing
    /** The world stays to be seen, as behind a chest. */
    @Override
    public boolean isInGameUi() {
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractBackground(graphics, mouseX, mouseY, a);
        Look.window(graphics, this.layout.window());
        Box title = this.layout.title();
        int middle = title.y() + title.height() / 2 + 1;
        graphics.item(this.logo, title.x(), middle - LOGO / 2);
        int left = title.x() + LOGO + TEXT_GAP;
        int right = title.right() - (hasSignal() ? 50 : 4);
        Component text = Component.empty().withColor(Look.TEXT).append(this.menu.title());
        int end = Math.min(right, left + this.font.width(text));
        graphics.textRenderer(GuiGraphicsExtractor.HoveredTextEffects.NONE)
                .acceptScrollingWithDefaultCenter(
                        text, left, end, middle - LINE_HEIGHT / 2 - 1, middle + LINE_HEIGHT / 2 + 1);
        if (hasSignal()) Look.signal(graphics, title.right() - 4, middle);
        graphics.fill(title.x(), title.bottom() - 3, title.right(), title.bottom() - 2, Look.LINE);
        if (this.menu.pages() > 1) drawPage(graphics);
    }

    /** A long title takes its place. */
    private boolean hasSignal() {
        return LOGO + TEXT_GAP + this.font.width(this.menu.title()) + 56
                < this.layout.title().width();
    }

    private void drawPage(GuiGraphicsExtractor graphics) {
        int y = this.layout.footer().y() + (EntryButton.KEY_HEIGHT - 8) / 2;
        graphics.text(this.font, pages(), pagesLeft() + TEXT_GAP, y, Look.TEXT, false);
    }
    // endregion

    // region Narrator
    @Override
    public Component getTitle() {
        return this.menu.title();
    }

    /** The title and what is written above the buttons. */
    @Override
    public Component getNarrationMessage() {
        List<Component> parts = new ArrayList<>(List.of(this.menu.title()));
        parts.addAll(this.menu.texts());
        if (this.menu.pages() > 1) parts.add(Component.literal(pages()));
        return CommonComponents.joinForNarration(parts.toArray(Component[]::new));
    }
    // endregion
}
