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

import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Shows item displays like the CyberEnte server does, with the models in the mod, and moves one of them. */
public class ServerCarClientTest implements FabricClientGameTest {

    private static final List<String> MODELS =
            List.of("", "sports_", "sedan_", "compact_", "van_", "rover_", "battle_");
    private static final List<String> BOATS = List.of("speedboat", "motorboat", "fishingboat");
    private static final int WHEEL_FACES = 31;
    /** The display is one block above the ground, the model hangs below it. */
    private static final int HEIGHT = 101;

    @Override
    public void runTest(ClientGameTestContext context) {
        context.runOnClient(ServerCarClientTest::checkModels);
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            TestServerContext server = world.getServer();
            server.runCommand("time set noon");
            server.runCommand("gamemode spectator @p");
            server.runCommand("fill -20 99 -20 20 99 40 minecraft:smooth_stone");
            for (int index = 0; index < MODELS.size(); index++) {
                summon(server, 9 - index * 3, 0, MODELS.get(index) + "red", "standing");
            }
            server.runCommand("tp @p 0 105 16 180 17");
            context.runOnClient(client -> {
                client.gui.hud.toggle();
                client.options.fov().set(40);
                // The test of the battle car ends in third person.
                client.options.setCameraType(CameraType.FIRST_PERSON);
            });
            context.waitTicks(40);
            context.takeScreenshot("server-cars");
            context.runOnClient(ServerCarClientTest::checkLayers);
            server.runCommand(
                    "data modify entity @e[x=-9,y=101,z=0,distance=..1,limit=1] item.components.\"minecraft:custom_model_data\" set value {floats:[0.2f]}");
            server.runCommand("tp @p -6.5 101 5 facing -9 99.6 1.5");
            context.waitTicks(10);
            context.takeScreenshot("server-car-mouth-open");
            context.runOnClient(ServerCarClientTest::checkLayers);
            server.runCommand("kill @e[tag=standing]");
            showTurrets(context, server);

            summon(server, 0, 0, "blue", "car");
            server.runCommand("tp @p 5.2 99.4 8.4 facing 1.0 98.7 7.6");
            context.waitTicks(20);
            driveLeft(context, server);
            context.takeScreenshot("server-car-steering");
            context.runOnClient(client -> {
                ServerCar car = ServerCars.carOf(car(client), ItemDisplayContext.FIXED);
                check(car != null, "the display is a car");
                CarMotion motion = car.motion();
                check(motion.steering(1.0F) > 10.0F, "the front wheels turn to the left: " + motion.steering(1.0F));
                check(motion.wheelAngle(0.25F, 1.0F) != 0.0F, "the wheels roll");
            });
        }
    }

    /** From right to left: the turret of the model, one that the server turns, and names that no pack knows. */
    private static void showTurrets(ClientGameTestContext context, TestServerContext server) {
        summon(server, 4, 0, "armored_red", "turret");
        summonTurret(server, 0, "car_armored_turret_red", "car_armored_gun");
        summonTurret(server, -4, "car_unknown_turret_red", "car_unknown_gun");
        server.runCommand("tp @p 0 103 9 180 15");
        context.waitTicks(20);
        context.takeScreenshot("server-car-turrets");
        context.runOnClient(client -> {
            // Body, wheels and steering wheel, then turret and cannon or one empty layer
            check(layersAt(client, 4) == 8, "a car draws its own turret: " + layersAt(client, 4));
            check(layersAt(client, 0) == 7, "or leaves it to the server: " + layersAt(client, 0));
        });
        server.runCommand("kill @e[tag=turret]");
    }

    /** A car on a seat, like on the server, with its turret turned to the left. */
    private static void summonTurret(TestServerContext server, int x, String... parts) {
        StringBuilder passengers = new StringBuilder(
                item(
                        "0f,0f,0f,1f",
                        "\"minecraft:item_model\":\"cyberente:car_armored_red\",\"minecraft:custom_model_data\":{floats:[1f]}"));
        for (String part : parts) {
            passengers
                    .append(',')
                    .append(item(
                            "0f,0.3827f,0f,0.9239f",
                            "\"minecraft:item_model\":\"minecraft:air\",\"minecraft:custom_model_data\":{strings:[\"cyberente:"
                                    + part + "\"]}"));
        }
        server.runCommand("summon minecraft:item_display %d %d 0 {Tags:[\"turret\"],Passengers:[%s]}"
                .formatted(x, HEIGHT, passengers));
    }

    private static String item(String rotation, String components) {
        return ("{id:\"minecraft:item_display\",Tags:[\"turret\"],item_display:\"fixed\",transformation:{"
                        + "translation:[0f,0f,0f],scale:[1f,1f,1f],right_rotation:[0f,0f,0f,1f],left_rotation:[%s]},"
                        + "item:{id:\"minecraft:paper\",count:1,components:{%s}}}")
                .formatted(rotation, components);
    }

    private static int layersAt(Minecraft client, int x) {
        for (Entity entity : client.level.entitiesForRendering()) {
            if (entity.blockPosition().getX() != x || !ServerCars.isCar(entity)) continue;
            LayerCounter layers = new LayerCounter();
            ItemStack item = ((Display.ItemDisplay) entity).itemRenderState().itemStack();
            client.getItemModelResolver().updateForNonLiving(layers, item, ItemDisplayContext.FIXED, entity);
            return layers.count;
        }
        throw new AssertionError("there is no car at " + x);
    }

    private static void checkModels(Minecraft client) {
        for (String model : MODELS) {
            String id = "cyberente:car_" + model + "red";
            ItemModel loaded = modelOf(client, id);
            check(loaded instanceof ServerCarModel, id + " has moving parts");
            check(
                    ((ServerCarModel) loaded).exhausts().isEmpty() == model.equals("rover_"),
                    id + " has a pipe, only the rover is electric");
            if (((ServerCarModel) loaded).moving() instanceof MovingPart car) {
                check(car.wheels().size() == 4, id + " has four wheels");
                checkDetails(id, car);
                car.wheels()
                        .forEach(wheel -> check(
                                wheel.quads().all().size() == WHEEL_FACES,
                                id + " has a wheel with " + wheel.quads().all().size()));
            }
        }
        for (String boat : BOATS) {
            String id = "cyberente:car_" + boat + "_red";
            check(modelOf(client, id) instanceof ServerCarModel, id + " has moving parts");
            checkDetails(id, (MovingPart) ((ServerCarModel) modelOf(client, id)).moving());
        }
        check(!(modelOf(client, "minecraft:paper") instanceof ServerCarModel), "other items stay as they are");
        check(
                !(modelOf(client, "cyberente:car_test_unknown") instanceof ServerCarModel),
                "a car that is built in an unknown way stays as it is");
        check(
                modelOf(client, "cyberente:car_test_flat")
                                instanceof ServerCarModel(ItemModel still, MovingPart flat, var exhausts)
                        && flat.wheels().isEmpty()
                        && !flat.body().isEmpty(),
                "a car without wheels is all body");
    }

    private static void checkDetails(String id, MovingPart car) {
        check(car.steeringWheel().isPresent(), id + " has a steering wheel");
        check(!car.lamps().front().isEmpty(), id + " has headlights");
        check(!car.lamps().back().isEmpty(), id + " has brake lights");
    }

    private static ItemModel modelOf(Minecraft client, String id) {
        return client.getModelManager().getItemModel(Identifier.parse(id));
    }

    /** On a car in the world body, wheels and steering wheel are drawn on their own, the battle car also has a mouth. */
    private static void checkLayers(Minecraft client) {
        int cars = 0;
        for (Entity entity : client.level.entitiesForRendering()) {
            if (!(entity instanceof Display.ItemDisplay display)) continue;
            ItemStack item = display.itemRenderState().itemStack();
            boolean battle = item.get(DataComponents.ITEM_MODEL).getPath().startsWith("car_battle");
            LayerCounter layers = new LayerCounter();
            client.getItemModelResolver().updateForNonLiving(layers, item, ItemDisplayContext.FIXED, display);
            check(layers.count == (battle ? 7 : 6), item + " has " + layers.count + " layers");
            cars++;
        }
        check(cars == MODELS.size(), "all cars are there: " + cars);
    }

    private static class LayerCounter extends ItemStackRenderState {

        private int count;

        @Override
        public LayerRenderState newLayer() {
            this.count++;
            return super.newLayer();
        }
    }

    private static void summon(TestServerContext server, int x, int z, String model, String tag) {
        server.runCommand(
                ("summon minecraft:item_display %d %d %d {Tags:[\"%s\"],item_display:\"fixed\",teleport_duration:3,"
                                + "interpolation_duration:2,item:{id:\"minecraft:paper\",count:1,"
                                + "components:{\"minecraft:item_model\":\"cyberente:car_%s\"}}}")
                        .formatted(x, HEIGHT, z, tag, model));
    }

    /** Drives a curve like the server: the place moves, the direction is in the transformation. */
    private static void driveLeft(ClientGameTestContext context, TestServerContext server) {
        double x = 0.0;
        double z = 0.0;
        double yaw = 0.0;
        for (int tick = 0; tick < 40; tick++) {
            if (tick > 25) yaw -= Math.toRadians(3.0);
            x -= Math.sin(yaw) * 0.2;
            z += Math.cos(yaw) * 0.2;
            server.runCommand(command("tp @e[tag=car] %.4f %d %.4f", x, HEIGHT, z));
            server.runCommand(command(
                    "data merge entity @e[tag=car,limit=1] {start_interpolation:0,transformation:"
                            + "{translation:[0f,0f,0f],scale:[1f,1f,1f],right_rotation:[0f,0f,0f,1f],"
                            + "left_rotation:[0f,%.5ff,0f,%.5ff]}}",
                    Math.sin(-yaw / 2.0), Math.cos(-yaw / 2.0)));
            context.waitTick();
        }
    }

    private static String command(String format, Object... values) {
        return String.format(Locale.ROOT, format, values);
    }

    private static Display.ItemDisplay car(Minecraft client) {
        for (Entity entity : client.level.entitiesForRendering()) {
            if (entity instanceof Display.ItemDisplay display) return display;
        }
        throw new AssertionError("there is no car");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
