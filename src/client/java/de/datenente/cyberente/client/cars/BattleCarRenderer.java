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

import com.google.common.base.Suppliers;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.datenente.cyberente.cars.BattleCar;
import de.datenente.cyberente.cars.CarContent;
import de.datenente.cyberente.cars.StrikeAnimation;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import org.joml.Vector3f;

/**
 * Draws the car from item models: the body, the ram that moves forward with the two jaws, and four wheels.
 *
 * <p>Positions are pixels in these models: +X is right, -Z is front.
 */
public class BattleCarRenderer extends EntityRenderer<BattleCar, BattleCarRenderState> {

    // Item models may only be 3 blocks long, so they are made in half size.
    private static final float MODEL_SCALE = 2.0F;
    private static final float PIXELS_PER_BLOCK = 16.0F;
    private static final float MODEL_CENTER = 8.0F;
    private static final float RAM_REACH = 6.4F;
    private static final float UPPER_JAW_ANGLE = 40.0F;
    private static final float LOWER_JAW_ANGLE = -18.0F;
    private static final Vector3f BODY_PIVOT = position(8.0F, 4.0F, 8.0F);
    private static final Vector3f UPPER_JAW_PIVOT = position(8.0F, 5.2F, -5.0F);
    private static final Vector3f LOWER_JAW_PIVOT = position(8.0F, 1.8F, -5.0F);
    private static final List<Vector3f> FRONT_WHEELS = List.of(position(1.0F, 2.5F, 0.5F), position(15.0F, 2.5F, 0.5F));
    private static final List<Vector3f> BACK_WHEELS =
            List.of(position(1.0F, 2.5F, 16.5F), position(15.0F, 2.5F, 16.5F));
    // The model is longer than the hitbox.
    private static final double OVERHANG = 2.5;

    private final ItemModelResolver models;
    // Made for the first car: items do not exist yet when Minecraft creates the renderers.
    private final Supplier<ItemStack> body = Suppliers.memoize(() -> partOf("battle_car_body"));
    private final Supplier<ItemStack> ram = Suppliers.memoize(() -> partOf("battle_car_ram"));
    private final Supplier<ItemStack> upperJaw = Suppliers.memoize(() -> partOf("battle_car_jaw_upper"));
    private final Supplier<ItemStack> lowerJaw = Suppliers.memoize(() -> partOf("battle_car_jaw_lower"));
    private final Supplier<ItemStack> wheel = Suppliers.memoize(() -> partOf("battle_car_wheel"));

    public BattleCarRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.models = context.getItemModelResolver();
        this.shadowRadius = 1.0F;
    }

    /** From pixels in the model to blocks from its middle. */
    private static Vector3f position(float x, float y, float z) {
        return new Vector3f(x, y, z)
                .sub(MODEL_CENTER, MODEL_CENTER, MODEL_CENTER)
                .div(PIXELS_PER_BLOCK);
    }

    private static ItemStack partOf(String model) {
        ItemStack part = new ItemStack(CarContent.BATTLE_CAR_ITEM);
        part.set(DataComponents.ITEM_MODEL, CarContent.id(model));
        return part;
    }

    @Override
    public BattleCarRenderState createRenderState() {
        return new BattleCarRenderState();
    }

    @Override
    public void extractRenderState(BattleCar car, BattleCarRenderState state, float partialTicks) {
        super.extractRenderState(car, state, partialTicks);
        this.updatePart(state.body, this.body, car);
        this.updatePart(state.ram, this.ram, car);
        this.updatePart(state.upperJaw, this.upperJaw, car);
        this.updatePart(state.lowerJaw, this.lowerJaw, car);
        this.updatePart(state.wheel, this.wheel, car);
        state.yaw = car.getYRot(partialTicks);
        state.hurtTime = car.getHurtTime() - partialTicks;
        state.hurtDirection = car.getHurtDir();
        state.damage = Math.max(car.getDamage() - partialTicks, 0.0F);
        state.strikeTime = car.getStrikeTime(partialTicks);
        state.wheelRoll = car.getWheels().roll(partialTicks);
        state.steeringAngle = car.getWheels().steeringAngle(partialTicks);
    }

    private void updatePart(ItemStackRenderState part, Supplier<ItemStack> model, BattleCar car) {
        this.models.updateForNonLiving(part, model.get(), ItemDisplayContext.NONE, car);
    }

    @Override
    public void submit(
            BattleCarRenderState state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
        poses.pushPose();
        poses.mulPose(Axis.YP.rotationDegrees(180.0F - state.yaw));
        if (state.hurtTime > 0.0F) {
            float wobble = Mth.sin(state.hurtTime) * state.hurtTime * state.damage / 10.0F * state.hurtDirection;
            poses.mulPose(Axis.ZP.rotationDegrees(wobble));
        }
        // The middle of an item model is at 0/0/0, the wheels have to stand on the ground.
        poses.translate(0.0F, MODEL_SCALE / 2.0F, 0.0F);
        poses.scale(MODEL_SCALE, MODEL_SCALE, MODEL_SCALE);
        FRONT_WHEELS.forEach(wheel -> submitWheel(wheel, state.steeringAngle, state, poses, collector));
        BACK_WHEELS.forEach(wheel -> submitWheel(wheel, 0.0F, state, poses, collector));
        // The wheels stay on the ground while the rest of the car leans.
        rotateAround(BODY_PIVOT, StrikeAnimation.pitch(state.strikeTime), poses);
        submitPart(state.body, state, poses, collector);
        poses.translate(0.0F, 0.0F, -StrikeAnimation.reach(state.strikeTime) * RAM_REACH / PIXELS_PER_BLOCK);
        submitPart(state.ram, state, poses, collector);
        float mouth = StrikeAnimation.mouth(state.strikeTime);
        submitJaw(state.upperJaw, UPPER_JAW_PIVOT, mouth * UPPER_JAW_ANGLE, state, poses, collector);
        submitJaw(state.lowerJaw, LOWER_JAW_PIVOT, mouth * LOWER_JAW_ANGLE, state, poses, collector);
        poses.popPose();
        super.submit(state, poses, collector, camera);
    }

    private static void submitWheel(
            Vector3f position,
            float steeringAngle,
            BattleCarRenderState state,
            PoseStack poses,
            SubmitNodeCollector collector) {
        poses.pushPose();
        poses.translate(position.x, position.y, position.z);
        poses.mulPose(Axis.YP.rotationDegrees(steeringAngle));
        poses.mulPose(Axis.XP.rotationDegrees(-state.wheelRoll));
        submitPart(state.wheel, state, poses, collector);
        poses.popPose();
    }

    private static void submitJaw(
            ItemStackRenderState jaw,
            Vector3f pivot,
            float angle,
            BattleCarRenderState state,
            PoseStack poses,
            SubmitNodeCollector collector) {
        poses.pushPose();
        rotateAround(pivot, angle, poses);
        submitPart(jaw, state, poses, collector);
        poses.popPose();
    }

    /** Above 0 = the front goes up. */
    private static void rotateAround(Vector3f pivot, float degrees, PoseStack poses) {
        poses.translate(pivot.x, pivot.y, pivot.z);
        poses.mulPose(Axis.XP.rotationDegrees(degrees));
        poses.translate(-pivot.x, -pivot.y, -pivot.z);
    }

    private static void submitPart(
            ItemStackRenderState part, BattleCarRenderState state, PoseStack poses, SubmitNodeCollector collector) {
        part.submit(poses, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
    }

    @Override
    protected AABB getBoundingBoxForCulling(BattleCar car) {
        return super.getBoundingBoxForCulling(car).inflate(OVERHANG);
    }
}
