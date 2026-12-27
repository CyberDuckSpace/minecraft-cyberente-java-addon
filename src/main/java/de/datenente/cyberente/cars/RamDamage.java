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

/** How much a mob is hurt by the car. 2 damage = 1 heart. */
public final class RamDamage {

    /** Damage of the bite when the mouth shoots forward. */
    public static final float STRIKE = 10.0F;

    private static final double MIN_SPEED = 0.2;
    // Enough for a zombie (20 health and a little armor).
    private static final float DAMAGE_AT_FULL_SPEED = 24.0F;

    private RamDamage() {}

    /** Damage for driving into a mob, 0 when the car is too slow. */
    public static float ofImpact(double speed) {
        if (speed < MIN_SPEED) {
            return 0.0F;
        }
        return (float) (Math.min(speed / CarPhysics.MAX_SPEED, 1.0) * DAMAGE_AT_FULL_SPEED);
    }
}
