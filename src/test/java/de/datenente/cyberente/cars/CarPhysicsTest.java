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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CarPhysicsTest {

    private static double drive(double speed, float throttle, boolean inWater) {
        for (int tick = 0; tick < 200; tick++) {
            speed = CarPhysics.nextSpeed(speed, throttle, inWater, CarPhysics.MAX_SPEED);
        }
        return speed;
    }

    @Test
    void speedHasLimits() {
        assertEquals(CarPhysics.MAX_SPEED, drive(0.0, 1.0F, false));
        assertEquals(-CarPhysics.MAX_REVERSE_SPEED, drive(0.0, -1.0F, false));
    }

    @Test
    void everyCarReachesItsOwnTopSpeed() {
        assertEquals(1.0, CarPhysics.nextSpeed(0.99, 1.0F, false, 1.0));
        assertTrue(CarPhysics.nextSpeed(0.0, 1.0F, false, 1.0) > CarPhysics.nextSpeed(0.0, 1.0F, false, 0.5));
    }

    @Test
    void waterSlowsTheCarDown() {
        assertTrue(drive(CarPhysics.MAX_SPEED, 1.0F, true) < 0.2);
    }

    @Test
    void rollsToAStop() {
        assertEquals(0.0, drive(CarPhysics.MAX_SPEED, 0.0F, false));
        assertEquals(0.0, drive(-CarPhysics.MAX_REVERSE_SPEED, 0.0F, false));
    }

    @Test
    void brakesFasterThanItSpeedsUp() {
        double braked = 0.5 - CarPhysics.nextSpeed(0.5, -1.0F, false, CarPhysics.MAX_SPEED);
        double accelerated = CarPhysics.nextSpeed(0.5, 1.0F, false, CarPhysics.MAX_SPEED) - 0.5;
        assertTrue(braked > accelerated);
    }

    @Test
    void steersOnlyWhileMoving() {
        assertEquals(0.0F, CarPhysics.turn(0.0, 1.0F), 0.0F);
        assertTrue(CarPhysics.turn(0.5, 1.0F) < 0.0F, "left lowers the yaw");
        assertTrue(CarPhysics.turn(0.5, -1.0F) > 0.0F, "right raises the yaw");
        assertTrue(CarPhysics.turn(-0.2, 1.0F) > 0.0F, "the other way round when backwards");
    }
}
