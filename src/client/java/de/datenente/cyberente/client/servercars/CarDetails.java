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
import java.util.Optional;
import java.util.function.Function;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * The small things on the body of a car or boat: steering wheel, lamps and exhaust pipes. Like the wheels in
 * {@link CarParts} they are found by their shape and texture, so nothing about them has to be in the resource pack.
 *
 * @param <F> a face
 * @param body the faces without the steering wheel
 * @param brakeLights only those at the back, a boat has more red things
 * @param exhausts where the pipes end
 */
record CarDetails<F>(
        List<F> body,
        Optional<SteeringWheel<F>> steeringWheel,
        List<Lamp> headlights,
        List<Lamp> brakeLights,
        List<Vector3fc> exhausts) {

    /** What a face shows, as far as it matters here. */
    enum Role {
        HEADLIGHT,
        TAILLIGHT,
        BLACK,
        OTHER
    }

    /** @param axis points to the driver */
    record SteeringWheel<F>(List<F> faces, Vector3fc center, Vector3fc axis) {}

    record Lamp(Vector3fc center, float width, float height) {}

    // Edges in a model whose blocks are half as big: 0.34 and 0.065 blocks
    private static final float STEERING_WHEEL = 0.17F;
    private static final float PIPE = 0.0325F;
    private static final float TOLERANCE = 0.003F;
    /** The steering wheel with its hub, seen from its middle. */
    private static final float STEERING_WHEEL_RADIUS = 0.13F;

    private static final float STEERING_WHEEL_DEPTH = 0.03F;
    /** Faces that lean less than this stand upright. */
    private static final float MIN_LEAN = 0.1F;

    private static final float STRAIGHT = 0.99F;
    /** Lamps this close to the last one are at the back, too. */
    private static final float BACK = 0.05F;

    /** The place and form of a face. */
    private record Form(Vector3f center, Vector3f normal, Vector3f min, Vector3f max, float edge, float otherEdge) {

        static Form of(List<Vector3fc> corners) {
            Vector3f min = new Vector3f(Float.POSITIVE_INFINITY);
            Vector3f max = new Vector3f(Float.NEGATIVE_INFINITY);
            Vector3f center = new Vector3f();
            for (Vector3fc corner : corners) {
                min.min(corner);
                max.max(corner);
                center.add(corner);
            }
            Vector3f first = new Vector3f(corners.get(1)).sub(corners.get(0));
            Vector3f second = new Vector3f(corners.get(2)).sub(corners.get(1));
            Vector3f normal = new Vector3f(first).cross(second);
            if (normal.lengthSquared() > 0.0F) normal.normalize();
            return new Form(center.div(corners.size()), normal, min, max, first.length(), second.length());
        }

        boolean isSquare(float size) {
            return Math.abs(this.edge - size) < TOLERANCE && Math.abs(this.otherEdge - size) < TOLERANCE;
        }

        boolean leansBack() {
            return Math.abs(this.normal.y) > MIN_LEAN && Math.abs(this.normal.z) > MIN_LEAN;
        }

        Lamp asLamp() {
            return new Lamp(this.center, this.max.x - this.min.x, this.max.y - this.min.y);
        }
    }

    static <F> CarDetails<F> of(List<F> faces, Function<F, List<Vector3fc>> corners, Function<F, Role> roles) {
        List<Lamp> headlights = new ArrayList<>();
        List<Form> taillights = new ArrayList<>();
        List<Form> steeringWheel = new ArrayList<>();
        List<Vector3fc> exhausts = new ArrayList<>();
        for (F face : faces) {
            Role role = roles.apply(face);
            if (role == Role.OTHER) continue;
            Form form = Form.of(corners.apply(face));
            boolean toFront = form.normal.z < -STRAIGHT;
            boolean toBack = form.normal.z > STRAIGHT;
            if (role == Role.HEADLIGHT && toFront) headlights.add(form.asLamp());
            if (role == Role.TAILLIGHT && toBack) taillights.add(form);
            if (role == Role.BLACK && toBack && form.isSquare(PIPE)) exhausts.add(form.center);
            if (role == Role.BLACK && form.leansBack() && form.isSquare(STEERING_WHEEL)) steeringWheel.add(form);
        }
        Optional<SteeringWheel<F>> wheel = steeringWheel(steeringWheel, faces, corners);
        List<F> body = new ArrayList<>(faces);
        wheel.ifPresent(found -> body.removeAll(found.faces));
        return new CarDetails<>(
                List.copyOf(body), wheel, List.copyOf(headlights), atTheBack(taillights), List.copyOf(exhausts));
    }

    private static List<Lamp> atTheBack(List<Form> lamps) {
        double back = lamps.stream().mapToDouble(lamp -> lamp.center.z).max().orElse(0.0);
        return lamps.stream()
                .filter(lamp -> lamp.center.z > back - BACK)
                .map(Form::asLamp)
                .toList();
    }

    /** @param plates the front and the back of the steering wheel */
    private static <F> Optional<SteeringWheel<F>> steeringWheel(
            List<Form> plates, List<F> faces, Function<F, List<Vector3fc>> corners) {
        if (plates.size() != 2) return Optional.empty();
        Vector3f center = new Vector3f(plates.getFirst().center)
                .add(plates.getLast().center)
                .mul(0.5F);
        Vector3f axis = new Vector3f(plates.getFirst().normal);
        if (axis.z < 0.0F) axis.negate();
        List<F> found = faces.stream()
                .filter(face ->
                        corners.apply(face).stream().allMatch(corner -> isOnSteeringWheel(corner, center, axis)))
                .toList();
        return found.isEmpty() ? Optional.empty() : Optional.of(new SteeringWheel<>(found, center, axis));
    }

    private static boolean isOnSteeringWheel(Vector3fc corner, Vector3fc center, Vector3fc axis) {
        Vector3f way = new Vector3f(corner).sub(center);
        float depth = way.dot(axis);
        float radius = way.sub(new Vector3f(axis).mul(depth)).length();
        return Math.abs(depth) <= STEERING_WHEEL_DEPTH && radius <= STEERING_WHEEL_RADIUS;
    }
}
