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

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * The faces of a car model, sorted into body and wheels. So the mod needs no split models: it moves the wheels of
 * whatever the resource pack shows.
 *
 * <p>Positions are those of a baked model: 1 = 16 pixels, the middle is at 0.5, +X is right, -Z is front.
 *
 * @param <F> a face
 * @param wheels four, or none if the model has no wheels this class understands; then all faces are in the body
 */
record CarParts<F>(List<F> body, List<Wheel<F>> wheels) {

    private static final float MIDDLE = 0.5F;
    private static final int WHEELS = 4;
    /** The rim is a square picture whose corners reach out a little further than the tire. */
    private static final float CORNER = 1.14F;
    /** The hub sticks out a little. */
    private static final float HUB = 0.02F;

    private static final float TOLERANCE = 0.002F;

    /** @param radius from the axle to the ground */
    record Wheel<F>(List<F> faces, Vector3fc center, float radius) {

        boolean isFront() {
            return this.center.z() < MIDDLE;
        }
    }

    /** The space that a tire takes. */
    private record Tire(Vector3f center, Vector3f halfSize) {

        static Tire around(List<Vector3fc> corners) {
            Vector3f min = new Vector3f(Float.POSITIVE_INFINITY);
            Vector3f max = new Vector3f(Float.NEGATIVE_INFINITY);
            corners.forEach(corner -> {
                min.min(corner);
                max.max(corner);
            });
            return new Tire(
                    new Vector3f(min).add(max).mul(0.5F),
                    new Vector3f(max).sub(min).mul(0.5F));
        }

        boolean isRound() {
            return this.halfSize.y > TOLERANCE && Math.abs(this.halfSize.y - this.halfSize.z) < TOLERANCE;
        }

        boolean contains(Vector3fc corner) {
            double fromAxle = Math.hypot(corner.y() - this.center.y, corner.z() - this.center.z);
            return Math.abs(corner.x() - this.center.x) <= this.halfSize.x + HUB
                    && fromAxle <= this.halfSize.y * CORNER + TOLERANCE;
        }
    }

    static <F> CarParts<F> of(List<F> faces, Function<F, List<Vector3fc>> corners, Predicate<F> isTire) {
        List<Tire> tires = tires(faces.stream().filter(isTire).map(corners).toList());
        List<List<F>> wheels = new ArrayList<>();
        tires.forEach(tire -> wheels.add(new ArrayList<>()));
        List<F> body = new ArrayList<>();
        for (F face : faces) {
            List<Vector3fc> cornersOfFace = corners.apply(face);
            List<F> target = body;
            for (int index = 0; index < tires.size(); index++) {
                if (cornersOfFace.stream().allMatch(tires.get(index)::contains)) target = wheels.get(index);
            }
            target.add(face);
        }
        List<Wheel<F>> found = new ArrayList<>();
        for (int index = 0; index < tires.size(); index++) {
            Tire tire = tires.get(index);
            found.add(new Wheel<>(List.copyOf(wheels.get(index)), tire.center, tire.halfSize.y));
        }
        return new CarParts<>(List.copyOf(body), List.copyOf(found));
    }

    /** One tire in every corner of the car, or none at all. */
    private static List<Tire> tires(List<List<Vector3fc>> faces) {
        List<List<Vector3fc>> places = new ArrayList<>();
        for (int place = 0; place < WHEELS; place++) places.add(new ArrayList<>());
        for (List<Vector3fc> face : faces) {
            Vector3f middle = Tire.around(face).center;
            int place = (middle.x > MIDDLE ? 1 : 0) + (middle.z > MIDDLE ? 2 : 0);
            places.get(place).addAll(face);
        }
        if (places.stream().anyMatch(List::isEmpty)) return List.of();
        List<Tire> tires = places.stream().map(Tire::around).toList();
        return tires.stream().allMatch(Tire::isRound) ? tires : List.of();
    }
}
