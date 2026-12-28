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
package de.datenente.cyberente.client.lights;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Direction;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * Builds lights out of flat pictures while the models load. They shine in the dark, hide nothing behind them and can be
 * seen from both sides. A whole group is one layer of an item, its colour and strength are chosen when it is drawn.
 */
public final class LightQuads {

    private static final int MAX_LIGHT = 15;

    private final ModelBaker baker;
    private final List<BakedQuad> quads = new ArrayList<>();

    public LightQuads(ModelBaker baker) {
        this.baker = baker;
    }

    /**
     * Adds one picture.
     *
     * @param start the middle of its upper edge
     * @param side from its left to its right edge
     * @param along from its upper to its lower edge
     * @param tint which of the colours in {@link #draw} it gets
     */
    public LightQuads add(LightShape shape, Vector3fc start, Vector3fc side, Vector3fc along, int tint) {
        Material.Baked material = this.baker.materials().get(new Material(shape.texture()), shape::name);
        TextureAtlasSprite sprite = material.sprite();
        RenderType type = RenderTypes.eyes(sprite.atlasLocation());
        BakedQuad.MaterialInfo info = new BakedQuad.MaterialInfo(
                sprite, ChunkSectionLayer.TRANSLUCENT, type, type, type, tint, null, MAX_LIGHT);
        Vector3fc upperLeft = new Vector3f(side).mul(-0.5F).add(start);
        Vector3fc upperRight = new Vector3f(side).mul(0.5F).add(start);
        Vector3fc lowerLeft = new Vector3f(upperLeft).add(along);
        Vector3fc lowerRight = new Vector3f(upperRight).add(along);
        long upperLeftUv = UVPair.pack(sprite.getU(0.0F), sprite.getV(0.0F));
        long upperRightUv = UVPair.pack(sprite.getU(1.0F), sprite.getV(0.0F));
        long lowerLeftUv = UVPair.pack(sprite.getU(0.0F), sprite.getV(1.0F));
        long lowerRightUv = UVPair.pack(sprite.getU(1.0F), sprite.getV(1.0F));
        this.quads.add(new BakedQuad(
                upperLeft,
                lowerLeft,
                lowerRight,
                upperRight,
                upperLeftUv,
                lowerLeftUv,
                lowerRightUv,
                upperRightUv,
                Direction.UP,
                info));
        this.quads.add(new BakedQuad(
                upperRight,
                lowerRight,
                lowerLeft,
                upperLeft,
                upperRightUv,
                lowerRightUv,
                lowerLeftUv,
                upperLeftUv,
                Direction.UP,
                info));
        return this;
    }

    /** Adds one picture around its middle. */
    public LightQuads addCentered(LightShape shape, Vector3fc middle, Vector3fc side, Vector3fc along, int tint) {
        return add(shape, new Vector3f(along).mul(-0.5F).add(middle), side, along, tint);
    }

    public ItemQuads build() {
        List<BakedQuad> all = List.copyOf(this.quads);
        return new ItemQuads(all, List.of(), all);
    }

    /** Draws a group of lights as one more layer of an item. */
    public static void draw(
            ItemStackRenderState output, ItemQuads lights, ItemTransform transform, Matrix4fc movement, int... colors) {
        ItemStackRenderState.LayerRenderState layer = output.newLayer();
        layer.setItemTransform(transform);
        layer.setLocalTransform(movement);
        for (int color : colors) layer.tintLayers().add(color);
        layer.setQuads(lights);
    }

    /**
     * @param strength 0 = off, 1 = as bright as the picture
     * @param rgb the colour without alpha
     */
    public static int color(float strength, int rgb) {
        return Math.round(Math.clamp(strength, 0.0F, 1.0F) * 255.0F) << 24 | rgb & 0xFFFFFF;
    }
}
