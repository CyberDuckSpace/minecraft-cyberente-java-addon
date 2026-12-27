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

/** How the wheels of one car roll and steer (client only). */
public class WheelAnimation {

    private static final double RADIUS = 0.3125;
    // Faster wheels would look like they stand still or roll backwards.
    private static final float MAX_ROLL_PER_TICK = 60.0F;
    private static final float MAX_STEERING_ANGLE = 30.0F;
    private static final float STEERING_ANGLE_PER_TICK = 7.5F;
    private static final double MIN_DISTANCE = 0.01;

    private float roll;
    private float lastRoll;
    private float steeringAngle;
    private float lastSteeringAngle;

    /**
     * @param distance blocks driven in this tick, negative = backwards
     * @param steering 1 = left, -1 = right
     */
    public void tick(double distance, float steering) {
        // Both values of the roll go back together, so there is no jump in between.
        this.lastRoll = Mth.wrapDegrees(this.roll);
        this.roll = this.lastRoll + rollOf(distance);
        this.lastSteeringAngle = this.steeringAngle;
        this.steeringAngle = Mth.approach(this.steeringAngle, steering * MAX_STEERING_ANGLE, STEERING_ANGLE_PER_TICK);
    }

    /** The steering of a car that somebody else drives, from the way it turns. */
    public static float steeringOf(double distance, float yawChange) {
        if (Math.abs(distance) < MIN_DISTANCE) {
            return 0.0F;
        }
        float fullTurn = CarPhysics.turn(distance, 1.0F);
        return Math.clamp(yawChange / fullTurn, -1.0F, 1.0F);
    }

    /** Degrees, going up when the car drives forward. */
    public float roll(float partialTicks) {
        return Mth.lerp(partialTicks, this.lastRoll, this.roll);
    }

    /** Degrees of the front wheels, above 0 = left. */
    public float steeringAngle(float partialTicks) {
        return Mth.lerp(partialTicks, this.lastSteeringAngle, this.steeringAngle);
    }

    private static float rollOf(double distance) {
        float degrees = (float) Math.toDegrees(distance / RADIUS);
        return Math.clamp(degrees, -MAX_ROLL_PER_TICK, MAX_ROLL_PER_TICK);
    }
}
