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
package de.datenente.cyberente.client.seats;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SeatPathTest {

    private static final double SPEED = 0.6;
    private static final double EXACT = 1.0E-9;

    /** The arrival of the packets, up to one tick early or late. */
    private static final int[] JITTER = {0, 1, 0, -1, 1, 1, -1, 0, 0, 1, -1, 0};

    private double fastest;
    private double slowest = Double.MAX_VALUE;

    private final SeatPath path = new SeatPath(0.0, 64.0, 0.0);

    private void drive(int packets, int[] jitter) {
        drive(packets, jitter, 4);
    }

    /**
     * Drives along X, the packets have the places of a seat with constant speed.
     *
     * @param start packets after which the speed is measured
     */
    private void drive(int packets, int[] jitter, int start) {
        int tick = 0;
        for (int packet = 1; packet <= packets; packet++) {
            int arrival = packet * 3 + jitter[packet % jitter.length];
            while (tick < arrival) {
                double before = this.path.x();
                this.path.tick(true);
                tick++;
                if (packet > start) {
                    this.fastest = Math.max(this.fastest, this.path.x() - before);
                    this.slowest = Math.min(this.slowest, this.path.x() - before);
                }
            }
            this.path.receive(packet * 3 * SPEED, 64.0, 0.0);
        }
    }

    @Test
    void drivesEvenly() {
        drive(40, new int[] {0}, 20);
        assertEquals(SPEED, this.fastest, 0.001);
        assertEquals(SPEED, this.slowest, 0.001);
    }

    /** The clock needs some packets to find its pace. */
    @Test
    void isAlmostEvenSoonAfterTheStart() {
        drive(20, new int[] {0});
        assertEquals(SPEED, this.fastest, SPEED * 0.1);
        assertEquals(SPEED, this.slowest, SPEED * 0.1);
    }

    @Test
    void latePacketsDoNotStopIt() {
        drive(120, JITTER);
        assertTrue(this.slowest > SPEED * 0.6, "slowest: " + this.slowest);
        assertTrue(this.fastest < SPEED * 1.4, "fastest: " + this.fastest);
    }

    @Test
    void stopsWhereTheServerSays() {
        drive(20, new int[] {0});
        double end = 20 * 3 * SPEED;
        for (int tick = 0; tick < 10; tick++) {
            this.path.tick(false);
            assertTrue(this.path.x() <= end + EXACT, "too far: " + this.path.x());
        }
        assertEquals(end, this.path.x(), EXACT);
        assertEquals(64.0, this.path.y(), EXACT);
    }

    @Test
    void comesBackWhenThePacketsStayAway() {
        drive(20, new int[] {0});
        for (int tick = 0; tick < 20; tick++) this.path.tick(true);
        assertEquals(20 * 3 * SPEED, this.path.x(), EXACT);
    }

    @Test
    void startsWithoutAJump() {
        for (int tick = 0; tick < 100; tick++) this.path.tick(false);
        this.path.receive(3 * SPEED, 64.0, 0.0);
        this.path.tick(true);
        assertTrue(this.path.x() < SPEED, "first tick: " + this.path.x());
    }

    @Test
    void teleportsAtOnce() {
        drive(5, new int[] {0});
        this.path.receive(500.0, 80.0, 3.0);
        this.path.tick(true);
        assertEquals(500.0, this.path.x(), EXACT);
        assertEquals(80.0, this.path.y(), EXACT);
        assertEquals(3.0, this.path.z(), EXACT);
    }
}
