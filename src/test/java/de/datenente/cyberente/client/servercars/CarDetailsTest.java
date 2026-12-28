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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.client.servercars.CarDetails.Role;
import java.util.List;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.junit.jupiter.api.Test;

class CarDetailsTest {

    private static final float EXACT = 1.0E-5F;
    private static final float LEAN = 0.4F;

    private record Face(String name, Role role, List<Vector3fc> corners) {}

    /** @param turn around the X axis in radians, 0 = looks to the back (+Z) */
    private static Face plate(String name, Role role, Vector3fc center, float width, float height, float turn) {
        Vector3f side = new Vector3f(width / 2.0F, 0.0F, 0.0F);
        Vector3f up = new Vector3f(0.0F, height / 2.0F, 0.0F).rotateX(turn);
        return new Face(
                name,
                role,
                List.of(
                        new Vector3f(center).sub(side).add(up),
                        new Vector3f(center).sub(side).sub(up),
                        new Vector3f(center).add(side).sub(up),
                        new Vector3f(center).add(side).add(up)));
    }

    private static CarDetails<Face> details(Face... faces) {
        return CarDetails.of(List.of(faces), Face::corners, Face::role);
    }

    @Test
    void findsTheSteeringWheelWithItsHub() {
        Vector3fc center = new Vector3f(0.3F, 0.6F, 0.3F);
        Vector3fc gap = new Vector3f(0.0F, 0.0F, 0.0075F).rotateX(-LEAN);
        float turned = (float) Math.PI - LEAN;
        CarDetails<Face> details = details(
                plate("back", Role.BLACK, new Vector3f(center).add(gap), 0.17F, 0.17F, -LEAN),
                plate("front", Role.BLACK, new Vector3f(center).sub(gap), 0.17F, 0.17F, turned),
                plate("hub", Role.OTHER, center, 0.05F, 0.05F, -LEAN),
                plate("dashboard", Role.BLACK, center, 0.6F, 0.07F, -LEAN),
                plate("seat", Role.OTHER, new Vector3f(0.3F, 0.6F, 0.6F), 0.23F, 0.25F, 0.0F));
        CarDetails.SteeringWheel<Face> wheel = details.steeringWheel().orElseThrow();
        assertEquals(
                List.of("back", "front", "hub"),
                wheel.faces().stream().map(Face::name).toList());
        assertEquals(
                List.of("dashboard", "seat"),
                details.body().stream().map(Face::name).toList());
        assertTrue(wheel.center().equals(center, EXACT));
        assertTrue(wheel.axis().z() > 0.0F, "the axis points to the driver");
    }

    @Test
    void findsLampsWhereTheyShine() {
        float turned = (float) Math.PI;
        CarDetails<Face> details = details(
                plate("headlight", Role.HEADLIGHT, new Vector3f(0.2F, 0.3F, -0.3F), 0.15F, 0.07F, turned),
                plate("inside", Role.HEADLIGHT, new Vector3f(0.2F, 0.3F, -0.2F), 0.15F, 0.07F, 0.0F),
                plate("brake light", Role.TAILLIGHT, new Vector3f(0.2F, 0.3F, 1.3F), 0.15F, 0.07F, 0.0F),
                plate("lifebuoy", Role.TAILLIGHT, new Vector3f(0.2F, 0.3F, 0.8F), 0.1F, 0.05F, 0.0F));
        assertEquals(1, details.headlights().size());
        CarDetails.Lamp lamp = details.headlights().getFirst();
        assertEquals(-0.3F, lamp.center().z(), EXACT);
        assertEquals(0.15F, lamp.width(), EXACT);
        assertEquals(0.07F, lamp.height(), EXACT);
        assertEquals(1, details.brakeLights().size());
        assertEquals(1.3F, details.brakeLights().getFirst().center().z(), EXACT);
    }

    @Test
    void findsPipes() {
        CarDetails<Face> details = details(
                plate("pipe", Role.BLACK, new Vector3f(0.2F, 0.1F, 1.3F), 0.0325F, 0.0325F, 0.0F),
                plate("plate", Role.BLACK, new Vector3f(0.5F, 0.2F, 1.3F), 0.22F, 0.07F, 0.0F));
        assertEquals(1, details.exhausts().size());
        assertTrue(details.steeringWheel().isEmpty());
        assertEquals(2, details.body().size());
    }
}
