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
package de.datenente.cyberente.client.serverships;

import de.datenente.cyberente.test.VehicleStage;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;

/** Shows the ships like the CyberEnte server does, made of blocks and with the models of the pack, and flies them. */
public class ServerShipClientTest implements FabricClientGameTest {

    private static final ShipKinds KINDS = ShipKinds.bundled();
    private static final List<String> COLORS = List.of("light_gray", "cyan", "white", "orange", "red");
    private static final int GAP = 8;

    @Override
    public void runTest(ClientGameTestContext context) {
        context.runOnClient(ServerShipClientTest::checkModels);
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            TestServerContext server = world.getServer();
            VehicleStage stage = new VehicleStage(server);
            stage.prepare(context);
            server.runCommand("time set noon");
            context.runOnClient(client -> {
                VehicleStage.hideHud(client);
                client.options.fov().set(60);
                client.options.setCameraType(CameraType.FIRST_PERSON);
            });
            showAll(context, server, stage);
            stage.clear();
            context.waitTicks(5);
            fly(context, server, stage, KINDS.all().get(1), true, "midnight");
            fly(context, server, stage, KINDS.all().get(2), true, "noon");
            fly(context, server, stage, KINDS.all().get(3), false, "midnight");
            fly(context, server, stage, KINDS.all().get(4), false, "noon");
            fly(context, server, stage, KINDS.all().getFirst(), true, "midnight");
            unknownShipStays(context, server, stage);
        }
        context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
    }

    private static void checkModels(Minecraft client) {
        for (String look : List.of("ufo", "ufo_black", "ship_scout_cyan", "ship_fighter_red")) {
            Identifier id = Identifier.fromNamespaceAndPath(ShipKinds.NAMESPACE, look);
            check(client.getModelManager().getItemModel(id) instanceof HullModel, look + " has lights");
        }
        Identifier ring = Identifier.fromNamespaceAndPath(ShipKinds.NAMESPACE, ShipKinds.RING);
        check(client.getModelManager().getItemModel(ring) instanceof RingModel, "the underside turns");
    }

    /** In front the ships of blocks, behind them the same with the models of the pack. */
    private static void showAll(ClientGameTestContext context, TestServerContext server, VehicleStage stage) {
        for (int index = 0; index < KINDS.all().size(); index++) {
            ShipKind kind = KINDS.all().get(index);
            int x = (2 - index) * GAP;
            stage.summon("blocks" + index, x, 0, blocks(kind.shapes().getFirst(), COLORS.get(index)));
            stage.summon("pack" + index, x, -9, pack(kind, COLORS.get(index)));
        }
        stage.summon("old", 2 * GAP, 9, blocks(KINDS.all().getFirst().shapes().getLast(), "light_gray"));
        server.runCommand("gamemode spectator @p");
        server.runCommand("tp @p 0 110 24 180 24");
        context.waitTicks(60);
        context.takeScreenshot("server-ships-day");
        context.runOnClient(client -> {
            int ships = 0;
            int rings = 0;
            int hidden = 0;
            for (Entity entity : client.level.entitiesForRendering()) {
                if (ServerShips.isShip(entity)) ships++;
                if (ServerShips.ringOf(entity, ItemDisplayContext.FIXED) != null) rings++;
                if (entity instanceof Display.BlockDisplay block && ServerShips.lookOf(block) == BlockLook.NOTHING) {
                    hidden++;
                }
            }
            check(ships == 11, "all ships are known: " + ships);
            check(rings == 3, "all undersides are known: " + rings);
            check(hidden == 17 + 30 + 43 + 45 + 45 + 14 - 6 - 2, "the other boxes are hidden: " + hidden);
        });
        server.runCommand("time set midnight");
        context.waitTicks(20);
        context.takeScreenshot("server-ships-night");
        server.runCommand("tp @p 16 103.5 7 180 24");
        context.waitTicks(10);
        context.takeScreenshot("server-ufo-parked-night");
        server.runCommand("gamemode creative @p");
    }

    private static void fly(
            ClientGameTestContext context,
            TestServerContext server,
            VehicleStage stage,
            ShipKind kind,
            boolean asBlocks,
            String time) {
        server.runCommand("time set " + time);
        server.runCommand("tp @p 0 100 -20 0 10");
        String color = COLORS.get(KINDS.all().indexOf(kind));
        stage.summon("ship", 0, -16, asBlocks ? blocks(kind.shapes().getFirst(), color) : pack(kind, color));
        context.waitTicks(10);
        stage.mount("ship");
        context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
        for (int tick = 0; tick < 12; tick++) move(context, stage, new Vec3(0.0, 0.45, 0.0));
        context.waitTicks(20);
        context.takeScreenshot("server-" + kind.id() + "-hovers");
        float idle = thrust(context);
        for (int tick = 1; tick <= 30; tick++) {
            move(context, stage, new Vec3(0.0, 0.0, kind.speed() * Math.min(1.0, tick / 15.0)));
        }
        context.takeScreenshot("server-" + kind.id() + "-flies");
        // From the side, the UFO from below
        server.runCommand("execute as @p run rotate @s " + (kind.ringLamps().isEmpty() ? "75 5" : "20 -35"));
        for (int tick = 0; tick < 6; tick++) move(context, stage, new Vec3(0.0, 0.0, kind.speed()));
        context.takeScreenshot("server-" + kind.id() + "-side");
        float full = thrust(context);
        check(full > 0.7F && idle < 0.2F, kind.id() + " has more fire when it is fast: " + idle + ", " + full);
        stage.clear();
        context.waitTicks(5);
    }

    private static void move(ClientGameTestContext context, VehicleStage stage, Vec3 way) {
        stage.move("ship", way);
        context.waitTick();
    }

    private static float thrust(ClientGameTestContext context) {
        return context.computeOnClient(client -> {
            for (Entity part : client.player.getVehicle().getPassengers()) {
                ServerShip ship = ServerShips.shipOf(part, ItemDisplayContext.FIXED);
                if (ship != null) return ship.motion().thrust(1.0F);
            }
            throw new AssertionError("the player does not sit in a ship");
        });
    }

    /** A ship of a newer server has other boxes: they are drawn as they are. */
    private static void unknownShipStays(ClientGameTestContext context, TestServerContext server, VehicleStage stage) {
        List<String> boxes = blocks(KINDS.all().get(1).shapes().getFirst(), "cyan");
        boxes.add(VehicleStage.box("stone", 1.0, 1.0, 1.0, false));
        stage.summon("unknown", 0, 0, boxes);
        context.waitTicks(20);
        context.runOnClient(client -> {
            for (Entity entity : client.level.entitiesForRendering()) {
                check(!ServerShips.isShip(entity), "an unknown ship is no ship");
                check(
                        !(entity instanceof Display.BlockDisplay block) || ServerShips.lookOf(block) == null,
                        "its boxes stay");
            }
        });
        stage.clear();
    }

    private static List<String> blocks(ShipKind.Shape shape, String color) {
        List<String> displays = new ArrayList<>();
        for (ShipKind.Box box : shape.boxes()) {
            String block = box.isPaint() ? color + "_concrete" : box.block();
            boolean glowing = block.contains("light") && !box.isPaint();
            displays.add(VehicleStage.box(block, box.width(), box.height(), box.depth(), glowing));
        }
        return displays;
    }

    private static List<String> pack(ShipKind kind, String color) {
        List<String> displays = new ArrayList<>();
        displays.add(VehicleStage.item(kind.lookOf(color + "_concrete"), 0.0, 0.0));
        if (!kind.ringLamps().isEmpty()) displays.add(VehicleStage.item(ShipKinds.RING, 0.0, 0.0));
        return displays;
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
