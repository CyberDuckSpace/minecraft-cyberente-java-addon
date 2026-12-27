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
package de.datenente.cyberente.client.cars;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.datenente.cyberente.cars.CarContent;
import de.datenente.cyberente.cars.ColoredCar;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

/** Draws a car from the same item model that the server cars have, which also turns the wheels. */
public class ColoredCarRenderer extends EntityRenderer<ColoredCar, ColoredCarRenderState> {

    // The middle of an item model is at 0/0/0, the wheels have to stand on the ground.
    private static final float MODEL_LIFT = 1.0F;
    // The model is longer than the hitbox.
    private static final double OVERHANG = 1.5;

    private final ItemModelResolver models;

    public ColoredCarRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.models = context.getItemModelResolver();
        this.shadowRadius = 1.0F;
    }

    @Override
    public ColoredCarRenderState createRenderState() {
        return new ColoredCarRenderState();
    }

    @Override
    public void extractRenderState(ColoredCar car, ColoredCarRenderState state, float partialTicks) {
        super.extractRenderState(car, state, partialTicks);
        ItemStack look = CarContent.coloredItem(car.getModel(), car.getColor());
        look.set(DataComponents.ITEM_MODEL, car.getModel().look(car.getColor()));
        this.models.updateForNonLiving(state.car, look, ItemDisplayContext.FIXED, car);
        state.yaw = car.getYRot(partialTicks);
        state.wobble = Wobble.of(car, partialTicks);
    }

    @Override
    public void submit(
            ColoredCarRenderState state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
        poses.pushPose();
        poses.rotateDegrees(Axis.YP, 180.0F - state.yaw);
        poses.rotateDegrees(Axis.ZP, state.wobble);
        poses.translate(0.0F, MODEL_LIFT, 0.0F);
        state.car.submit(poses, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
        poses.popPose();
        super.submit(state, poses, collector, camera);
    }

    @Override
    protected AABB getBoundingBoxForCulling(ColoredCar car, float partialTicks) {
        return super.getBoundingBoxForCulling(car, partialTicks).inflate(OVERHANG);
    }
}
