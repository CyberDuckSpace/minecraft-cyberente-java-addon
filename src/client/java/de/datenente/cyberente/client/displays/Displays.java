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
package de.datenente.cyberente.client.displays;

import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionfc;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/** Reads what the CyberEnte server says with its display entities. Vehicles are displays that ride an invisible seat. */
public final class Displays {

    private Displays() {}

    /** The item model that a display shows, null if it is something else or has not got its data yet. */
    public static @Nullable Identifier itemModelOf(Entity entity) {
        ItemStack item = itemOf(entity);
        return item == null ? null : item.get(DataComponents.ITEM_MODEL);
    }

    /** The item that a display shows, null if it is something else or has not got its data yet. */
    public static @Nullable ItemStack itemOf(Entity entity) {
        if (!(entity instanceof Display.ItemDisplay display) || display.renderState() == null) return null;
        Display.ItemDisplay.ItemRenderState item = display.itemRenderState();
        return item == null ? null : item.itemStack();
    }

    /** The server turns a vehicle with the transformation, the entity itself keeps its direction. */
    public static float yawOf(Display display) {
        Vector3f front = rotationOf(display).transform(new Vector3f(0.0F, 0.0F, 1.0F));
        return display.getYRot() + (float) Math.toDegrees(Math.atan2(-front.x, front.z));
    }

    /** Where the display is turned to at the end of its current movement; only with a render state. */
    public static Quaternionfc rotationOf(Display display) {
        return display.renderState().transformation().get(1.0F).leftRotation();
    }

    /** Whether a player sits in the driver's seat, which carries all parts of the vehicle. */
    public static boolean isDriven(Entity part) {
        Entity seat = part.getVehicle() == null ? part : part.getVehicle();
        for (Entity passenger : seat.getPassengers()) {
            if (passenger instanceof Player) return true;
        }
        return false;
    }

    public static float partialTicks(Entity entity) {
        boolean moves = !entity.level().tickRateManager().isEntityFrozen(entity);
        return Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(moves);
    }
}
