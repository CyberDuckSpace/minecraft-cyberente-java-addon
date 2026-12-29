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

import de.datenente.cyberente.client.menus.MenuLayout.Box;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractContainerWidget;
import net.minecraft.client.gui.components.AbstractScrollArea;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.CommonComponents;
import org.jspecify.annotations.Nullable;

/** The middle of the window: texts, inputs and buttons. It scrolls if they do not fit. */
final class MenuBody extends AbstractContainerWidget {

    private static final int SCROLL_RATE = MenuLayout.ROW + MenuLayout.GAP;

    /** Right of the content, where the window has its padding. */
    private static final int BAR_DISTANCE = 4;

    private static final int BAR = 3;

    /** @param top from the start of the content */
    private record Placed(AbstractWidget widget, int top) {}

    private final List<Placed> parts = new ArrayList<>();
    private int contentHeight;

    MenuBody(Box box) {
        super(
                box.x(),
                box.y(),
                box.width() + BAR_DISTANCE + BAR,
                box.height(),
                CommonComponents.EMPTY,
                AbstractScrollArea.defaultSettings(SCROLL_RATE));
    }

    /** @param x and {@code top} from the start of the content */
    void add(AbstractWidget widget, int x, int top) {
        widget.setPosition(getX() + x, getY() + top);
        this.parts.add(new Placed(widget, top));
        this.contentHeight = Math.max(this.contentHeight, top + widget.getHeight());
    }

    @Override
    protected int contentHeight() {
        return this.contentHeight;
    }

    @Override
    public void setScrollAmount(double amount) {
        super.setScrollAmount(amount);
        for (Placed part : this.parts) {
            part.widget().setY(getY() + part.top() - (int) scrollAmount());
        }
    }

    /** Whoever uses the keys always sees where he is. */
    @Override
    public void setFocused(@Nullable GuiEventListener focused) {
        super.setFocused(focused);
        if (focused == null || !Minecraft.getInstance().getLastInputType().isKeyboard()) return;
        int above = getY() - focused.getRectangle().top();
        int below = focused.getRectangle().bottom() - getBottom();
        if (above > 0) setScrollAmount(scrollAmount() - above);
        else if (below > 0) setScrollAmount(scrollAmount() + below);
    }

    // region Drawing
    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        graphics.enableScissor(getX(), getY(), getRight() - BAR, getBottom());
        // Also those that are scrolled away, so they know that the mouse is gone
        for (Placed part : this.parts) part.widget().extractRenderState(graphics, mouseX, mouseY, a);
        graphics.disableScissor();
        if (!scrollable()) return;
        graphics.fill(getRight() - BAR, getY(), getRight(), getBottom(), Look.INK);
        graphics.fill(getRight() - BAR, scrollBarY(), getRight(), scrollBarY() + scrollerHeight(), Look.TURQUOISE);
    }

    @Override
    public int scrollbarWidth() {
        return BAR;
    }

    /** Also for a very low window. */
    @Override
    protected int scrollerHeight() {
        return Math.max(4, getHeight() * getHeight() / Math.max(getHeight(), this.contentHeight));
    }
    // endregion

    @Override
    public List<? extends GuiEventListener> children() {
        return this.parts.stream().map(Placed::widget).toList();
    }

    @Override
    public Collection<? extends NarratableEntry> getNarratables() {
        return this.parts.stream().map(Placed::widget).toList();
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        // The parts speak for themselves
    }
}
