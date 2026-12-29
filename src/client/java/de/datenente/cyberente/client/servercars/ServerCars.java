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

import de.datenente.cyberente.cars.CarContent;
import de.datenente.cyberente.cars.ColoredCar;
import de.datenente.cyberente.client.displays.Displays;
import java.util.List;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

/**
 * The cars and boats of the CyberEnte server: item displays with a model of its resource pack. The server moves them,
 * this turns the wheels, tilts the body and switches the lights. The mod has a copy of the models for players without
 * the resource pack.
 *
 * <p>The {@link ColoredCar}s of the mod have the same models and look the same way.
 */
public final class ServerCars {

    /** The renderers draw the middle of a model this high above the ground (blocks). */
    static final float MODEL_LIFT = 1.0F;

    /** Lives on the display of the car, so it is gone together with it. */
    private static final AttachmentType<ServerCar> CAR = AttachmentRegistry.create(CarContent.id("server_car"));

    private ServerCars() {}

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(CarsPayload.TYPE, CarsPayload.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(CarsPayload.TYPE, (payload, context) -> {});
        ModelLoadingPlugin.register(plugin -> plugin.modifyItemModelAfterBake().register(ServerCarModel::replace));
        ClientTickEvents.END_LEVEL_TICK.register(ServerCars::tick);
    }

    /** Whether this is the display of a car or boat of the server. */
    public static boolean isCar(Entity entity) {
        Identifier model = Displays.itemModelOf(entity);
        return model != null && CarNames.isCar(model);
    }

    private static void tick(ClientLevel level) {
        for (Entity entity : level.entitiesForRendering()) {
            if (entity instanceof ColoredCar car) {
                tick(level, car, car.getYRot(), car.getModel().look(car.getColor()));
            } else if (entity instanceof Display display && isCar(display)) {
                tick(level, display, Displays.yawOf(display), Displays.itemModelOf(display));
            }
        }
    }

    private static void tick(ClientLevel level, Entity entity, float yaw, Identifier look) {
        Vec3 place = entity.position();
        ServerCar car = entity.getAttachedOrCreate(CAR, ServerCar::new);
        boolean driven = Displays.isDriven(entity);
        // The server draws the turret of an armoured car on its own: it would not stay on a body that tilts
        boolean tilts = !carriesTurret(entity);
        car.tick(place.x, place.z, yaw, tilts, level.getMaxLocalRawBrightness(entity.blockPosition()), driven);
        if (driven) {
            CarExhaust.tick(
                    entity,
                    exhaustsOf(look),
                    yaw,
                    car.motion().way(),
                    car.lights().acceleration());
        }
    }

    private static boolean carriesTurret(Entity car) {
        Entity seat = car.getVehicle();
        if (seat == null) return false;
        for (Entity part : seat.getPassengers()) {
            if (part != car && CarNames.isTurret(Displays.itemOf(part))) return true;
        }
        return false;
    }

    private static List<Vector3fc> exhaustsOf(Identifier look) {
        return Minecraft.getInstance().getModelManager().getItemModel(look) instanceof ServerCarModel model
                ? model.exhausts()
                : List.of();
    }

    /** The state of a car that stands in the world, null for everything else (inventory, hand, armor stand). */
    static @Nullable ServerCar carOf(@Nullable ItemOwner owner, ItemDisplayContext context) {
        return context == ItemDisplayContext.FIXED && owner instanceof Entity car ? car.getAttached(CAR) : null;
    }
}
