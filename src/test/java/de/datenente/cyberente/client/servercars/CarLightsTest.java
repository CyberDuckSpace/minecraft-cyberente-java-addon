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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CarLightsTest {

    private static final int NIGHT = 4;
    private static final int DAY = 15;
    private static final double SPEED = 0.6;

    private final CarLights lights = new CarLights();

    private void tick(int ticks, int brightness, boolean driven, double way) {
        for (int tick = 0; tick < ticks; tick++) this.lights.tick(brightness, driven, way);
    }

    /** Gets slower by the same amount in every tick. */
    private boolean brakesWhile(double slower) {
        tick(20, DAY, true, SPEED);
        boolean braking = false;
        for (double way = SPEED; way > 0.0; way -= slower) {
            tick(1, DAY, true, way);
            braking |= this.lights.isBraking();
        }
        return braking;
    }

    @Test
    void headlightsNeedDarknessAndADriver() {
        tick(20, DAY, true, SPEED);
        assertEquals(0.0F, this.lights.headlights(1.0F));
        tick(20, NIGHT, false, 0.0);
        assertEquals(0.0F, this.lights.headlights(1.0F));
        tick(20, NIGHT, true, 0.0);
        assertEquals(1.0F, this.lights.headlights(1.0F));
        assertEquals(CarLights.REAR_LIGHT, this.lights.rear(1.0F));
    }

    @Test
    void headlightsStayOnBelowAStreetLamp() {
        tick(20, NIGHT, true, SPEED);
        tick(20, CarLights.BRIGHT - 1, true, SPEED);
        assertEquals(1.0F, this.lights.headlights(1.0F));
        tick(20, CarLights.BRIGHT, true, SPEED);
        assertEquals(0.0F, this.lights.headlights(1.0F));
    }

    @Test
    void brakingSwitchesTheBrakeLightsOn() {
        assertTrue(brakesWhile(0.04));
        assertEquals(1.0F, this.lights.rear(1.0F));
        tick(30, DAY, true, 0.0);
        assertFalse(this.lights.isBraking());
        assertEquals(0.0F, this.lights.rear(1.0F));
    }

    @Test
    void rollingAndReversingAreNoBraking() {
        assertFalse(brakesWhile(0.008));
        tick(20, DAY, true, -0.15);
        assertFalse(this.lights.isBraking());
    }

    @Test
    void exhaustFollowsTheEngine() {
        assertEquals(CarExhaust.IDLE_INTERVAL, CarExhaust.interval(0.0, 0.0));
        assertEquals(CarExhaust.DRIVING_INTERVAL, CarExhaust.interval(SPEED, 0.0));
        assertEquals(CarExhaust.DRIVING_INTERVAL, CarExhaust.interval(SPEED, -0.04));
        assertEquals(CarExhaust.ACCELERATING_INTERVAL, CarExhaust.interval(0.1, 0.015));
    }
}
