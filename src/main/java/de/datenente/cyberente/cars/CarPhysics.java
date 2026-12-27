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
package de.datenente.cyberente.cars;

import net.minecraft.util.Mth;

/** How the car speeds up, brakes and steers. Speeds are blocks per tick (0.05 = 1 block per second). */
public final class CarPhysics {

    /** Top speed of the battle car, 54 km/h. */
    public static final double MAX_SPEED = 0.75;

    public static final double MAX_REVERSE_SPEED = 0.25;

    private static final double MAX_WATER_SPEED = 0.1;
    private static final double ACCELERATION = 0.025;
    private static final double BRAKING = 0.06;
    private static final double ROLLING_RESISTANCE = 0.015;
    private static final double FULL_STEERING_SPEED = 0.25;
    private static final float DEGREES_PER_TICK = 5.0F;

    private CarPhysics() {}

    /**
     * @param speed current speed, negative = backwards
     * @param throttle above 0 = forwards, below 0 = backwards, 0 = let it roll
     * @param maxSpeed top speed of the car; every car needs the same time to reach it
     */
    public static double nextSpeed(double speed, float throttle, boolean inWater, double maxSpeed) {
        double next;
        if (throttle == 0.0F) {
            next = Mth.approach((float) speed, 0.0F, (float) ROLLING_RESISTANCE);
        } else {
            boolean brakes = speed * throttle < 0.0;
            next = speed + Math.signum(throttle) * (brakes ? BRAKING : ACCELERATION * maxSpeed / MAX_SPEED);
        }
        return inWater
                ? Math.clamp(next, -MAX_WATER_SPEED, MAX_WATER_SPEED)
                : Math.clamp(next, -MAX_REVERSE_SPEED, maxSpeed);
    }

    /**
     * A standing car does not turn. Backwards it turns the other way round, like a real one.
     *
     * @param steering above 0 = left, below 0 = right
     * @return change of the yaw in degrees
     */
    public static float turn(double speed, float steering) {
        double strength = Math.clamp(speed / FULL_STEERING_SPEED, -1.0, 1.0);
        return (float) (-Math.signum(steering) * strength * DEGREES_PER_TICK);
    }
}
