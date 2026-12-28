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

import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.phys.Vec3;

/** Puts vehicles into the test world like the CyberEnte server does: displays that ride an invisible pig. */
public final class VehicleStage {

    /** The ground of the stage. */
    public static final int GROUND = 100;

    private static final double SEAT_SCALE = 1.0 + 0.2 / 0.434375;
    private static final double MODEL_LIFT = 1.0 - 0.634375;

    private final TestServerContext server;

    public VehicleStage(TestServerContext server) {
        this.server = server;
    }

    public static void hideHud(Minecraft client) {
        if (!client.gui.hud.isHidden()) client.gui.hud.toggle();
    }

    public void prepare(ClientGameTestContext context) {
        this.server.runCommand("forceload add -40 -40 40 99");
        context.waitTicks(40);
        this.server.runCommand("gamerule minecraft:advance_time false");
        this.server.runCommand("gamerule minecraft:spawn_mobs false");
        this.server.runCommand("fill -40 99 -40 40 99 100 minecraft:smooth_stone");
        this.server.runCommand("gamemode creative @p");
    }

    /** A display of the resource pack, with its place relative to the driver. */
    public static String item(String model, double x, double z) {
        return format(
                "{id:\"minecraft:item_display\",item_display:\"fixed\",interpolation_duration:4,"
                        + "item:{id:\"minecraft:paper\",count:1,components:{\"minecraft:item_model\":\"cyberente:%s\"}},"
                        + "transformation:{translation:[%.4ff,%.4ff,%.4ff],scale:[1f,1f,1f],"
                        + "left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f]}}",
                model, x, MODEL_LIFT, z);
    }

    /** A box of a vehicle without the resource pack. */
    public static String box(String block, double width, double height, double depth, boolean glowing) {
        return format(
                "{id:\"minecraft:block_display\",interpolation_duration:4,block_state:\"minecraft:%s\",%s"
                        + "transformation:{translation:[%.4ff,0f,%.4ff],scale:[%.4ff,%.4ff,%.4ff],"
                        + "left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f]}}",
                block, glowing ? "brightness:{sky:15,block:15}," : "", -width / 2, -depth / 2, width, height, depth);
    }

    public void summon(String tag, double x, double z, List<String> displays) {
        this.server.runCommand(format(
                "summon minecraft:pig %.2f %d %.2f {Tags:[\"%s\"],Age:-24000,NoAI:1b,NoGravity:1b,Silent:1b,"
                        + "active_effects:[{id:\"minecraft:invisibility\",duration:-1,show_particles:0b}],"
                        + "Invulnerable:1b,PersistenceRequired:1b,attributes:[{id:\"minecraft:scale\",base:%.6f}],"
                        + "Passengers:[%s]}",
                x, GROUND, z, tag, SEAT_SCALE, String.join(",", displays)));
    }

    public void mount(String tag) {
        this.server.runCommand("ride @p mount @e[tag=" + tag + ",limit=1]");
    }

    /** Moves the seat by one tick. */
    public void move(String tag, Vec3 way) {
        this.server.runOnServer(minecraft -> {
            Entity seat = seat(minecraft, tag);
            seat.setPos(seat.position().add(way));
            seat.setDeltaMovement(way);
            seat.syncVelocity = true;
        });
    }

    /** Turns the displays of a seat, as the server does it with the transformation. */
    public void turn(String tag, double x, double z, double degrees) {
        double radians = Math.toRadians(-degrees);
        this.server.runCommand(format(
                "execute as @e[tag=%s] on passengers if entity @s[type=item_display] run data merge entity @s "
                        + "{start_interpolation:0,transformation:{translation:[%.4ff,%.4ff,%.4ff],scale:[1f,1f,1f],"
                        + "right_rotation:[0f,0f,0f,1f],left_rotation:[0f,%.5ff,0f,%.5ff]}}",
                tag,
                x * Math.cos(radians) + z * Math.sin(radians),
                MODEL_LIFT,
                z * Math.cos(radians) - x * Math.sin(radians),
                Math.sin(radians / 2),
                Math.cos(radians / 2)));
    }

    public void clear() {
        this.server.runCommand("ride @p dismount");
        this.server.runCommand("kill @e[type=!player]");
    }

    private static Entity seat(MinecraftServer server, String tag) {
        for (Entity entity : server.overworld().getAllEntities()) {
            if (entity instanceof Pig && entity.entityTags().contains(tag)) return entity;
        }
        throw new AssertionError("no seat " + tag);
    }

    private static String format(String text, Object... values) {
        return String.format(Locale.ROOT, text, values);
    }
}
