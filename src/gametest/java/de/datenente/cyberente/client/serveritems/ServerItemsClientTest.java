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

import de.datenente.cyberente.cars.CarContent;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** The list of a server fills the tab, a broken item in it is left out, and after leaving it is gone. */
@SuppressWarnings("UnstableApiUsage")
public class ServerItemsClientTest implements FabricClientGameTest {

    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getServer().runCommand("gamemode creative @p");
            context.waitTicks(10);
            context.runOnClient(client -> {
                check(!tab().shouldDisplay(), "no list, no tab");
                ServerItemsPayload payload = new ServerItemsPayload(List.of(bytes(client), new byte[] {1, 2, 3}));
                ServerItems.show(payload, client.level);
                check(ServerItems.items().size() == 1, "only the good item: " + ServerItems.items());
                check(tab().shouldDisplay() && tab().getDisplayItems().size() == 1, "the tab has the item");
                CreativeModeInventoryScreen screen =
                        new CreativeModeInventoryScreen(client.player, client.level.enabledFeatures(), false);
                client.gui.setScreen(screen);
                check(screen.setSelectedTab(tab()), "the tab can be opened");
            });
            context.waitTicks(10);
            context.takeScreenshot("server-items");
            context.runOnClient(client -> client.gui.setScreen(null));
        }
        context.waitTicks(10);
        context.runOnClient(client -> check(ServerItems.items().isEmpty(), "gone after leaving"));
    }

    private static CreativeModeTab tab() {
        return BuiltInRegistries.CREATIVE_MODE_TAB.getValue(CarContent.id("server"));
    }

    private static byte[] bytes(Minecraft client) {
        CompoundTag tag = (CompoundTag) ItemStack.CODEC
                .encodeStart(
                        client.level.registryAccess().createSerializationContext(NbtOps.INSTANCE),
                        new ItemStack(Items.NETHER_STAR))
                .getOrThrow();
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try {
            NbtIo.writeCompressed(tag, bytes);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
        return bytes.toByteArray();
    }

    private static void check(boolean condition, String what) {
        if (!condition) throw new AssertionError(what);
    }
}
