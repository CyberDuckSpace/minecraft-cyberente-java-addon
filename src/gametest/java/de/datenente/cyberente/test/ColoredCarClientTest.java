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
import de.datenente.cyberente.cars.CarModel;
import de.datenente.cyberente.cars.ColoredCar;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.phys.Vec3;

/** Places and drives a colored car with the real keys and takes pictures of all models. */
public class ColoredCarClientTest implements FabricClientGameTest {

    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            TestServerContext server = world.getServer();
            server.runCommand("time set noon");
            server.runCommand("gamemode survival @p");
            server.runCommand("fill -16 99 -12 16 99 60 minecraft:grass_block");
            server.runCommand("tp @p 0 100 -6 0 15");
            server.runOnServer(ColoredCarClientTest::showAllModels);
            server.runOnServer(s -> {
                for (CarModel model : CarModel.values()) {
                    player(s).getInventory().add(CarContent.coloredItem(model, DyeColor.CYAN));
                }
            });
            context.waitTicks(40);
            context.takeScreenshot("colored-cars");

            server.runCommand("kill @e[type=!player]");
            server.runCommand("clear @p");
            server.runCommand("give @p cyberente_addon:van_car[base_color=blue]");
            server.runCommand("tp @p 0 100 -4 0 35");
            context.waitTicks(20);
            context.getInput().pressKey(options -> options.keyUse);
            context.waitTicks(10);
            context.getInput().pressKey(options -> options.keyUse);
            context.waitTicks(10);
            Vec3 start = positionOfCar(server);
            check(
                    server.computeOnServer(s -> ((ColoredCar) player(s).getVehicle()).getColor()) == DyeColor.BLUE,
                    "the car has the color of the item");

            context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
            context.getInput().holdKey(options -> options.keyUp);
            context.getInput().holdKeyFor(options -> options.keyLeft, 15);
            context.takeScreenshot("colored-car-driving");
            context.getInput().releaseKey(options -> options.keyUp);
            check(positionOfCar(server).distanceTo(start) > 1.0, "W drives the car");
            context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
            context.waitTicks(20);
            context.takeScreenshot("colored-car-inside");
        }
    }

    private static void showAllModels(MinecraftServer server) {
        ServerPlayer player = player(server);
        int index = 0;
        for (CarModel model : CarModel.values()) {
            ColoredCar car = CarContent.entityOf(model).create(player.level(), EntitySpawnReason.COMMAND);
            car.setColor(CarModel.COLORS.get(index * 2));
            car.snapTo(new Vec3(-7.5 + index * 3.0, 100.0, 2.0), 150.0F, 0.0F);
            player.level().addFreshEntity(car);
            index++;
        }
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().getFirst();
    }

    private static Vec3 positionOfCar(TestServerContext server) {
        return server.computeOnServer(s -> {
            check(player(s).getVehicle() instanceof ColoredCar, "the player sits in the car");
            return player(s).getVehicle().position();
        });
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
