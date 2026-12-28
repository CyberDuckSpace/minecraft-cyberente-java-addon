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

/**
 * Turns the underside of a UFO that stands: the server only turns it while somebody flies. The angle is added to that of
 * the server.
 */
class RingMotion {

    /** Degrees per tick, a third of what the server does while the UFO hovers. */
    static final float PARKED_SPIN = 2.0F;
    /** The server turns the underside every fourth tick. */
    static final int SERVER_INTERVAL = 6;

    private static final float CHANGE = 0.1F;
    /** Less is not a turn (degrees). */
    private static final float MIN_TURN = 0.1F;

    private float serverAngle;
    /** Ticks since the server has turned it. */
    private int still;

    private float speed = PARKED_SPIN;
    private float last;
    private float angle;

    /** @param serverAngle where the server has turned it to, in degrees */
    void tick(float serverAngle) {
        boolean turned = Math.abs(Mth.wrapDegrees(serverAngle - this.serverAngle)) > MIN_TURN;
        this.serverAngle = serverAngle;
        this.still = turned ? 0 : Math.min(this.still + 1, SERVER_INTERVAL);
        this.speed = Mth.approach(this.speed, this.still < SERVER_INTERVAL ? 0.0F : PARKED_SPIN, CHANGE);
        this.last = this.angle;
        this.angle += this.speed;
        if (this.angle >= 360.0F) {
            this.angle -= 360.0F;
            this.last -= 360.0F;
        }
    }

    /** Degrees to add, counter-clockwise from above. */
    float angle(float partialTicks) {
        return Mth.lerp(partialTicks, this.last, this.angle);
    }
}
