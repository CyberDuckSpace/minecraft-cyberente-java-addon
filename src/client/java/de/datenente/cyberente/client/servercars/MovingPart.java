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
import de.datenente.cyberente.client.displays.Displays;
import de.datenente.cyberente.client.lights.LightQuads;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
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
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

/**
 * A model of the car whose wheels turn and whose body tilts, with lights. Models without wheels are all body, like the
 * mouth.
 */
record MovingPart(
        ItemQuads body,
        List<Wheel> wheels,
        Optional<SteeringWheel> steeringWheel,
        CarLamps lamps,
        List<Vector3fc> exhausts,
        ModelRenderProperties properties,
        Matrix4fc transformation)
        implements ItemModel {

    /** @param radius from the axle to the ground */
    record Wheel(ItemQuads quads, Vector3fc center, float radius, boolean isFront) {

        static Wheel of(CarParts.Wheel<BakedQuad> wheel) {
            return new Wheel(ItemQuads.split(wheel.faces()), wheel.center(), wheel.radius(), wheel.isFront());
        }
    }

    /** @param axis points to the driver */
    record SteeringWheel(ItemQuads quads, Vector3fc center, Vector3fc axis) {}

    /** The steering wheel turns this much further than the front wheels. */
    private static final float STEERING_RATIO = 4.0F;

    // The body tilts around the middle of the car at the height of the axles.
    private static final float PIVOT_XZ = 0.5F;
    private static final float PIVOT_Y = 0.125F;

    private static final float MIDDLE = 0.5F;

    @Override
    public void update(
            ItemStackRenderState output,
            ItemStack item,
            ItemModelResolver resolver,
            ItemDisplayContext context,
            @Nullable ClientLevel level,
            @Nullable ItemOwner owner,
            int seed) {
        ServerCar state = ServerCars.carOf(owner, context);
        if (state == null || !(owner instanceof Entity car)) return;
        CarMotion motion = state.motion();
        float partialTicks = Displays.partialTicks(car);
        output.ensureCapacity(2 + this.wheels.size());
        Matrix4fc tilt = tilt(motion, partialTicks).mulLocal(this.transformation);
        // Before the body: the windows would hide the lights behind them
        this.lamps.draw(output, this.properties.transforms().getTransform(context), tilt, state.lights(), partialTicks);
        addLayer(output, context, this.body, tilt);
        // Item models are drawn smaller than the car, the display makes them bigger.
        float scale = scaleOf(this.properties, context);
        for (Wheel wheel : this.wheels) {
            Matrix4f movement = wheel(wheel, scale, motion, partialTicks);
            addLayer(output, context, wheel.quads(), movement.mulLocal(this.transformation));
        }
        if (this.steeringWheel.isPresent()) {
            SteeringWheel wheel = this.steeringWheel.get();
            addLayer(output, context, wheel.quads(), steer(wheel, tilt, motion.steering(partialTicks)));
        }
    }

    private static float scaleOf(ModelRenderProperties properties, ItemDisplayContext context) {
        return properties.transforms().getTransform(context).scale().y();
    }

    private void addLayer(
            ItemStackRenderState output, ItemDisplayContext context, ItemQuads quads, Matrix4fc movement) {
        ItemStackRenderState.LayerRenderState layer = output.newLayer();
        this.properties.applyToLayer(layer, context);
        layer.setLocalTransform(movement);
        layer.setQuads(quads);
    }

    private static Matrix4f tilt(CarMotion motion, float partialTicks) {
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

    /** @param degrees of the front wheels, above 0 = left */
    private static Matrix4f steer(SteeringWheel wheel, Matrix4fc tilt, float degrees) {
        Vector3fc center = wheel.center();
        return new Matrix4f(tilt)
                .translate(center)
                .rotate((float) Math.toRadians(degrees * STEERING_RATIO), wheel.axis())
                .translate(-center.x(), -center.y(), -center.z());
    }

    /**
     * Bakes a model of the resource pack into a part that moves.
     *
     * @param baked gets the part
     */
    record Unbaked(CuboidItemModelWrapper.Unbaked source, Consumer<MovingPart> baked) implements ItemModel.Unbaked {

        @Override
        public ItemModel bake(ItemModel.BakingContext context, Matrix4fc transformation) {
            ModelBaker baker = context.blockModelBaker();
            ResolvedModel model = baker.getModel(this.source.model());
            TextureSlots textures = model.getTopTextureSlots();
            List<BakedQuad> quads = model.bakeTopGeometry(textures, baker, BlockModelRotation.IDENTITY)
                    .getAll();
            CarParts<BakedQuad> parts = CarParts.of(quads, MovingPart::corners, MovingPart::isTire);
            CarDetails<BakedQuad> details = CarDetails.of(parts.body(), MovingPart::corners, MovingPart::roleOf);
            ModelRenderProperties properties = ModelRenderProperties.fromResolvedModel(baker, model, textures);
            float scale = scaleOf(properties, ItemDisplayContext.FIXED);
            MovingPart part = new MovingPart(
                    ItemQuads.split(details.body()),
                    parts.wheels().stream().map(Wheel::of).toList(),
                    details.steeringWheel()
                            .map(wheel ->
                                    new SteeringWheel(ItemQuads.split(wheel.faces()), wheel.center(), wheel.axis())),
                    CarLamps.of(new LightQuads(baker), new LightQuads(baker), details, scale),
                    details.exhausts().stream()
                            .map(pipe -> inBlocks(pipe, scale))
                            .toList(),
                    properties,
                    Transformation.compose(transformation, this.source.transformation()));
            this.baked.accept(part);
            return part;
        }

        /** From the model to blocks from its middle, +Z is the front. */
        private static Vector3fc inBlocks(Vector3fc place, float scale) {
            return new Vector3f(MIDDLE).sub(place).mul(scale, -scale, scale);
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

    private static CarDetails.Role roleOf(BakedQuad quad) {
        return CarNames.roleOf(quad.materialInfo().sprite().contents().name());
    }
}
