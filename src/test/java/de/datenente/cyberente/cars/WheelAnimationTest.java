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

class WheelAnimationTest {

    private final WheelAnimation wheels = new WheelAnimation();

    @Test
    void wheelsRollInDrivingDirection() {
        this.wheels.tick(0.1, 0.0F);
        assertEquals(18.3F, this.wheels.roll(1.0F), 0.1F);
        this.wheels.tick(-0.1, 0.0F);
        assertEquals(0.0F, this.wheels.roll(1.0F), 0.1F);
    }

    @Test
    void rollNeverJumps() {
        for (int i = 0; i < 20; i++) {
            this.wheels.tick(CarPhysics.MAX_SPEED, 0.0F);
            assertEquals(60.0F, this.wheels.roll(1.0F) - this.wheels.roll(0.0F), 0.01F);
        }
    }

    @Test
    void frontWheelsTurnSlowlyAndGoBack() {
        this.wheels.tick(0.0, 1.0F);
        assertEquals(7.5F, this.wheels.steeringAngle(1.0F));
        for (int i = 0; i < 10; i++) {
            this.wheels.tick(0.0, 1.0F);
        }
        assertEquals(30.0F, this.wheels.steeringAngle(1.0F));
        for (int i = 0; i < 10; i++) {
            this.wheels.tick(0.0, 0.0F);
        }
        assertEquals(0.0F, this.wheels.steeringAngle(1.0F));
    }

    @Test
    void steeringOfOthersFollowsTheTurn() {
        for (double distance : new double[] {0.1, CarPhysics.MAX_SPEED, -CarPhysics.MAX_REVERSE_SPEED}) {
            for (float steering : new float[] {-1.0F, 1.0F}) {
                float yawChange = CarPhysics.turn(distance, steering);
                assertEquals(steering, WheelAnimation.steeringOf(distance, yawChange), 0.001F);
            }
        }
        assertTrue(WheelAnimation.steeringOf(0.0, 5.0F) == 0.0F);
    }
}
