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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ShipKindsTest {

    private final ShipKinds kinds = ShipKinds.bundled();

    private ShipKind kind(String id) {
        return this.kinds.all().stream()
                .filter(kind -> kind.id().equals(id))
                .findFirst()
                .orElseThrow();
    }

    /** What a client sees of a ship with this paint. */
    private static List<ShipKind.Box> displays(ShipKind.Shape shape, String paint) {
        List<ShipKind.Box> displays = new ArrayList<>();
        for (ShipKind.Box box : shape.boxes()) {
            displays.add(new ShipKind.Box(box.isPaint() ? paint : box.block(), box.width(), box.height(), box.depth()));
        }
        return displays;
    }

    @Test
    void knowsAllShips() {
        assertEquals(
                List.of("ufo", "ship_scout", "ship_rescue", "ship_freighter", "ship_fighter"),
                this.kinds.all().stream().map(ShipKind::id).toList());
    }

    @Test
    void recognisesEveryShapeAsItsShipOnly() {
        for (ShipKind ship : this.kinds.all()) {
            for (ShipKind.Shape shape : ship.shapes()) {
                List<ShipKind.Box> displays = displays(shape, "red_concrete");
                for (ShipKind other : this.kinds.all()) {
                    assertEquals(
                            other == ship ? Optional.of(shape) : Optional.empty(),
                            other.shapeOf(displays),
                            ship.id() + " as " + other.id());
                }
            }
        }
    }

    @Test
    void knowsTheUfoOfOlderServers() {
        List<ShipKind.Shape> shapes = kind("ufo").shapes();
        assertEquals(2, shapes.size());
        assertEquals(17, shapes.getFirst().boxes().size());
        assertEquals(14, shapes.getLast().boxes().size());
        assertTrue(shapes.stream().allMatch(ShipKind.Shape::hasRing));
    }

    @Test
    void somethingElseIsNoShip() {
        ShipKind scout = kind("ship_scout");
        List<ShipKind.Box> displays = displays(scout.shapes().getFirst(), "red_concrete");
        assertTrue(scout.shapeOf(displays.subList(1, displays.size())).isEmpty());
        ShipKind.Box first = displays.getFirst();
        displays.set(0, new ShipKind.Box(first.block(), first.width() + 0.1F, first.height(), first.depth()));
        assertTrue(scout.shapeOf(displays).isEmpty());
        displays.set(0, new ShipKind.Box("stone", first.width(), first.height(), first.depth()));
        assertTrue(scout.shapeOf(displays).isEmpty());
        assertTrue(scout.shapeOf(List.of()).isEmpty());
    }

    @Test
    void aShipHasOneColour() {
        ShipKind scout = kind("ship_scout");
        List<ShipKind.Box> displays = displays(scout.shapes().getFirst(), "red_concrete");
        int painted = scout.shapes().getFirst().paintedBox();
        ShipKind.Box box = displays.get(painted);
        displays.set(painted, new ShipKind.Box("blue_concrete", box.width(), box.height(), box.depth()));
        assertTrue(scout.shapeOf(displays).isEmpty());
    }

    @ParameterizedTest
    @CsvSource({
        "ufo, light_gray_concrete, ufo",
        "ufo, light_blue_concrete, ufo_light_blue",
        "ship_scout, cyan_concrete, ship_scout_cyan"
    })
    void paintTellsTheModel(String kind, String paint, String look) {
        assertEquals(look, kind(kind).lookOf(paint));
        assertEquals(
                kind,
                this.kinds
                        .ofModel(Identifier.fromNamespaceAndPath(ShipKinds.NAMESPACE, look))
                        .orElseThrow()
                        .id());
    }

    @Test
    void theUndersideIsNoShip() {
        Identifier ring = Identifier.parse("cyberente:ufo_ring");
        assertTrue(ShipKinds.isRing(ring));
        assertTrue(this.kinds.ofModel(ring).isEmpty());
        assertEquals("ufo", this.kinds.withRing().orElseThrow().id());
        assertTrue(this.kinds.ofModel(Identifier.parse("minecraft:ufo")).isEmpty());
        assertTrue(this.kinds.ofModel(Identifier.parse("cyberente:car_red")).isEmpty());
        assertFalse(ShipKinds.isRing(Identifier.parse("minecraft:ufo_ring")));
    }
}
