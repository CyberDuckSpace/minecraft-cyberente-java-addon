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
package de.datenente.cyberente.client.servercars;

import de.datenente.cyberente.test.VehicleStage;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;

/** Sits in cars of the CyberEnte server and drives them: lights, steering wheel, exhaust and smooth way. */
public class CarLightsClientTest implements FabricClientGameTest {

    private static final double SPEED = 0.5;
    // The driver of the sedan sits here, the display is moved the other way
    private static final double DRIVER_X = 0.37;
    private static final double DRIVER_Z = 0.1;

    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            TestServerContext server = world.getServer();
            VehicleStage stage = new VehicleStage(server);
            stage.prepare(context);
            server.runCommand("time set midnight");
            stage.summon("sedan", 0.0, 0.0, List.of(VehicleStage.item("car_sedan_red", -DRIVER_X, -DRIVER_Z)));
            stage.summon("parked", 4.0, 14.0, List.of(VehicleStage.item("car_van_blue", 0.0, 0.0)));
            stage.summon("boat", -4.0, 14.0, List.of(VehicleStage.item("car_fishingboat_green", 0.0, 0.0)));
            server.runCommand("tp @p 0 100 -4 0 12");
            context.waitTicks(20);
            stage.mount("sedan");
            context.runOnClient(client -> {
                VehicleStage.hideHud(client);
                client.options.fov().set(70);
                client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            });
            context.waitTicks(30);
            context.takeScreenshot("server-car-night-back");
            context.runOnClient(client -> {
                check(car(client).lights().headlights(1.0F) == 1.0F, "the headlights are on");
                client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            });
            context.waitTicks(3);
            context.takeScreenshot("server-car-night-front");
            context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
            context.waitTicks(3);
            context.takeScreenshot("server-car-night-driver");
            context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
            server.runCommand("execute as @p run rotate @s 60 20");
            context.waitTicks(5);
            context.takeScreenshot("server-car-night-side");
            server.runCommand("execute as @p run rotate @s 0 12");

            server.runCommand("time set noon");
            context.waitTicks(20);
            context.runOnClient(
                    client -> check(car(client).lights().headlights(1.0F) == 0.0F, "the headlights are off"));
            double speed = 0.0;
            while (speed < SPEED) {
                speed += 0.03;
                drive(context, stage, speed);
            }
            context.takeScreenshot("server-car-exhaust");
            checkSmoothWay(context, stage);
            for (int tick = 0; tick < 9; tick++) {
                speed -= 0.04;
                drive(context, stage, speed);
            }
            context.takeScreenshot("server-car-brake");
            context.runOnClient(client -> check(car(client).lights().isBraking(), "the brake lights are on"));
            for (int tick = 0; tick < 30; tick++) drive(context, stage, 0.0);
            context.runOnClient(client -> {
                check(!car(client).lights().isBraking(), "the brake lights are off");
                client.options.setCameraType(CameraType.FIRST_PERSON);
            });
            checkSteeringWheel(context, server, stage);
        }
    }

    private static void drive(ClientGameTestContext context, VehicleStage stage, double speed) {
        stage.move("sedan", new Vec3(0.0, 0.0, speed));
        context.waitTick();
    }

    /** The player moves by the same way in every tick, although the server only sends every third place. */
    private static void checkSmoothWay(ClientGameTestContext context, VehicleStage stage) {
        for (int tick = 0; tick < 15; tick++) drive(context, stage, SPEED);
        for (int tick = 0; tick < 15; tick++) {
            double before = context.computeOnClient(client -> client.player.getZ());
            drive(context, stage, SPEED);
            context.runOnClient(client -> {
                double way = client.player.getZ() - before;
                check(Math.abs(way - SPEED) < SPEED * 0.45, "the player moves evenly: " + way);
                Entity seat = client.player.getVehicle();
                check(Math.abs(display(client).getZ() - seat.getZ()) < 0.001, "the car stays below him");
            });
        }
    }

    private static void checkSteeringWheel(
            ClientGameTestContext context, TestServerContext server, VehicleStage stage) {
        server.runCommand("execute as @p run rotate @s 0 38");
        context.waitTicks(5);
        context.takeScreenshot("server-car-wheel-straight");
        for (int tick = 1; tick <= 12; tick++) {
            stage.turn("sedan", -DRIVER_X, -DRIVER_Z, -3.0 * tick);
            double radians = Math.toRadians(-3.0 * tick);
            stage.move("sedan", new Vec3(-Math.sin(radians) * 0.3, 0.0, Math.cos(radians) * 0.3));
            context.waitTick();
        }
        context.takeScreenshot("server-car-wheel-left");
        context.runOnClient(
                client -> check(car(client).motion().steering(1.0F) > 5.0F, "the steering wheel turns to the left"));
    }

    private static ServerCar car(Minecraft client) {
        ServerCar car = ServerCars.carOf(display(client), ItemDisplayContext.FIXED);
        check(car != null, "the display is a car");
        return car;
    }

    private static Entity display(Minecraft client) {
        for (Entity part : client.player.getVehicle().getPassengers()) {
            if (ServerCars.isCar(part)) return part;
        }
        throw new AssertionError("the player does not sit in a car");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
