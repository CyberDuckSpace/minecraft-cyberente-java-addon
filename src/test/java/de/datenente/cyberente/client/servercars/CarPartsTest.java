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

import java.util.ArrayList;
import java.util.List;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.junit.jupiter.api.Test;

class CarPartsTest {

    private static final float LEFT = 0.12F;
    private static final float RIGHT = 0.88F;
    private static final float FRONT = 0.0F;
    private static final float BACK = 1.0F;
    private static final float RADIUS = 0.125F;

    private record Face(String name, List<Vector3fc> corners) {}

    /** A square seen from the side. */
    private static Face square(String name, float x, float y, float z, float halfSize) {
        List<Vector3fc> corners = new ArrayList<>();
        for (float[] corner : new float[][] {{1, 1}, {1, -1}, {-1, -1}, {-1, 1}}) {
            corners.add(new Vector3f(x, y + corner[0] * halfSize, z + corner[1] * halfSize));
        }
        return new Face(name, corners);
    }

    /** Both sides of a tire and the rim. */
    private static List<Face> wheel(float x, float z) {
        // A square with the same flat sides as the octagon would have its corners too far out.
        float half = RADIUS;
        List<Vector3fc> tall = List.of(
                new Vector3f(x - 0.05F, RADIUS + half, z - 0.05F),
                new Vector3f(x + 0.05F, RADIUS + half, z + 0.05F),
                new Vector3f(x + 0.05F, RADIUS - half, z + 0.05F),
                new Vector3f(x - 0.05F, RADIUS - half, z - 0.05F));
        List<Vector3fc> wide = List.of(
                new Vector3f(x - 0.05F, RADIUS + 0.05F, z - half),
                new Vector3f(x + 0.05F, RADIUS + 0.05F, z + half),
                new Vector3f(x + 0.05F, RADIUS - 0.05F, z + half),
                new Vector3f(x - 0.05F, RADIUS - 0.05F, z - half));
        return List.of(new Face("tire", tall), new Face("tire", wide), square("rim", x + 0.06F, RADIUS, z, 0.08F));
    }

    private static CarParts<Face> split(List<Face> faces) {
        return CarParts.of(faces, Face::corners, face -> face.name().equals("tire"));
    }

    private static List<Face> car() {
        List<Face> faces = new ArrayList<>();
        for (float x : new float[] {LEFT, RIGHT}) {
            for (float z : new float[] {FRONT, BACK}) faces.addAll(wheel(x, z));
        }
        faces.add(square("door", LEFT, 0.4F, 0.5F, 0.3F));
        faces.add(square("light", LEFT, 0.4F, FRONT, 0.02F));
        return faces;
    }

    @Test
    void findsFourWheelsWithTheirRims() {
        CarParts<Face> parts = split(car());
        assertEquals(
                List.of("door", "light"), parts.body().stream().map(Face::name).toList());
        assertEquals(4, parts.wheels().size());
        for (CarParts.Wheel<Face> wheel : parts.wheels()) {
            assertEquals(3, wheel.faces().size());
            assertEquals(RADIUS, wheel.radius(), 1.0E-5F);
            assertEquals(RADIUS, wheel.center().y(), 1.0E-5F);
        }
        assertEquals(2, parts.wheels().stream().filter(CarParts.Wheel::isFront).count());
    }

    @Test
    void carWithoutFourTiresStaysInOnePiece() {
        List<Face> faces = car();
        faces.removeAll(wheel(LEFT, FRONT));
        assertInOnePiece(faces);
        assertInOnePiece(List.of(square("mouth", 0.5F, 0.2F, FRONT, 0.2F)));
        assertInOnePiece(List.of());
    }

    @Test
    void tiresThatAreNotRoundStayInOnePiece() {
        List<Face> faces = car();
        faces.add(square("tire", LEFT, 0.6F, FRONT, 0.05F));
        assertInOnePiece(faces);
    }

    private static void assertInOnePiece(List<Face> faces) {
        CarParts<Face> parts = split(faces);
        assertEquals(faces, parts.body());
        assertTrue(parts.wheels().isEmpty());
    }
}
