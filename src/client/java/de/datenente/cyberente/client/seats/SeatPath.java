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

/**
 * Where a seat is between the places the server sends. The server sends one every {@link #INTERVAL} ticks, but they come
 * early or late, and each one changes the speed at once. This keeps its own clock that only slowly follows the packets,
 * goes on for a moment when one is late, and takes the middle of the last ticks, which makes corners round. It never
 * goes further than the seat did, except for that moment.
 */
final class SeatPath {

    /** Ticks between two places of a pig. */
    static final double INTERVAL = 3.0;
    /** This long the seat goes on when a packet is late (ticks). */
    static final double COAST = 2.0;
    /** Further than this between two packets is a teleport (blocks). */
    static final double MAX_WAY = 12.0;

    private static final int WINDOW = 3;
    /** How much of being late or early the clock makes up for in one tick. */
    private static final double CLOCK_CORRECTION = 0.12;

    private static final double CLOCK_CALMS_DOWN = 0.25;

    /** X, Y and Z of the last two places of the server. */
    private final double[] from = new double[3];

    private final double[] to = new double[3];
    /** The last places on the way, one line for each tick. */
    private final double[][] window = new double[WINDOW][3];

    private int index;
    /** Ticks since {@link #from}. */
    private double clock = INTERVAL;

    private double clockSpeed = 1.0;
    /** Ticks since the last packet. */
    private int waiting;

    SeatPath(double x, double y, double z) {
        jump(x, y, z);
    }

    /** The seat is somewhere else now, without a way there. */
    void jump(double x, double y, double z) {
        set(this.from, x, y, z);
        set(this.to, x, y, z);
        for (double[] place : this.window) set(place, x, y, z);
        this.clock = INTERVAL;
        this.clockSpeed = 1.0;
        this.waiting = 0;
    }

    /** The server has sent a place. */
    void receive(double x, double y, double z) {
        double wayX = x - this.to[0];
        double wayY = y - this.to[1];
        double wayZ = z - this.to[2];
        if (wayX * wayX + wayY * wayY + wayZ * wayZ > MAX_WAY * MAX_WAY) {
            jump(x, y, z);
            return;
        }
        double late = this.clock - INTERVAL;
        this.clockSpeed = 1.0 - late * CLOCK_CORRECTION;
        this.clock = Math.max(late, -1.0);
        this.waiting = 0;
        System.arraycopy(this.to, 0, this.from, 0, this.to.length);
        set(this.to, x, y, z);
    }

    /** @param moving whether the seat still moves, as far as the server has said */
    void tick(boolean moving) {
        this.waiting++;
        boolean late = moving && this.waiting <= INTERVAL + COAST;
        this.clock = Math.min(this.clock + this.clockSpeed, late ? INTERVAL + COAST : INTERVAL);
        this.clockSpeed += (1.0 - this.clockSpeed) * CLOCK_CALMS_DOWN;
        this.index = (this.index + 1) % WINDOW;
        double part = this.clock / INTERVAL;
        for (int axis = 0; axis < this.to.length; axis++) {
            this.window[this.index][axis] = this.from[axis] + (this.to[axis] - this.from[axis]) * part;
        }
    }

    double x() {
        return middle(0);
    }

    double y() {
        return middle(1);
    }

    double z() {
        return middle(2);
    }

    private double middle(int axis) {
        double sum = 0.0;
        for (double[] place : this.window) sum += place[axis];
        return sum / WINDOW;
    }

    private static void set(double[] place, double x, double y, double z) {
        place[0] = x;
        place[1] = y;
        place[2] = z;
    }
}
