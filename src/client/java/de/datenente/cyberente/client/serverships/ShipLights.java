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

import de.datenente.cyberente.client.lights.LightQuads;
import de.datenente.cyberente.client.lights.LightShape;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * The fire of the engines and the shine of the lamps of one kind of ship. All places are blocks in the space of an item
 * model without its own size, so it does not matter how the resource pack scales its models.
 *
 * @param fire one block long, it is stretched when it is drawn
 * @param nozzle where the fire starts (Z)
 * @param length of the fire at full speed
 */
record ShipLights(ItemQuads fire, float nozzle, float length, int flame, ItemQuads shine) {

    static final int GREEN = 0x7DFFB2;

    private static final int WHITE = 0xFFFFFF;
    private static final int LAMP = 0xD8F7FF;
    private static final float MIDDLE = 0.5F;

    /** Pictures of fire around each engine, turned like the spokes of a wheel. */
    private static final int SPOKES = 4;
    // Parts of the width of the nozzle, the shine of the width of the fire
    private static final float FIRE_WIDTH = 1.25F;
    private static final float CORE_WIDTH = 0.65F;
    private static final float FIRE_SHINE = 2.2F;
    private static final float FIRE_LENGTH = 5.0F;
    /** The white fire inside is shorter. */
    private static final float CORE_LENGTH = 0.55F;
    /** Less fire is not visible. */
    private static final float MIN_THRUST = 0.02F;

    private static final float FAINTEST_FIRE = 0.55F;

    // Blocks
    private static final float LAMP_SHINE = 0.9F;
    private static final float RING_SHINE = 0.8F;
    /** A little outside of the lamp. */
    private static final float LAMP_GAP = 0.14F;
    /** The light below the UFO, just above the ground when it stands. */
    private static final float POOL_HEIGHT = 0.07F;

    private static final float POOL_WIDTH = 6.0F;
    private static final float POOL_STRENGTH = 0.75F;

    static ShipLights of(ShipKind kind, ModelBaker baker) {
        LightQuads fire = new LightQuads(baker);
        // The white fire comes last, it lies over the coloured one
        for (Vector3fc engine : kind.engines()) addFire(fire, inModel(engine), kind.nozzle() * FIRE_WIDTH, 1.0F, 0);
        for (Vector3fc engine : kind.engines()) {
            addFire(fire, inModel(engine), kind.nozzle() * CORE_WIDTH, CORE_LENGTH, 1);
        }
        LightQuads shine = new LightQuads(baker);
        for (Vector3fc lamp : kind.lamps()) addShine(shine, lamp, LAMP_SHINE);
        if (!kind.ringLamps().isEmpty()) {
            shine.addCentered(
                    LightShape.GLOW,
                    inModel(new Vector3f(0.0F, POOL_HEIGHT, 0.0F)),
                    new Vector3f(POOL_WIDTH, 0.0F, 0.0F),
                    new Vector3f(0.0F, 0.0F, POOL_WIDTH),
                    1);
        }
        float nozzle = kind.engines().isEmpty()
                ? 0.0F
                : inModel(kind.engines().getFirst()).z();
        return new ShipLights(fire.build(), nozzle, kind.nozzle() * FIRE_LENGTH, kind.flame(), shine.build());
    }

    static ItemQuads ofRing(ShipKind kind, LightQuads shine) {
        for (Vector3fc lamp : kind.ringLamps()) addShine(shine, lamp, RING_SHINE);
        return shine.build();
    }

    /** From the ship (+Z front, +X left, Y above the ground) to an item model (+Z back, +X right). */
    static Vector3f inModel(Vector3fc place) {
        return new Vector3f(MIDDLE - place.x(), MIDDLE + place.y() - BlockShipRenderer.MODEL_LIFT, MIDDLE - place.z());
    }

    private static void addFire(LightQuads lights, Vector3fc engine, float width, float length, int tint) {
        for (int spoke = 0; spoke < SPOKES; spoke++) {
            Vector3f side = new Vector3f(1.0F, 0.0F, 0.0F).rotateZ((float) Math.PI * spoke / SPOKES);
            lights.add(LightShape.FLAME, engine, side.mul(width), new Vector3f(0.0F, 0.0F, length), tint);
        }
        float shine = width * FIRE_SHINE;
        Vector3fc side = new Vector3f(shine, 0.0F, 0.0F);
        lights.addCentered(LightShape.GLOW, engine, side, new Vector3f(0.0F, shine, 0.0F), tint);
    }

    /** One picture that looks away from the ship and one that looks up. */
    private static void addShine(LightQuads lights, Vector3fc lamp, float size) {
        Vector3f out = new Vector3f(lamp.x(), 0.0F, lamp.z());
        Vector3f up = new Vector3f(0.0F, size, 0.0F);
        Vector3f center = inModel(lamp);
        if (out.lengthSquared() > 0.0F) {
            out.normalize();
            center = inModel(new Vector3f(out).mul(LAMP_GAP).add(lamp));
            Vector3f side = new Vector3f(-out.z, 0.0F, out.x).mul(-size, 0.0F, -size);
            lights.addCentered(LightShape.GLOW, center, side, up, 0);
        }
        lights.addCentered(LightShape.GLOW, center, new Vector3f(size, 0.0F, 0.0F), new Vector3f(0.0F, 0.0F, size), 0);
    }

    void draw(ItemStackRenderState output, ShipMotion motion, float partialTicks) {
        float thrust = motion.thrust(partialTicks);
        if (!this.fire.isEmpty() && thrust > MIN_THRUST) {
            Matrix4f stretch = new Matrix4f()
                    .translate(0.0F, 0.0F, this.nozzle)
                    .scale(1.0F, 1.0F, thrust * this.length)
                    .translate(0.0F, 0.0F, -this.nozzle);
            float strength = FAINTEST_FIRE + thrust;
            LightQuads.draw(
                    output,
                    this.fire,
                    ItemTransform.NO_TRANSFORM,
                    stretch,
                    LightQuads.color(strength, this.flame),
                    LightQuads.color(strength, WHITE));
        }
        if (!this.shine.isEmpty()) {
            float glow = motion.glow(partialTicks);
            LightQuads.draw(
                    output,
                    this.shine,
                    ItemTransform.NO_TRANSFORM,
                    new Matrix4f(),
                    LightQuads.color(glow, LAMP),
                    LightQuads.color(glow * POOL_STRENGTH, GREEN));
        }
    }
}
