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
package de.datenente.cyberente.test;

import de.datenente.cyberente.cars.CarContent;
import de.datenente.cyberente.info.ModOnServer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;

/** The own items of the mod are in the creative inventory only where the server knows them. */
@SuppressWarnings("UnstableApiUsage")
public class ItemsOnServersClientTest implements FabricClientGameTest {

    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            context.waitTicks(10);
            context.runOnClient(client -> {
                check(ClientPlayNetworking.canSend(ModOnServer.TYPE), "a server with the mod has the channel");
                build(client);
                check(cars().shouldDisplay(), "the cars are there");
                check(battleCarInCombat(), "the battle car is there");
            });
        }
        context.waitTicks(10);
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            context.waitTicks(10);
            context.runOnClient(client -> {
                CarContent.showItemsIf(() -> false);
                build(client);
                check(!cars().shouldDisplay(), "no cars");
                check(!battleCarInCombat(), "no battle car");
                CarContent.showItemsIf(() -> true);
            });
        }
        context.waitTicks(10);
    }

    private static void build(Minecraft client) {
        CreativeModeTabs.tryRebuildTabContents(client.level.enabledFeatures(), false, client.level.registryAccess());
    }

    private static CreativeModeTab cars() {
        return BuiltInRegistries.CREATIVE_MODE_TAB.getValue(CarContent.id("cars"));
    }

    private static boolean battleCarInCombat() {
        return BuiltInRegistries.CREATIVE_MODE_TAB.getValue(CreativeModeTabs.COMBAT).getDisplayItems().stream()
                .anyMatch(item -> item.is(CarContent.BATTLE_CAR_ITEM));
    }

    private static void check(boolean condition, String what) {
        if (!condition) throw new AssertionError(what);
    }
}
