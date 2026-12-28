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
package de.datenente.cyberente.client.serveritems;

import de.datenente.cyberente.CyberEnte;
import de.datenente.cyberente.cars.CarContent;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The tab "CyberEnte-Server" of the creative inventory: UFO, vehicles, tools ... as the server knows them. Without its
 * list the tab is empty, and Minecraft does not show empty ones.
 */
public final class ServerItems {

    private static final Logger LOGGER = LoggerFactory.getLogger(CyberEnte.MOD_ID);

    private static final CreativeModeTab TAB = FabricCreativeModeTab.builder()
            .title(Component.translatable("itemGroup.cyberente_addon.server"))
            .icon(ServerItems::icon)
            .displayItems((parameters, output) -> ServerItems.items.forEach(output::accept))
            .build();

    /** Of the server the player is on. */
    private static volatile List<ItemStack> items = List.of();

    private ServerItems() {}

    public static void register() {
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, CarContent.id("server"), TAB);
        PayloadTypeRegistry.clientboundPlay().register(ServerItemsPayload.TYPE, ServerItemsPayload.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(ServerItemsPayload.TYPE, (payload, context) -> {
            if (context.client().level != null) show(payload, context.client().level);
        });
        // The next server has other items, and the tabs are built anew there
        ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> items = List.of());
    }

    /** The duck of CyberEnte; the item below it is never seen. */
    private static ItemStack icon() {
        ItemStack icon = new ItemStack(Items.PAPER);
        icon.set(DataComponents.ITEM_MODEL, CarContent.id("server_tab"));
        return icon;
    }

    static List<ItemStack> items() {
        return items;
    }

    /** The other tabs stay: Minecraft has built them already or does so when the inventory is opened. */
    static void show(ServerItemsPayload payload, ClientLevel level) {
        items = payload.items().stream()
                .map(item -> read(item, level.registryAccess()))
                .flatMap(Optional::stream)
                .toList();
        TAB.buildContents(
                new CreativeModeTab.ItemDisplayParameters(level.enabledFeatures(), false, level.registryAccess()));
    }

    /** Empty for an item this version of Minecraft does not know. */
    private static Optional<ItemStack> read(byte[] item, HolderLookup.Provider registries) {
        try {
            CompoundTag tag = NbtIo.readCompressed(new ByteArrayInputStream(item), NbtAccounter.uncompressedQuota());
            return ItemStack.CODEC
                    .parse(registries.createSerializationContext(NbtOps.INSTANCE), tag)
                    .resultOrPartial(problem -> LOGGER.warn("Item of the server: {}", problem));
        } catch (IOException exception) {
            LOGGER.warn("Item of the server", exception);
            return Optional.empty();
        }
    }
}
