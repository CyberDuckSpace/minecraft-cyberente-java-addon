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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ShipMotionTest {

    private static final double MAX_SPEED = 1.62;
    private static final float ABOUT = 0.2F;

    private final ShipMotion motion = new ShipMotion(MAX_SPEED);
    private double y = 64.0;
    private double z;

    private void fly(int ticks, double speed, double climb, boolean flown) {
        for (int tick = 0; tick < ticks; tick++) {
            this.z += speed;
            this.y += climb;
            this.motion.tick(0.0, this.y, this.z, 0.0F, flown);
        }
    }

    @Test
    void parkedShipHasNoFire() {
        fly(40, 0.0, 0.0, false);
        assertEquals(0.0F, this.motion.thrust(1.0F));
    }

    @Test
    void fireFollowsTheSpeed() {
        fly(40, 0.0, 0.0, true);
        float idle = this.motion.thrust(1.0F);
        fly(40, MAX_SPEED / 2, 0.0, true);
        float half = this.motion.thrust(1.0F);
        fly(40, MAX_SPEED, 0.0, true);
        float full = this.motion.thrust(1.0F);
        assertEquals(ShipMotion.IDLE_THRUST, idle, 0.05F);
        assertEquals(0.5F, half, ABOUT);
        assertEquals(1.0F, full, ABOUT);
        assertTrue(idle < half && half < full);
        fly(40, 0.0, 0.0, false);
        assertEquals(0.0F, this.motion.thrust(1.0F), 0.001F);
    }

    @Test
    void climbingNeedsFireAndReversingDoesNot() {
        assertEquals(ShipMotion.CLIMB_THRUST, ShipMotion.thrustOf(0.0, 1.0));
        assertEquals(ShipMotion.IDLE_THRUST, ShipMotion.thrustOf(-0.3, -1.0));
        assertEquals(1.0F, ShipMotion.thrustOf(1.4, 0.0));
    }

    @Test
    void teleportIsNoSpeed() {
        fly(40, 0.0, 0.0, true);
        this.z += 1000.0;
        fly(1, 0.0, 0.0, true);
        assertEquals(ShipMotion.IDLE_THRUST, this.motion.thrust(1.0F), 0.05F);
    }

    @Test
    void lightIsStrongerInFlight() {
        fly(40, 0.0, 0.0, false);
        assertTrue(this.motion.glow(1.0F) <= ShipMotion.PARKED_GLOW + 0.001F);
        fly(50, MAX_SPEED, 0.0, true);
        assertTrue(this.motion.glow(1.0F) > ShipMotion.PARKED_GLOW);
    }

    @Test
    void undersideTurnsByItselfOnlyWhileTheServerDoesNot() {
        RingMotion ring = new RingMotion();
        for (int tick = 0; tick < 100; tick++) ring.tick(0.0F);
        assertEquals(RingMotion.PARKED_SPIN, ring.angle(1.0F) - ring.angle(0.0F), 0.001F);
        for (int tick = 0; tick < 100; tick++) ring.tick(tick / 4 * 24.0F);
        assertEquals(0.0F, ring.angle(1.0F) - ring.angle(0.0F), 0.001F);
    }
}
