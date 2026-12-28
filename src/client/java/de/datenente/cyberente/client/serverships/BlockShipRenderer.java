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

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.DisplayRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.BlockDisplayEntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.Display;
import net.minecraft.world.item.ItemDisplayContext;
import org.joml.Quaternionf;

/** Draws block displays like Minecraft, but for those of a ship what their {@link BlockLook} says. */
class BlockShipRenderer extends DisplayRenderer.BlockDisplayRenderer {

    /** The server puts the displays this high above the ground: on an invisible pig that is a little bigger. */
    static final float RIDE_HEIGHT = 0.86875F / 2.0F + 0.2F;
    /** The middle of an item model is this high above the ground in the model. */
    static final float MODEL_LIFT = 1.0F;

    private final ItemModelResolver models;

    BlockShipRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.models = context.getItemModelResolver();
    }

    /** A block display that may be a part of a ship. */
    private static class State extends BlockDisplayEntityRenderState {

        private final ItemStackRenderState ship = new ItemStackRenderState();
        private final Quaternionf rotation = new Quaternionf();
    }

    @Override
    public BlockDisplayEntityRenderState createRenderState() {
        return new State();
    }

    @Override
    public boolean shouldRender(
            Display.BlockDisplay display, Frustum frustum, double x, double y, double z, float partialTicks) {
        BlockLook look = ServerShips.lookOf(display);
        boolean isHidden = look != null && look.model() == null;
        return !isHidden && super.shouldRender(display, frustum, x, y, z, partialTicks);
    }

    @Override
    public void extractRenderState(
            Display.BlockDisplay display, BlockDisplayEntityRenderState state, float partialTicks) {
        super.extractRenderState(display, state, partialTicks);
        if (!(state instanceof State part)) return;
        BlockLook look = ServerShips.lookOf(display);
        if (look == null || look.model() == null || state.renderState == null) {
            part.ship.clear();
            return;
        }
        this.models.updateForNonLiving(part.ship, look.model(), ItemDisplayContext.FIXED, display);
        part.rotation
                .rotationY((float) Math.toRadians(-state.entityYRot))
                .mul(state.renderState
                        .transformation()
                        .get(state.interpolationProgress)
                        .leftRotation());
    }

    @Override
    public void submit(
            BlockDisplayEntityRenderState state,
            PoseStack poses,
            SubmitNodeCollector collector,
            CameraRenderState camera) {
        if (!(state instanceof State part) || part.ship.isEmpty()) {
            super.submit(state, poses, collector, camera);
            return;
        }
        poses.pushPose();
        poses.rotate(part.rotation);
        poses.translate(0.0F, MODEL_LIFT - RIDE_HEIGHT, 0.0F);
        // The front of an item model is on the other side, see the renderer of item displays
        poses.rotate(Axis.YP, (float) Math.PI);
        part.ship.submit(poses, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
        poses.popPose();
    }
}
