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

/**
 * How the car moves when its mouth shoots forward: it leans back and opens the mouth, jumps forward, bites, chews once
 * and pulls back. The Bedrock add-on uses the same values.
 */
public final class StrikeAnimation {

    public static final int LENGTH_TICKS = 16;

    /** When the mouth snaps shut, that is when mobs get hurt. */
    public static final int BITE_TICK = 5;

    // Pairs of tick and value, straight lines in between.
    private static final float[][] REACH = {{0, 0}, {3, -0.15F}, {5, 1}, {9, 1}, {LENGTH_TICKS, 0}};
    private static final float[][] MOUTH = {{0, 0}, {3, 1}, {4, 1}, {BITE_TICK, 0}, {7, 0.4F}, {8, 0}};
    private static final float[][] PITCH = {{0, 0}, {3, 3}, {5, -3}, {8, 1}, {11, 0}};

    private StrikeAnimation() {}

    /** How far the mouth is out: 0 = in, 1 = completely out, below 0 = pulled back. */
    public static float reach(float ticks) {
        return valueAt(REACH, ticks);
    }

    /** How far the mouth is open: 0 = closed, 1 = wide open. */
    public static float mouth(float ticks) {
        return valueAt(MOUTH, ticks);
    }

    /** How far the car leans, in degrees. Above 0 = nose up. */
    public static float pitch(float ticks) {
        return valueAt(PITCH, ticks);
    }

    private static float valueAt(float[][] frames, float ticks) {
        for (int i = 1; i < frames.length; i++) {
            float[] from = frames[i - 1];
            float[] to = frames[i];
            if (ticks < to[0]) {
                return Mth.clampedMap(ticks, from[0], to[0], from[1], to[1]);
            }
        }
        return frames[frames.length - 1][1];
    }
}
