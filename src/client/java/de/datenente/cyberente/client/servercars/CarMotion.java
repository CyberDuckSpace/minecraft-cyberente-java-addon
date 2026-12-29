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

import net.minecraft.util.Mth;

/** How the wheels and the body of one server car move, worked out from its place and direction in every tick. */
class CarMotion {

    /** Faster wheels would look like they stand still or roll backwards (blocks per tick). */
    static final double MAX_ROLL_PER_TICK = 0.26;
    /** Further than this in one tick is a teleport (blocks). */
    static final double MAX_DISTANCE = 3.0;

    static final float MAX_STEERING_ANGLE = 25.0F;
    static final float STEERING_ANGLE_PER_TICK = 5.0F;
    static final float MAX_PITCH = 1.5F;
    static final float MAX_LEAN = 2.0F;

    private static final double MIN_STEERING_DISTANCE = 0.01;
    /** Between the front and the back wheels, about the same in all models (blocks). */
    private static final double WHEELBASE = 2.2;
    /** Degrees for each block per tick² of acceleration. */
    private static final double PITCH_PER_ACCELERATION = 60.0;

    private static final double LEAN_PER_ACCELERATION = 40.0;
    /** How much of the way to its new tilt the body moves in one tick. */
    private static final float SPRING = 0.15F;

    /** One moment: way rolled by the wheels in blocks, angles in degrees. */
    private record Pose(double rolled, float steering, float pitch, float lean) {}

    private Pose last = new Pose(0.0, 0.0F, 0.0F, 0.0F);
    private Pose now = this.last;
    private boolean placed;
    private double x;
    private double z;
    private float yaw;
    private double distance;

    /**
     * @param yaw where the car looks, like the yaw of an entity
     * @param tilts whether the body moves on its wheels
     */
    void tick(double x, double z, float yaw, boolean tilts) {
        double wayX = x - this.x;
        double wayZ = z - this.z;
        double turn = Math.toRadians(Mth.wrapDegrees(yaw - this.yaw));
        boolean jumped = !this.placed || wayX * wayX + wayZ * wayZ > MAX_DISTANCE * MAX_DISTANCE;
        this.placed = true;
        this.x = x;
        this.z = z;
        this.yaw = yaw;
        if (jumped) {
            this.distance = 0.0;
            this.last = new Pose(this.now.rolled, 0.0F, 0.0F, 0.0F);
            this.now = this.last;
            return;
        }
        double driven = distanceAlong(yaw, wayX, wayZ);
        float pitch = tilts ? tilt((driven - this.distance) * PITCH_PER_ACCELERATION, MAX_PITCH) : 0.0F;
        float lean = tilts ? tilt(driven * turn * LEAN_PER_ACCELERATION, MAX_LEAN) : 0.0F;
        this.distance = driven;
        this.last = this.now;
        this.now = new Pose(
                this.last.rolled + Math.clamp(driven, -MAX_ROLL_PER_TICK, MAX_ROLL_PER_TICK),
                Mth.approach(this.last.steering, steeringOf(driven, turn), STEERING_ANGLE_PER_TICK),
                Mth.lerp(SPRING, this.last.pitch, pitch),
                Mth.lerp(SPRING, this.last.lean, lean));
    }

    /** The part of a way that goes where the car looks, negative = backwards. */
    static double distanceAlong(float yaw, double wayX, double wayZ) {
        double radians = Math.toRadians(yaw);
        return wayZ * Math.cos(radians) - wayX * Math.sin(radians);
    }

    /**
     * The angle of the front wheels on such a curve.
     *
     * @param turn radians, above 0 = clockwise like the yaw
     * @return degrees, above 0 = left
     */
    static float steeringOf(double distance, double turn) {
        if (Math.abs(distance) < MIN_STEERING_DISTANCE) return 0.0F;
        float angle = (float) Math.toDegrees(Math.atan(-turn * WHEELBASE / distance));
        return Math.clamp(angle, -MAX_STEERING_ANGLE, MAX_STEERING_ANGLE);
    }

    private static float tilt(double degrees, float max) {
        return (float) Math.clamp(degrees, -max, max);
    }

    /** Blocks driven in the last tick, negative = backwards. */
    double way() {
        return this.distance;
    }

    /** The turn of a wheel in radians, going up when the car drives forward. */
    float wheelAngle(float radius, float partialTicks) {
        double rolled = Mth.lerp(partialTicks, this.last.rolled, this.now.rolled);
        return (float) (rolled / radius % (2.0 * Math.PI));
    }

    /** Degrees of the front wheels, above 0 = left. */
    float steering(float partialTicks) {
        return Mth.lerp(partialTicks, this.last.steering, this.now.steering);
    }

    /** Degrees of the body, above 0 = the front goes up (accelerating). */
    float pitch(float partialTicks) {
        return Mth.lerp(partialTicks, this.last.pitch, this.now.pitch);
    }

    /** Degrees of the body, above 0 = the right side goes up (right curve). */
    float lean(float partialTicks) {
        return Mth.lerp(partialTicks, this.last.lean, this.now.lean);
    }
}
