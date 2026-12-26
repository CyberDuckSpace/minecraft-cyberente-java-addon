/*
 * MIT License
 *
 * Copyright (c) 2025 KeksGauner, CyberEnte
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
package de.datenente.cyberente.addon.client.cars;

import com.google.common.base.Suppliers;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.datenente.cyberente.addon.CyberEnteAddon;
import de.datenente.cyberente.addon.cars.BattleCar;
import de.datenente.cyberente.addon.cars.CarContent;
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

/** Draws the car from two item models: the body, and the ram that moves forward. */
public class BattleCarRenderer extends EntityRenderer<BattleCar, BattleCarRenderState> {

    // Item models may only be 3 blocks long, so they are made in half size.
    private static final float MODEL_SCALE = 2.0F;
    private static final float RAM_REACH = 0.6F;
    // The model is longer than the hitbox.
    private static final double OVERHANG = 1.5;

    private final ItemModelResolver models;
    // Made for the first car: items do not exist yet when Minecraft creates the renderers.
    private final Supplier<ItemStack> body = Suppliers.memoize(() -> partOf("battle_car_body"));
    private final Supplier<ItemStack> ram = Suppliers.memoize(() -> partOf("battle_car_ram"));

    public BattleCarRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.models = context.getItemModelResolver();
        this.shadowRadius = 1.0F;
    }

    private static ItemStack partOf(String model) {
        ItemStack part = new ItemStack(CarContent.BATTLE_CAR_ITEM);
        part.set(DataComponents.ITEM_MODEL, CyberEnteAddon.id(model));
        return part;
    }

    @Override
    public BattleCarRenderState createRenderState() {
        return new BattleCarRenderState();
    }

    @Override
    public void extractRenderState(BattleCar car, BattleCarRenderState state, float partialTicks) {
        super.extractRenderState(car, state, partialTicks);
        this.models.updateForNonLiving(state.body, this.body.get(), ItemDisplayContext.NONE, car);
        this.models.updateForNonLiving(state.ram, this.ram.get(), ItemDisplayContext.NONE, car);
        state.yaw = car.getYRot(partialTicks);
        state.hurtTime = car.getHurtTime() - partialTicks;
        state.hurtDirection = car.getHurtDir();
        state.damage = Math.max(car.getDamage() - partialTicks, 0.0F);
        state.ramExtension = car.getRamExtension(partialTicks);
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
        submitPart(state.body, state, poses, collector);
        poses.translate(0.0F, 0.0F, -state.ramExtension * RAM_REACH / MODEL_SCALE);
        submitPart(state.ram, state, poses, collector);
        poses.popPose();
        super.submit(state, poses, collector, camera);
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
