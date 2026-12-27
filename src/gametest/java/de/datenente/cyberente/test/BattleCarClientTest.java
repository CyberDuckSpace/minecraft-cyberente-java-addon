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

import de.datenente.cyberente.cars.BattleCar;
import de.datenente.cyberente.cars.StrikeAnimation;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.phys.Vec3;

/** Drives the car with the real keys and takes pictures of it (build/run/clientGameTest/screenshots). */
public class BattleCarClientTest implements FabricClientGameTest {

    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            TestServerContext server = world.getServer();
            server.runCommand("time set noon");
            server.runCommand("gamemode survival @p");
            server.runCommand("fill -12 99 -12 12 99 60 minecraft:grass_block");
            server.runCommand("tp @p 0 100 -4 0 35");
            server.runCommand("give @p cyberente_addon:battle_car");
            context.waitTicks(40);

            context.getInput().pressKey(options -> options.keyUse);
            context.waitTicks(10);
            check(server.computeOnServer(s -> player(s).getMainHandItem().isEmpty()), "right click places the car");
            server.runCommand("tp @p 4 100 5 145 15");
            context.waitTicks(10);
            context.takeScreenshot("battle-car");

            server.runCommand("tp @p 0 100 -4 0 15");
            context.waitTicks(10);
            context.getInput().pressKey(options -> options.keyUse);
            context.waitTicks(20);
            Vec3 start = positionOfCar(server);

            context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
            context.getInput().holdKeyFor(options -> options.keyJump, 2);
            context.waitFor(client -> StrikeAnimation.reach(strikeTime(client)) == 1.0F);
            context.takeScreenshot("battle-car-strike");
            context.waitFor(client -> strikeTime(client) == StrikeAnimation.LENGTH_TICKS);

            context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
            context.waitTicks(10);
            context.getInput().holdKeyFor(options -> options.keyJump, 2);
            context.waitFor(client -> StrikeAnimation.mouth(strikeTime(client)) == 1.0F);
            context.takeScreenshot("battle-car-mouth-open");
            context.waitFor(client -> strikeTime(client) == StrikeAnimation.LENGTH_TICKS);
            context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));

            server.runCommand("summon minecraft:zombie 0 100 22 {NoAI:1b,PersistenceRequired:1b}");
            context.getInput().holdKeyFor(options -> options.keyUp, 30);
            context.takeScreenshot("battle-car-driving");
            context.getInput().holdKeyFor(options -> options.keyUp, 20);
            context.waitTicks(25);
            Vec3 end = positionOfCar(server);
            check(end.z - start.z > 10.0, "W drives forward, but the car went from " + start + " to " + end);
            check(countZombies(server) == 0, "the car kills the zombie in its way");

            float yaw = yawOfCar(server);
            context.getInput().holdKey(options -> options.keyUp);
            context.getInput().holdKeyFor(options -> options.keyLeft, 10);
            context.getInput().releaseKey(options -> options.keyUp);
            check(yawOfCar(server) < yaw, "A turns the car to the left");
            context.takeScreenshot("battle-car-steering");
            check(steeringAngle(context) > 0.0F, "the front wheels turn to the left");

            context.getInput().holdKeyFor(options -> options.keyShift, 5);
            context.waitTicks(5);
            check(!server.computeOnServer(s -> player(s).isPassenger()), "sneaking gets out of the car");
        }
    }

    private static float strikeTime(Minecraft client) {
        return ((BattleCar) client.player.getVehicle()).getStrikeTime(0.0F);
    }

    private static float steeringAngle(ClientGameTestContext context) {
        return context.computeOnClient(
                client -> ((BattleCar) client.player.getVehicle()).getWheels().steeringAngle(1.0F));
    }

    private static float yawOfCar(TestServerContext server) {
        return server.computeOnServer(s -> player(s).getVehicle().getYRot());
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().getFirst();
    }

    private static Vec3 positionOfCar(TestServerContext server) {
        return server.computeOnServer(s -> {
            check(player(s).getVehicle() instanceof BattleCar, "the player sits in the car");
            return player(s).getVehicle().position();
        });
    }

    private static long countZombies(TestServerContext server) {
        return server.computeOnServer(s -> player(s)
                .level()
                .getEntitiesOfClass(Zombie.class, player(s).getBoundingBox().inflate(64.0), LivingEntity::isAlive)
                .stream()
                .count());
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
