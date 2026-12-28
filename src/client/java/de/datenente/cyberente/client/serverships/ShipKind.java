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

import java.util.List;
import java.util.Optional;
import org.joml.Vector3fc;

/**
 * A kind of spaceship as {@code ships.json} describes it. Places are blocks from the ground below its middle: +Z is the
 * front, +X the left side.
 *
 * @param id the name of its item model, the colour follows after it
 * @param speed blocks per tick at full speed
 * @param engines where fire comes out, to the back
 * @param nozzle how wide an engine is
 * @param flame the colour of the fire
 * @param lamps on the hull
 * @param ringLamps on the underside, only the UFO has one
 * @param shapes how it looks without the resource pack; more than one if servers with another version know another one
 */
record ShipKind(
        String id,
        double speed,
        List<Vector3fc> engines,
        float nozzle,
        int flame,
        List<Vector3fc> lamps,
        List<Vector3fc> ringLamps,
        List<Shape> shapes) {

    private static final String CONCRETE = "_concrete";
    /** The block of a ship nobody has painted, and its place in {@link Shape}. */
    private static final String PLAIN = "light_gray_concrete";

    private static final String PAINT = "paint";

    /** One block display. The block is a name without namespace, or {@code paint}: the colour of the ship. */
    record Box(String block, float width, float height, float depth) {

        private static final float TOLERANCE = 0.002F;

        boolean isPaint() {
            return this.block.equals(PAINT);
        }

        /** Whether a display in the world is this box. */
        boolean matches(Box display) {
            return (isPaint() ? display.block.endsWith(CONCRETE) : display.block.equals(this.block))
                    && Math.abs(display.width - this.width) < TOLERANCE
                    && Math.abs(display.height - this.height) < TOLERANCE
                    && Math.abs(display.depth - this.depth) < TOLERANCE;
        }
    }

    /**
     * All block displays of a ship, in the order in which they ride it.
     *
     * @param hull how many of them belong to the hull, the others are the underside
     */
    record Shape(List<Box> boxes, int hull) {

        boolean matches(List<Box> displays) {
            if (displays.size() != this.boxes.size()) return false;
            String paint = displays.get(paintedBox()).block;
            for (int index = 0; index < displays.size(); index++) {
                Box box = this.boxes.get(index);
                if (!box.matches(displays.get(index))) return false;
                if (box.isPaint() && !displays.get(index).block.equals(paint)) return false;
            }
            return true;
        }

        /** The first box with the colour of the ship. */
        int paintedBox() {
            for (int index = 0; index < this.boxes.size(); index++) {
                if (this.boxes.get(index).isPaint()) return index;
            }
            throw new IllegalStateException("A ship without paint");
        }

        boolean hasRing() {
            return this.hull < this.boxes.size();
        }
    }

    /** The shape these displays have, if they are such a ship. */
    Optional<Shape> shapeOf(List<Box> displays) {
        return this.shapes.stream().filter(shape -> shape.matches(displays)).findFirst();
    }

    /** The path of the item model with this block as paint. */
    String lookOf(String paint) {
        if (paint.equals(PLAIN)) return this.id;
        return this.id + "_" + paint.substring(0, paint.length() - CONCRETE.length());
    }

    /** Whether an item model (the path of its name) is the hull of this kind. */
    boolean isLook(String path) {
        return path.equals(this.id) || path.startsWith(this.id + "_") && !path.equals(ShipKinds.RING);
    }
}
