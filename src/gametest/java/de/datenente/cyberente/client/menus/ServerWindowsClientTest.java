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
import java.util.LinkedHashSet;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.TooltipDisplay;

/** Inventories of the server have our look, and the player can do with them what he can do with a chest. */
@SuppressWarnings("UnstableApiUsage")
public class ServerWindowsClientTest implements FabricClientGameTest {

    private static final int USUAL_WIDTH = 854;
    private static final int USUAL_HEIGHT = 480;
    private static final int ROWS = 6;
    private static final int LAST_ROW = (ROWS - 1) * 9;

    /** The first slot of the player in the window, and his first in the hotbar. */
    private static final int INVENTORY = ROWS * 9;

    private static final int HOTBAR = INVENTORY + 27;

    private final SimpleContainer items = new SimpleContainer(ROWS * 9);

    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getServer().runCommand("time set noon");
            onlyOursLookDifferent(context, world);
            movesItems(context, world);
            keepsWhatIsHeldAtTheBorder(context, world);
            fitsEveryScreen(context, world);
            context.runOnClient(client -> client.player.closeContainer());
        } finally {
            context.getInput().resizeWindow(USUAL_WIDTH, USUAL_HEIGHT);
            context.restoreDefaultGameOptions();
        }
    }

    // region Server
    private static MutableComponent title(String mark) {
        return Component.literal("Verkaufen").withStyle(style -> style.withInsertion(mark));
    }

    private void open(ClientGameTestContext context, TestSingleplayerContext world, Component title) {
        world.getServer().runOnServer(game -> {
            ServerPlayer player = game.getPlayerList().getPlayers().getFirst();
            fill(player.getInventory());
            player.openMenu(new SimpleMenuProvider(
                    (id, inventory, who) -> new ChestMenu(MenuType.GENERIC_9x6, id, inventory, this.items, ROWS),
                    title));
        });
        context.waitTicks(5);
    }

    private void fill(Inventory inventory) {
        this.items.clearContent();
        inventory.clearContent();
        ItemStack sword = new ItemStack(Items.NETHERITE_SWORD);
        sword.setDamageValue(900);
        this.items.setItem(0, new ItemStack(Items.WHEAT, 64));
        this.items.setItem(1, new ItemStack(Items.COAL, 7));
        this.items.setItem(2, sword);
        this.items.setItem(10, new ItemStack(Items.STAINED_GLASS_PANE.gray(), 3));
        ItemStack filler = new ItemStack(Items.STAINED_GLASS_PANE.gray());
        filler.set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(true, new LinkedHashSet<>()));
        for (int slot = LAST_ROW; slot < LAST_ROW + 8; slot++) this.items.setItem(slot, filler.copy());
        this.items.setItem(LAST_ROW + 8, new ItemStack(Items.EMERALD));
        inventory.setItem(0, new ItemStack(Items.NETHERITE_HELMET));
        inventory.setItem(1, new ItemStack(Items.IRON_INGOT, 16));
    }
    // endregion

    // region Player
    private static AbstractContainerScreen<?> screen(ClientGameTestContext context) {
        return context.computeOnClient(client -> (AbstractContainerScreen<?>) client.gui.screen());
    }

    private static void point(ClientGameTestContext context, int slot) {
        Slot place = screen(context).getMenu().slots.get(slot);
        point(context, place.x + 8, place.y + 8);
    }

    /** From the corner of a chest, with six rows in the middle of the screen. */
    private static void point(ClientGameTestContext context, int x, int y) {
        double[] at = context.computeOnClient(client -> {
            double scale = client.getWindow().getGuiScale();
            int left = (client.getWindow().getGuiScaledWidth() - 176) / 2;
            int top = (client.getWindow().getGuiScaledHeight() - 114 - ROWS * 18) / 2;
            return new double[] {(left + x) * scale, (top + y) * scale};
        });
        context.getInput().setCursorPos(at[0], at[1]);
        context.waitTicks(2);
    }

    private static void click(ClientGameTestContext context) {
        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTicks(5);
    }

    /** The input of the test does not tell the window about Shift. */
    private static void clickWithShift(ClientGameTestContext context) {
        context.runOnClient(client -> {
            double scale = client.getWindow().getGuiScale();
            MouseButtonEvent event = new MouseButtonEvent(
                    client.mouseHandler.xpos() / scale,
                    client.mouseHandler.ypos() / scale,
                    new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, InputConstants.MOD_SHIFT));
            client.gui.screen().mouseClicked(event, false);
            client.gui.screen().mouseReleased(event);
        });
        context.waitTicks(5);
    }

    /** What the server has there, so nothing is only seen. */
    private static void has(TestSingleplayerContext world, int slot, Item item, int count) {
        world.getServer().runOnServer(game -> {
            ItemStack there = game.getPlayerList()
                    .getPlayers()
                    .getFirst()
                    .containerMenu
                    .getSlot(slot)
                    .getItem();
            check(there.is(item) && there.getCount() == count, "slot " + slot + ": " + there);
        });
    }

    private static int held(TestSingleplayerContext world) {
        return world.getServer()
                .computeOnServer(game -> game.getPlayerList()
                        .getPlayers()
                        .getFirst()
                        .containerMenu
                        .getCarried()
                        .getCount());
    }
    // endregion

    private void onlyOursLookDifferent(ClientGameTestContext context, TestSingleplayerContext world) {
        open(context, world, Component.literal("Verkaufen"));
        check(screen(context) instanceof ContainerScreen, "a chest of the game: " + screen(context));
        open(context, world, title("cyberente:window/2"));
        check(screen(context) instanceof ContainerScreen, "a mark of a newer server: " + screen(context));
        open(context, world, title(ServerWindows.MARK));
        check(screen(context) instanceof WindowScreen, "ours: " + screen(context));
        point(context, 1);
        context.takeScreenshot("window-tooltip");
    }

    private void movesItems(ClientGameTestContext context, TestSingleplayerContext world) {
        open(context, world, title(ServerWindows.MARK));
        // Click by click
        point(context, 0);
        click(context);
        check(held(world) == 64, "in the hand: " + held(world));
        point(context, 20);
        click(context);
        has(world, 20, Items.WHEAT, 64);
        has(world, 0, Items.AIR, 0);
        // Hotbar key
        point(context, 1);
        context.getInput().pressKey(InputConstants.KEY_5);
        context.waitTicks(5);
        has(world, HOTBAR + 4, Items.COAL, 7);
        // Shift
        point(context, HOTBAR + 1);
        clickWithShift(context);
        has(world, 0, Items.IRON_INGOT, 16);
        // Drag over four slots
        point(context, 0);
        click(context);
        point(context, 27);
        context.getInput().holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
        // The first slot counts once the mouse moves in it
        context.getInput().moveCursor(2, 2);
        context.waitTicks(2);
        for (int slot = 28; slot <= 30; slot++) point(context, slot);
        context.takeScreenshot("window-drag");
        context.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTicks(5);
        for (int slot = 27; slot <= 30; slot++) has(world, slot, Items.IRON_INGOT, 4);
    }

    /** Our frame is wider than a chest: a click there is not one outside. */
    private void keepsWhatIsHeldAtTheBorder(ClientGameTestContext context, TestSingleplayerContext world) {
        open(context, world, title(ServerWindows.MARK));
        point(context, 0);
        click(context);
        point(context, -3, 60);
        click(context);
        check(held(world) == 64, "still in the hand: " + held(world));
        point(context, -30, 60);
        click(context);
        check(held(world) == 0, "thrown away: " + held(world));
    }

    private void fitsEveryScreen(ClientGameTestContext context, TestSingleplayerContext world) {
        context.getInput().resizeWindow(1280, 960);
        for (int scale = 1; scale <= 4; scale++) {
            int wanted = scale;
            context.runOnClient(client -> {
                client.options.guiScale().set(wanted);
                client.resizeGui();
            });
            open(context, world, title(ServerWindows.MARK));
            point(context, 2);
            context.takeScreenshot("window-scale-" + scale);
        }
    }

    private static void check(boolean condition, String what) {
        if (!condition) throw new AssertionError(what);
    }
}
