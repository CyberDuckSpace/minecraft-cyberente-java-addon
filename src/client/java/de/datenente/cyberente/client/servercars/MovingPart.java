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

import com.mojang.math.Transformation;
import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.dispatch.BlockModelRotation;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.ModelRenderProperties;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.client.resources.model.sprite.TextureSlots;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

/** A model of the car whose wheels turn and whose body tilts. Models without wheels are all body, like the mouth. */
record MovingPart(ItemQuads body, List<Wheel> wheels, ModelRenderProperties properties, Matrix4fc transformation)
        implements ItemModel {

    /** @param radius from the axle to the ground */
    record Wheel(ItemQuads quads, Vector3fc center, float radius, boolean isFront) {

        static Wheel of(CarParts.Wheel<BakedQuad> wheel) {
            return new Wheel(ItemQuads.split(wheel.faces()), wheel.center(), wheel.radius(), wheel.isFront());
        }
    }

    // The body tilts around the middle of the car at the height of the axles.
    private static final float PIVOT_XZ = 0.5F;
    private static final float PIVOT_Y = 0.125F;

    @Override
    public void update(
            ItemStackRenderState output,
            ItemStack item,
            ItemModelResolver resolver,
            ItemDisplayContext context,
            @Nullable ClientLevel level,
            @Nullable ItemOwner owner,
            int seed) {
        CarMotion motion = ServerCars.motionOf(owner, context);
        if (motion == null || !(owner instanceof Entity car)) return;
        float partialTicks = ServerCars.partialTicks(car);
        output.ensureCapacity(1 + this.wheels.size());
        addLayer(output, context, this.body, body(motion, partialTicks));
        // Item models are drawn smaller than the car, the display makes them bigger.
        float scale = this.properties.transforms().getTransform(context).scale().y();
        for (Wheel wheel : this.wheels) {
            addLayer(output, context, wheel.quads(), wheel(wheel, scale, motion, partialTicks));
        }
    }

    private void addLayer(ItemStackRenderState output, ItemDisplayContext context, ItemQuads quads, Matrix4f movement) {
        ItemStackRenderState.LayerRenderState layer = output.newLayer();
        this.properties.applyToLayer(layer, context);
        layer.setLocalTransform(movement.mulLocal(this.transformation));
        layer.setQuads(quads);
    }

    private static Matrix4f body(CarMotion motion, float partialTicks) {
        return new Matrix4f()
                .translate(PIVOT_XZ, PIVOT_Y, PIVOT_XZ)
                .rotateX((float) Math.toRadians(motion.pitch(partialTicks)))
                .rotateZ((float) Math.toRadians(motion.lean(partialTicks)))
                .translate(-PIVOT_XZ, -PIVOT_Y, -PIVOT_XZ);
    }

    private static Matrix4f wheel(Wheel wheel, float scale, CarMotion motion, float partialTicks) {
        Vector3fc center = wheel.center();
        float steering = wheel.isFront() ? motion.steering(partialTicks) : 0.0F;
        return new Matrix4f()
                .translate(center)
                .rotateY((float) Math.toRadians(steering))
                .rotateX(-motion.wheelAngle(wheel.radius() * scale, partialTicks))
                .translate(-center.x(), -center.y(), -center.z());
    }

    /** Bakes a model of the resource pack into a part that moves. */
    record Unbaked(CuboidItemModelWrapper.Unbaked source) implements ItemModel.Unbaked {

        @Override
        public ItemModel bake(ItemModel.BakingContext context, Matrix4fc transformation) {
            ModelBaker baker = context.blockModelBaker();
            ResolvedModel model = baker.getModel(this.source.model());
            TextureSlots textures = model.getTopTextureSlots();
            List<BakedQuad> quads = model.bakeTopGeometry(textures, baker, BlockModelRotation.IDENTITY)
                    .getAll();
            CarParts<BakedQuad> parts = CarParts.of(quads, MovingPart::corners, MovingPart::isTire);
            return new MovingPart(
                    ItemQuads.split(parts.body()),
                    parts.wheels().stream().map(Wheel::of).toList(),
                    ModelRenderProperties.fromResolvedModel(baker, model, textures),
                    Transformation.compose(transformation, this.source.transformation()));
        }

        @Override
        public MapCodec<? extends ItemModel.Unbaked> type() {
            return this.source.type();
        }

        @Override
        public void resolveDependencies(Resolver resolver) {
            this.source.resolveDependencies(resolver);
        }
    }

    private static List<Vector3fc> corners(BakedQuad quad) {
        return List.of(quad.position0(), quad.position1(), quad.position2(), quad.position3());
    }

    private static boolean isTire(BakedQuad quad) {
        return CarNames.isTire(quad.materialInfo().sprite().contents().name());
    }
}
