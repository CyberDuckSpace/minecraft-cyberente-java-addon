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

import com.mojang.math.Transformation;
import de.datenente.cyberente.client.displays.Displays;
import de.datenente.cyberente.client.lights.LightQuads;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.dispatch.BlockModelRotation;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.ModelRenderProperties;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.client.resources.model.sprite.TextureSlots;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.jspecify.annotations.Nullable;

/**
 * The underside of the UFO. It also turns while the UFO stands, and its lamps shine.
 *
 * @param still as the resource pack made it, for everything that is not a UFO in the world
 */
record RingModel(
        ItemModel still, ItemQuads quads, ItemQuads lamps, ModelRenderProperties properties, Matrix4fc transformation)
        implements ItemModel {

    private static final float MIDDLE = 0.5F;
    private static final float BRIGHTNESS = 0.7F;

    static RingModel bake(
            ItemModel still,
            CuboidItemModelWrapper.Unbaked source,
            ItemQuads lamps,
            ModelBaker baker,
            Matrix4fc transformation) {
        ResolvedModel model = baker.getModel(source.model());
        TextureSlots textures = model.getTopTextureSlots();
        return new RingModel(
                still,
                ItemQuads.split(model.bakeTopGeometry(textures, baker, BlockModelRotation.IDENTITY)
                        .getAll()),
                lamps,
                ModelRenderProperties.fromResolvedModel(baker, model, textures),
                Transformation.compose(transformation, source.transformation()));
    }

    @Override
    public void update(
            ItemStackRenderState output,
            ItemStack item,
            ItemModelResolver resolver,
            ItemDisplayContext context,
            @Nullable ClientLevel level,
            @Nullable ItemOwner owner,
            int seed) {
        RingMotion motion = ServerShips.ringOf(owner, context);
        if (motion == null || !(owner instanceof Entity display)) {
            this.still.update(output, item, resolver, context, level, owner, seed);
            return;
        }
        Matrix4f turn = new Matrix4f()
                .translate(MIDDLE, 0.0F, MIDDLE)
                .rotateY((float) Math.toRadians(motion.angle(Displays.partialTicks(display))))
                .translate(-MIDDLE, 0.0F, -MIDDLE);
        LightQuads.draw(
                output, this.lamps, ItemTransform.NO_TRANSFORM, turn, LightQuads.color(BRIGHTNESS, ShipLights.GREEN));
        ItemStackRenderState.LayerRenderState layer = output.newLayer();
        this.properties.applyToLayer(layer, context);
        layer.setLocalTransform(turn.mulLocal(this.transformation));
        layer.setQuads(this.quads);
    }
}
