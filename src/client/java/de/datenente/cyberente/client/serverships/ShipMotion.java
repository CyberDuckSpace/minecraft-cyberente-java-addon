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

import net.minecraft.util.Mth;

/** How much fire and light one spaceship has, worked out from its way in every tick. */
class ShipMotion {

    /** The fire of a ship that hovers with its pilot, 1 = full speed. */
    static final float IDLE_THRUST = 0.12F;
    /** Climbing as fast as possible needs this much fire. */
    static final float CLIMB_THRUST = 0.6F;

    static final float PARKED_GLOW = 0.35F;
    static final float FLYING_GLOW = 0.65F;

    /** Every ship climbs with this speed at most (blocks per tick). */
    private static final double MAX_CLIMB = 0.45;
    /** Further than this in one tick is a teleport (blocks). */
    private static final double MAX_DISTANCE = 4.0;
    /** How much of the way to its new value the fire goes in one tick. */
    private static final float CHANGE = 0.25F;
    /** One pulse of the light (ticks). */
    private static final float PULSE = 50.0F;

    private static final float PULSE_STRENGTH = 0.2F;
    private static final float FLICKER = 0.09F;
    private static final float FAST_FLICKER = 2.1F;
    private static final float SLOW_FLICKER = 1.3F;

    private final double maxSpeed;
    private boolean placed;
    private double x;
    private double y;
    private double z;
    private int ticks;
    private float lastThrust;
    private float thrust;
    private float lastGlow = PARKED_GLOW;
    private float glow = PARKED_GLOW;

    /** @param maxSpeed blocks per tick */
    ShipMotion(double maxSpeed) {
        this.maxSpeed = maxSpeed;
    }

    /** @param yaw where the ship looks, like the yaw of an entity */
    void tick(double x, double y, double z, float yaw, boolean flown) {
        double wayX = x - this.x;
        double wayY = y - this.y;
        double wayZ = z - this.z;
        boolean jumped = !this.placed || wayX * wayX + wayY * wayY + wayZ * wayZ > MAX_DISTANCE * MAX_DISTANCE;
        this.placed = true;
        this.x = x;
        this.y = y;
        this.z = z;
        this.ticks++;
        double radians = Math.toRadians(yaw);
        double forward = jumped ? 0.0 : wayZ * Math.cos(radians) - wayX * Math.sin(radians);
        double climb = jumped ? 0.0 : wayY;
        this.lastThrust = this.thrust;
        this.thrust =
                Mth.lerp(CHANGE, this.thrust, flown ? thrustOf(forward / this.maxSpeed, climb / MAX_CLIMB) : 0.0F);
        this.lastGlow = this.glow;
        float speed = (float) Math.clamp(Math.abs(forward) / this.maxSpeed, 0.0, 1.0);
        this.glow = Mth.lerp(CHANGE, this.glow, flown ? Mth.lerp(speed, FLYING_GLOW, 1.0F) : PARKED_GLOW);
    }

    /**
     * The fire of a ship with a pilot.
     *
     * @param forward part of the top speed, negative = backwards
     * @param climb part of the fastest climb, negative = down
     */
    static float thrustOf(double forward, double climb) {
        double needed = Math.max(forward, climb * CLIMB_THRUST);
        return (float) Math.clamp(needed, IDLE_THRUST, 1.0);
    }

    /** 0 = no fire, about 1 = full speed; flickers a little. */
    float thrust(float partialTicks) {
        float time = this.ticks + partialTicks;
        float flicker = Mth.sin(time * FAST_FLICKER) + Mth.sin(time * SLOW_FLICKER);
        return Mth.lerp(partialTicks, this.lastThrust, this.thrust) * (1.0F + FLICKER * flicker);
    }

    /** How bright the lights are, 0 to 1; goes up and down slowly. */
    float glow(float partialTicks) {
        float pulse = Mth.sin((this.ticks + partialTicks) * Mth.TWO_PI / PULSE);
        return Mth.lerp(partialTicks, this.lastGlow, this.glow) * (1.0F - PULSE_STRENGTH + PULSE_STRENGTH * pulse);
    }
}
