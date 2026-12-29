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

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;

/**
 * The inventories of the CyberEnte server: chests for the game, but in the look of our menus ({@link WindowScreen}). The
 * server marks their titles, all other chests stay as they are.
 */
public final class ServerWindows {

    /** Core sets it as insertion of the title ({@code OwnWindow}); the number is the version. */
    static final String MARK = "cyberente:window/1";

    private ServerWindows() {}

    /** @return false if it is not one of ours, then the game opens it */
    public static boolean open(MenuType<?> type, Minecraft client, int containerId, Component title) {
        if (!isOurs(title) || client.player == null) return false;
        if (!(type.create(containerId, client.player.getInventory()) instanceof ChestMenu menu)) return false;
        client.player.containerMenu = menu;
        client.gui.setScreen(new WindowScreen(menu, client.player.getInventory(), title));
        return true;
    }

    static boolean isOurs(Component title) {
        return MARK.equals(title.getStyle().getInsertion());
    }
}
