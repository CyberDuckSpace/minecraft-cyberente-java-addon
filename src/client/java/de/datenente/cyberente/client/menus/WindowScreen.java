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
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.TooltipDisplay;

/**
 * An inventory of the server in the look of {@link MenuScreen}. Only the drawing is ours: slots are where a chest has
 * them, and what the player does with them is left to the game.
 */
final class WindowScreen extends AbstractContainerScreen<ChestMenu> {

    /** Of a chest without its rows. */
    private static final int AROUND_ROWS = 114;

    private static final int WIDTH = 176;
    private static final int SLOT = 18;

    /** How far the window is larger than a chest. With six rows it just fits the lowest screen, 240 pixels. */
    private static final int BORDER = 6;

    private static final int TITLE_HEIGHT = 23;

    /** A place of the mouse outside the screen. */
    private static final int NOWHERE = -1000;

    private final ItemStack logo = MenuIcons.logo();

    WindowScreen(ChestMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, WIDTH, AROUND_ROWS + menu.getRowCount() * SLOT);
    }

    private Box window() {
        return new Box(
                this.leftPos - BORDER,
                this.topPos - BORDER,
                this.imageWidth + 2 * BORDER,
                this.imageHeight + 2 * BORDER);
    }

    // region Drawing
    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractBackground(graphics, mouseX, mouseY, a);
        Look.window(graphics, window());
        Box title = new Box(
                this.leftPos + this.titleLabelX,
                this.topPos - BORDER,
                this.imageWidth - 2 * this.titleLabelX,
                TITLE_HEIGHT);
        Look.title(graphics, this.font, this.logo, this.title, title);
        for (Slot slot : this.menu.slots) {
            if (!isFiller(slot)) Look.slot(graphics, this.leftPos + slot.x, this.topPos + slot.y);
        }
    }

    /** Places that are none do not light up under the mouse. */
    @Override
    public void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        boolean isOnFiller = this.menu.slots.stream()
                .anyMatch(slot -> isFiller(slot) && isHovering(slot.x, slot.y, 16, 16, mouseX, mouseY));
        super.extractContents(graphics, isOnFiller ? NOWHERE : mouseX, isOnFiller ? NOWHERE : mouseY, a);
    }

    /** The title is part of the background. */
    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        graphics.text(
                this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, Look.MUTED, false);
    }

    @Override
    protected void extractSlot(GuiGraphicsExtractor graphics, Slot slot, int mouseX, int mouseY) {
        if (!isFiller(slot)) super.extractSlot(graphics, slot, mouseX, mouseY);
    }

    /** A pane that says nothing only fills a place that is none. The panes of players have a name. */
    private boolean isFiller(Slot slot) {
        ItemStack item = slot.getItem();
        if (slot.container != this.menu.getContainer() || !item.is(Items.STAINED_GLASS_PANE.gray())) return false;
        return item.getOrDefault(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT)
                        .hideTooltip()
                || item.getHoverName().getString().isEmpty();
    }
    // endregion

    /** A click on the border does not throw away what the player holds. */
    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int left, int top) {
        Box window = window();
        return mouseX < window.x() || mouseY < window.y() || mouseX >= window.right() || mouseY >= window.bottom();
    }
}
