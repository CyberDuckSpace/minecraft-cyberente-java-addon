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
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * The cars of the CyberEnte server: item displays with a model of its resource pack. The server moves them, this only
 * turns the wheels and tilts the body. The mod has a copy of the models for players without the resource pack.
 *
 * <p>The {@link ColoredCar}s of the mod have the same models and move the same way.
 */
public final class ServerCars {

    /** Lives on the display of the car, so it is gone together with it. */
    private static final AttachmentType<CarMotion> MOTION =
            AttachmentRegistry.create(CarContent.id("server_car_motion"));

    private ServerCars() {}

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(CarsPayload.TYPE, CarsPayload.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(CarsPayload.TYPE, (payload, context) -> {});
        ModelLoadingPlugin.register(plugin -> plugin.modifyItemModelAfterBake().register(ServerCarModel::replace));
        ClientTickEvents.END_LEVEL_TICK.register(ServerCars::tick);
    }

    private static void tick(ClientLevel level) {
        for (Entity entity : level.entitiesForRendering()) {
            if (entity instanceof Display.ItemDisplay display && isCar(display)) {
                tick(display, yawOf(display));
            } else if (entity instanceof ColoredCar) {
                tick(entity, entity.getYRot());
            }
        }
    }

    private static void tick(Entity car, float yaw) {
        Vec3 place = car.position();
        car.getAttachedOrCreate(MOTION, CarMotion::new).tick(place.x, place.z, yaw);
    }

    private static boolean isCar(Display.ItemDisplay display) {
        Display.ItemDisplay.ItemRenderState item = display.itemRenderState();
        if (item == null || display.renderState() == null) return false;
        Identifier model = item.itemStack().get(DataComponents.ITEM_MODEL);
        return model != null && CarNames.isCar(model);
    }

    /** The server turns the car with the transformation, the entity itself keeps its direction. */
    private static float yawOf(Display.ItemDisplay display) {
        Vector3f front = display.renderState()
                .transformation()
                .get(1.0F)
                .leftRotation()
                .transform(new Vector3f(0.0F, 0.0F, 1.0F));
        return display.getYRot() + (float) Math.toDegrees(Math.atan2(-front.x, front.z));
    }

    /** The motion of a car that stands in the world, null for everything else (inventory, hand, armor stand). */
    static @Nullable CarMotion motionOf(@Nullable ItemOwner owner, ItemDisplayContext context) {
        return context == ItemDisplayContext.FIXED && owner instanceof Entity car ? car.getAttached(MOTION) : null;
    }

    static float partialTicks(Entity car) {
        boolean moves = !car.level().tickRateManager().isEntityFrozen(car);
        return Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(moves);
    }
}
