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

class StrikeAnimationTest {

    @Test
    void nothingMovesBeforeAndAfterTheStrike() {
        for (float ticks : new float[] {0, StrikeAnimation.LENGTH_TICKS}) {
            assertEquals(0.0F, StrikeAnimation.reach(ticks));
            assertEquals(0.0F, StrikeAnimation.mouth(ticks));
            assertEquals(0.0F, StrikeAnimation.pitch(ticks));
        }
    }

    @Test
    void mouthPullsBackAndOpensBeforeItShootsForward() {
        assertTrue(StrikeAnimation.reach(3) < 0.0F);
        assertEquals(1.0F, StrikeAnimation.mouth(3));
        assertTrue(StrikeAnimation.pitch(3) > 0.0F);
    }

    @Test
    void mouthIsClosedAndOutWhenItBites() {
        assertEquals(1.0F, StrikeAnimation.reach(StrikeAnimation.BITE_TICK));
        assertEquals(0.0F, StrikeAnimation.mouth(StrikeAnimation.BITE_TICK));
    }
}
