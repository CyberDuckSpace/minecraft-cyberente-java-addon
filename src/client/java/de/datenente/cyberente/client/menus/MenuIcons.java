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

import de.datenente.cyberente.cars.CarContent;
import de.datenente.cyberente.client.menus.ServerMenu.Icon;
import de.datenente.cyberente.client.serveritems.ItemBytes;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/** The items in front of the buttons. */
final class MenuIcons {

    /** No model has this name. */
    private static final Identifier UNKNOWN = CarContent.id("unknown");

    private MenuIcons() {}

    /** The duck of CyberEnte; the item below it is never seen. */
    static ItemStack logo() {
        ItemStack logo = new ItemStack(Items.PAPER);
        logo.set(DataComponents.ITEM_MODEL, CarContent.id("server_tab"));
        return logo;
    }

    /** Our look if the resource pack or this mod has it, else the item of the game. Empty if there is none. */
    static ItemStack of(@Nullable Icon icon, Minecraft client) {
        if (icon == null) return ItemStack.EMPTY;
        return Optional.ofNullable(icon.data())
                .flatMap(data -> ItemBytes.read(data, client.level.registryAccess()))
                .filter(item -> isKnown(item, client.getModelManager()))
                .orElseGet(() -> Optional.ofNullable(Identifier.tryParse(icon.item()))
                        .flatMap(BuiltInRegistries.ITEM::getOptional)
                        .map(ItemStack::new)
                        .orElse(ItemStack.EMPTY));
    }

    private static boolean isKnown(ItemStack item, ModelManager models) {
        Identifier model = item.get(DataComponents.ITEM_MODEL);
        ItemModel missing = models.getItemModel(UNKNOWN);
        return model != null && models.getItemModel(model) != missing;
    }
}
