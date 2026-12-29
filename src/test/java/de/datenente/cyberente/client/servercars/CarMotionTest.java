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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CarMotionTest {

    private static final float RADIUS = 0.25F;
    // The fastest turn of the server: 5 degrees per tick from 0.15 blocks per tick on.
    private static final float TURN = 5.0F;

    private final CarMotion motion = new CarMotion();
    private double x;
    private double z;
    private float yaw;

    private void drive(double distance, float turn) {
        this.yaw += turn;
        this.x -= Math.sin(Math.toRadians(this.yaw)) * distance;
        this.z += Math.cos(Math.toRadians(this.yaw)) * distance;
        this.motion.tick(this.x, this.z, this.yaw, true);
    }

    private void drive(double distance, float turn, int ticks) {
        for (int tick = 0; tick < ticks; tick++) drive(distance, turn);
    }

    @Test
    void aCarWithATurretDoesNotTilt() {
        double place = 0.0;
        for (int tick = 0; tick < 20; tick++) {
            place += tick * 0.02;
            this.motion.tick(place, place, tick * TURN, false);
            assertEquals(0.0F, this.motion.pitch(1.0F));
            assertEquals(0.0F, this.motion.lean(1.0F));
        }
    }

    @Test
    void wheelsRollAsFarAsTheCarDrives() {
        drive(0.0, 0.0F);
        drive(0.1, 0.0F, 3);
        assertEquals(0.3F / RADIUS, this.motion.wheelAngle(RADIUS, 1.0F), 0.001F);
        assertEquals(0.25F / RADIUS, this.motion.wheelAngle(RADIUS, 0.5F), 0.001F);
        assertEquals(0.3F / 0.3F, this.motion.wheelAngle(0.3F, 1.0F), 0.001F);
        drive(-0.1, 0.0F, 3);
        assertEquals(0.0F, this.motion.wheelAngle(RADIUS, 1.0F), 0.001F);
    }

    @Test
    void directionDoesNotMatterForTheRoll() {
        this.yaw = 215.0F;
        drive(0.0, 0.0F);
        drive(0.2, 0.0F);
        assertEquals(0.2F / RADIUS, this.motion.wheelAngle(RADIUS, 1.0F), 0.001F);
    }

    @Test
    void slidingSidewaysDoesNotRoll() {
        assertEquals(0.0, CarMotion.distanceAlong(0.0F, 1.0, 0.0), 1.0E-6);
        assertEquals(1.0, CarMotion.distanceAlong(90.0F, -1.0, 0.0), 1.0E-6);
        assertEquals(-1.0, CarMotion.distanceAlong(180.0F, 0.0, 1.0), 1.0E-6);
    }

    @Test
    void fastWheelsHaveALimit() {
        drive(0.0, 0.0F);
        drive(0.75, 0.0F);
        assertEquals(CarMotion.MAX_ROLL_PER_TICK / RADIUS, this.motion.wheelAngle(RADIUS, 1.0F), 0.001);
    }

    @Test
    void teleportsAndTheFirstTickMoveNothing() {
        this.x = 5000.0;
        this.yaw = 90.0F;
        drive(0.0, 0.0F);
        assertEquals(0.0F, this.motion.wheelAngle(RADIUS, 1.0F));
        this.x = -5000.0;
        drive(0.0, 45.0F);
        assertEquals(0.0F, this.motion.wheelAngle(RADIUS, 1.0F));
        assertEquals(0.0F, this.motion.steering(1.0F));
        assertEquals(0.0F, this.motion.pitch(1.0F));
    }

    @Test
    void frontWheelsPointIntoTheCurve() {
        // The yaw goes up in a right curve.
        assertTrue(CarMotion.steeringOf(0.5, Math.toRadians(TURN)) < -5.0F);
        assertTrue(CarMotion.steeringOf(0.5, Math.toRadians(-TURN)) > 5.0F);
        assertEquals(0.0F, CarMotion.steeringOf(0.5, 0.0), 1.0E-6F);
        assertEquals(CarMotion.MAX_STEERING_ANGLE, CarMotion.steeringOf(0.1, Math.toRadians(-TURN)));
    }

    @Test
    void reversingWithTheSameSteeringTurnsTheOtherWay() {
        double turn = Math.toRadians(TURN);
        assertEquals(CarMotion.steeringOf(0.5, turn), CarMotion.steeringOf(-0.5, -turn), 0.001F);
    }

    @Test
    void standingCarHasStraightWheels() {
        assertEquals(0.0F, CarMotion.steeringOf(0.0, 0.0), 1.0E-6F);
        assertEquals(0.0F, CarMotion.steeringOf(0.0, 1.0), 1.0E-6F);
    }

    @Test
    void steeringMovesSlowlyAndGoesBack() {
        drive(0.0, 0.0F);
        drive(0.15, -TURN);
        assertEquals(CarMotion.STEERING_ANGLE_PER_TICK, this.motion.steering(1.0F));
        drive(0.15, -TURN, 10);
        assertEquals(CarMotion.MAX_STEERING_ANGLE, this.motion.steering(1.0F));
        drive(0.15, 0.0F, 10);
        assertEquals(0.0F, this.motion.steering(1.0F));
    }

    @Test
    void turnOverTheEndOfTheYawIsSmall() {
        this.yaw = 179.0F;
        drive(0.0, 0.0F);
        this.yaw = -179.0F;
        drive(0.5, 0.0F, 1);
        assertTrue(this.motion.steering(1.0F) < 0.0F);
    }

    @Test
    void bodyNodsAndLeansALittle() {
        drive(0.0, 0.0F);
        drive(0.3, 0.0F);
        assertTrue(this.motion.pitch(1.0F) > 0.0F, "the front goes up with gas");
        drive(0.3, 0.0F, 40);
        assertEquals(0.0F, this.motion.pitch(1.0F), 0.01F);
        drive(0.0, 0.0F);
        assertTrue(this.motion.pitch(1.0F) < 0.0F, "the front goes down with the brakes");

        drive(0.7, TURN, 40);
        assertTrue(this.motion.lean(1.0F) > 0.5F, "the body leans to the left in a right curve");
        assertTrue(this.motion.lean(1.0F) <= CarMotion.MAX_LEAN);
    }
}
