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

/** When the lights of one car are on: headlights in the dark with a driver, brake lights while it slows down fast. */
class CarLights {

    /** At night under the open sky it is 4, in a lit street about 10. */
    static final int DARK = 7;
    /** The headlights go off only when it is brighter than this, so they do not flicker below street lamps. */
    static final int BRIGHT = 10;

    /** The server brakes with 0.04 blocks per tick², rolling is 0.008. */
    static final double BRAKING = 0.02;
    /** The brake lights stay on at least this long (ticks). */
    static final int BRAKE_TICKS = 6;

    /** The rear lights in the dark, 1 = braking. */
    static final float REAR_LIGHT = 0.45F;

    private static final float HEADLIGHTS_PER_TICK = 0.2F;
    private static final float BRAKE_PER_TICK = 0.35F;
    private static final double SMOOTHING = 0.4;

    private boolean dark;
    private double slowing;
    private double speed;
    private int brakeTicks;
    private float lastHeadlights;
    private float headlights;
    private float lastRear;
    private float rear;

    /**
     * @param brightness of the place, 0 to 15
     * @param way driven in this tick in blocks, negative = backwards
     */
    void tick(int brightness, boolean driven, double way) {
        if (brightness <= DARK) this.dark = true;
        else if (brightness >= BRIGHT) this.dark = false;
        double now = Math.abs(way);
        this.slowing = Mth.lerp(SMOOTHING, this.slowing, this.speed - now);
        this.speed = now;
        this.brakeTicks = this.slowing > BRAKING ? BRAKE_TICKS : Math.max(0, this.brakeTicks - 1);
        boolean on = driven && this.dark;
        this.lastHeadlights = this.headlights;
        this.headlights = Mth.approach(this.headlights, on ? 1.0F : 0.0F, HEADLIGHTS_PER_TICK);
        this.lastRear = this.rear;
        this.rear = Mth.approach(this.rear, isBraking() ? 1.0F : on ? REAR_LIGHT : 0.0F, BRAKE_PER_TICK);
    }

    boolean isBraking() {
        return this.brakeTicks > 0;
    }

    /** Blocks per tick² the car gets faster, negative = slower. */
    double acceleration() {
        return -this.slowing;
    }

    /** 0 = off, 1 = on. */
    float headlights(float partialTicks) {
        return Mth.lerp(partialTicks, this.lastHeadlights, this.headlights);
    }

    /** 0 = off, {@link #REAR_LIGHT} = on in the dark, 1 = braking. */
    float rear(float partialTicks) {
        return Mth.lerp(partialTicks, this.lastRear, this.rear);
    }
}
