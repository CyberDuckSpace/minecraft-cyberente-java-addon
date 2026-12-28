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

import de.datenente.cyberente.client.lights.LightQuads;
import de.datenente.cyberente.client.lights.LightShape;
import java.util.List;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/** The light of the lamps of one car model: headlights with a beam and light on the road, red lights at the back. */
record CarLamps(ItemQuads front, ItemQuads back) {

    private static final int WARM_WHITE = 0xFFF3CF;
    private static final int RED = 0xFF2A1A;
    private static final float MIDDLE = 0.5F;

    /** So the light is in front of the glass (in the model). */
    private static final float GAP = 0.004F;
    /** The shine around a lamp reaches this far over its edge (blocks). */
    private static final float SHINE = 0.3F;

    // Blocks
    private static final float BEAM_LENGTH = 4.5F;
    private static final float BEAM_WIDTH = 1.7F;
    /** The beam goes down by this part of its length. */
    private static final float BEAM_DROP = 0.09F;

    /** The light on the road in front of the car, just above the ground. */
    private static final float ROAD_HEIGHT = 0.05F;

    private static final float ROAD_WIDTH = 8.0F;
    private static final float ROAD_LENGTH = 12.0F;
    private static final float ROAD_STRENGTH = 0.5F;

    /** Lamps on the roof only shine, these many blocks above the lowest ones. */
    private static final float ROOF = 0.3F;

    /** @param scale how much bigger the car is than its model */
    static CarLamps of(LightQuads front, LightQuads back, CarDetails<?> details, float scale) {
        List<CarDetails.Lamp> headlights = details.headlights();
        double lowest =
                headlights.stream().mapToDouble(lamp -> lamp.center().y()).min().orElse(0.0);
        for (CarDetails.Lamp lamp : headlights) {
            addLamp(front, lamp, -GAP, scale);
            if (lamp.center().y() < lowest + ROOF / scale) addBeam(front, lamp, scale);
        }
        if (!headlights.isEmpty()) addRoad(front, headlights.getFirst().center().z(), scale);
        for (CarDetails.Lamp lamp : details.brakeLights()) addLamp(back, lamp, GAP, scale);
        return new CarLamps(front.build(), back.build());
    }

    private static void addLamp(LightQuads lights, CarDetails.Lamp lamp, float gap, float scale) {
        Vector3fc center = new Vector3f(lamp.center()).add(0.0F, 0.0F, gap);
        Vector3fc side = new Vector3f(lamp.width(), 0.0F, 0.0F);
        Vector3fc up = new Vector3f(0.0F, lamp.height(), 0.0F);
        lights.addCentered(LightShape.LAMP, center, side, up, 0);
        float shine = 2.0F * SHINE / scale;
        lights.addCentered(
                LightShape.GLOW,
                new Vector3f(center).add(0.0F, 0.0F, gap),
                new Vector3f(lamp.width() + shine, 0.0F, 0.0F),
                new Vector3f(0.0F, lamp.height() + shine, 0.0F),
                0);
    }

    private static void addBeam(LightQuads lights, CarDetails.Lamp lamp, float scale) {
        Vector3fc start = new Vector3f(lamp.center()).add(0.0F, 0.0F, -GAP);
        Vector3fc along = new Vector3f(0.0F, -BEAM_DROP, -1.0F).mul(BEAM_LENGTH / scale);
        float width = BEAM_WIDTH / scale;
        lights.add(LightShape.BEAM, start, new Vector3f(width, 0.0F, 0.0F), along, 0);
        lights.add(LightShape.BEAM, start, new Vector3f(0.0F, width, 0.0F), along, 0);
    }

    private static void addRoad(LightQuads lights, float front, float scale) {
        float height = MIDDLE + (ROAD_HEIGHT - ServerCars.MODEL_LIFT) / scale;
        lights.add(
                LightShape.GLOW,
                new Vector3f(MIDDLE, height, front),
                new Vector3f(ROAD_WIDTH / scale, 0.0F, 0.0F),
                new Vector3f(0.0F, 0.0F, -ROAD_LENGTH / scale),
                1);
    }

    /** Adds the lights that are on. */
    void draw(
            ItemStackRenderState output,
            ItemTransform transform,
            Matrix4fc movement,
            CarLights lights,
            float partialTicks) {
        float headlights = lights.headlights(partialTicks);
        if (headlights > 0.0F && !this.front.isEmpty()) {
            LightQuads.draw(
                    output,
                    this.front,
                    transform,
                    movement,
                    LightQuads.color(headlights, WARM_WHITE),
                    LightQuads.color(headlights * ROAD_STRENGTH, WARM_WHITE));
        }
        float rear = lights.rear(partialTicks);
        if (rear > 0.0F && !this.back.isEmpty()) {
            LightQuads.draw(output, this.back, transform, movement, LightQuads.color(rear, RED));
        }
    }
}
