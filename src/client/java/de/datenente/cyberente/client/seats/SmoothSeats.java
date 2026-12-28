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
package de.datenente.cyberente.client.seats;

import de.datenente.cyberente.cars.CarContent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.PositionAndRotation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Moves the vehicles of the CyberEnte server more smoothly. A vehicle rides an invisible pig, and passengers sit on pigs
 * next to it: these pigs follow a {@link SeatPath} instead of the interpolation of Minecraft, with everything on them,
 * the camera of the player included. Nothing of this is sent to the server.
 */
public final class SmoothSeats {

    /** Passengers sit this close to the seat that carries the vehicle (blocks). */
    private static final double MAX_SEAT_DISTANCE = 4.0;
    /** Slower than this is standing, and a car on the ground always falls a little (blocks per tick). */
    private static final double MIN_SPEED = 0.02;

    private static final double MIN_CLIMB = 0.1;

    private static final AttachmentType<Guided> GUIDED = AttachmentRegistry.create(CarContent.id("guided_seat"));

    /**
     * @param place where this mod has put the seat; it is somewhere else if the server has moved it at once
     * @param tick the age of the seat at that time
     */
    private record Guided(SeatPath path, Vec3 place, int tick) {}

    private final Predicate<Entity> isVehicle;
    /** Of the last tick. */
    private final List<Entity> seats = new ArrayList<>();

    /** @param isVehicle whether an entity is a part of a vehicle that rides its seat */
    public SmoothSeats(Predicate<Entity> isVehicle) {
        this.isVehicle = isVehicle;
    }

    public void register() {
        ClientTickEvents.START_LEVEL_TICK.register(level -> takeOver());
        ClientTickEvents.END_LEVEL_TICK.register(this::move);
    }

    /** Before the seats tick: what the server has sent goes to the path, Minecraft does not move them. */
    private void takeOver() {
        for (Entity seat : this.seats) {
            Guided guided = seat.getAttached(GUIDED);
            if (guided == null || seat.isRemoved()) continue;
            PositionAndRotation target = seat.getInterpolation().target();
            if (target != null) {
                Vec3 place = target.position();
                // A packet with only a direction has the place of the entity instead of a new one
                if (!place.equals(guided.place)) guided.path.receive(place.x, place.y, place.z);
                seat.setYRot(target.yRot());
                seat.getInterpolation().cancel();
            } else if (!seat.position().equals(guided.place)) {
                guided.path.jump(seat.getX(), seat.getY(), seat.getZ());
            }
        }
    }

    private void move(ClientLevel level) {
        this.seats.clear();
        for (Entity entity : level.entitiesForRendering()) {
            if (carriesVehicle(entity)) this.seats.add(entity);
        }
        if (this.seats.isEmpty()) return;
        int vehicles = this.seats.size();
        for (Player player : level.players()) {
            if (player.getVehicle() instanceof Pig seat && isPassengerSeat(seat, vehicles)) this.seats.add(seat);
        }
        this.seats.forEach(SmoothSeats::move);
    }

    private boolean carriesVehicle(Entity entity) {
        if (!(entity instanceof Pig) || !entity.isInvisible() || entity.isLocalInstanceAuthoritative()) return false;
        for (Entity passenger : entity.getPassengers()) {
            if (this.isVehicle.test(passenger)) return true;
        }
        return false;
    }

    private boolean isPassengerSeat(Pig pig, int vehicles) {
        if (!pig.isInvisible() || this.seats.contains(pig)) return false;
        for (int index = 0; index < vehicles; index++) {
            if (this.seats.get(index).distanceToSqr(pig) < MAX_SEAT_DISTANCE * MAX_SEAT_DISTANCE) return true;
        }
        return false;
    }

    private static void move(Entity seat) {
        Guided guided = seat.getAttached(GUIDED);
        // A seat that was not guided for a while has moved without its path
        boolean isNew = guided == null || seat.tickCount - guided.tick > 1;
        SeatPath path = isNew ? new SeatPath(seat.getX(), seat.getY(), seat.getZ()) : guided.path;
        path.tick(isMoving(seat.getDeltaMovement()));
        Vec3 place = new Vec3(path.x(), path.y(), path.z());
        seat.setAttached(GUIDED, new Guided(path, place, seat.tickCount));
        if (place.equals(seat.position())) return;
        seat.setPos(place);
        for (Entity passenger : seat.getPassengers()) seat.positionRider(passenger);
    }

    private static boolean isMoving(Vec3 movement) {
        return movement.horizontalDistance() > MIN_SPEED || Math.abs(movement.y) > MIN_CLIMB;
    }
}
