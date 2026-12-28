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

import de.datenente.cyberente.cars.CarContent;
import de.datenente.cyberente.client.displays.Displays;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

/**
 * The UFO and the spaceships of the CyberEnte server get fire and light. With the resource pack the server shows them as
 * item displays. Without it they are made of block displays: this recognises them by their boxes and draws the model of
 * the pack instead, which is also in the mod. A ship it does not know stays as it is.
 */
public final class ServerShips {

    /** On the display with the hull, and on the one with the underside. */
    private static final AttachmentType<ServerShip> SHIP = AttachmentRegistry.create(CarContent.id("server_ship"));

    private static final AttachmentType<RingMotion> RING = AttachmentRegistry.create(CarContent.id("ship_ring"));
    private static final AttachmentType<BlockLook> LOOK = AttachmentRegistry.create(CarContent.id("ship_block_look"));

    /** A ship has at least this many boxes. */
    private static final int MIN_BOXES = 10;
    /** The boxes are compared this often: a ship can get another colour. */
    private static final int CHECK_INTERVAL = 10;
    /** Until this age a ship is compared in every tick, so nobody sees it change. */
    private static final int NEW = 20;

    private final ShipKinds kinds;

    ServerShips(ShipKinds kinds) {
        this.kinds = kinds;
    }

    public static void register() {
        ServerShips ships = new ServerShips(ShipKinds.bundled());
        ShipModels models = new ShipModels(ships.kinds);
        ModelLoadingPlugin.register(plugin -> plugin.modifyItemModelAfterBake().register(models::replace));
        EntityRenderers.register(EntityTypes.BLOCK_DISPLAY, BlockShipRenderer::new);
        ClientTickEvents.END_LEVEL_TICK.register(ships::tick);
    }

    /** Whether an entity is a display with the hull of a ship. */
    public static boolean isShip(Entity entity) {
        return entity instanceof Display && entity.hasAttached(SHIP);
    }

    /** The ship whose hull this is, null for everything else (inventory, hand). */
    static @Nullable ServerShip shipOf(@Nullable ItemOwner owner, ItemDisplayContext context) {
        return context == ItemDisplayContext.FIXED && owner instanceof Entity hull ? hull.getAttached(SHIP) : null;
    }

    static @Nullable RingMotion ringOf(@Nullable ItemOwner owner, ItemDisplayContext context) {
        return context == ItemDisplayContext.FIXED && owner instanceof Entity ring ? ring.getAttached(RING) : null;
    }

    /** What to draw instead of a block display, null if it is not a part of a ship. */
    static @Nullable BlockLook lookOf(Display.BlockDisplay display) {
        return display.getAttached(LOOK);
    }

    private void tick(ClientLevel level) {
        for (Entity entity : level.entitiesForRendering()) {
            if (entity instanceof Display.ItemDisplay display) recognise(display);
            else if (entity.getPassengers().size() >= MIN_BOXES) recogniseBlocks(entity);
            if (entity instanceof Display display) move(display);
        }
    }

    private static void move(Display display) {
        ServerShip ship = display.getAttached(SHIP);
        if (ship != null) {
            Vec3 place = display.position();
            ship.motion().tick(place.x, place.y, place.z, Displays.yawOf(display), Displays.isDriven(display));
        }
        RingMotion ring = display.getAttached(RING);
        // The other way round than the yaw
        if (ring != null) ring.tick(-Displays.yawOf(display));
    }

    // region With the resource pack
    private void recognise(Display.ItemDisplay display) {
        Identifier model = Displays.itemModelOf(display);
        if (model == null || !model.getNamespace().equals(ShipKinds.NAMESPACE)) return;
        if (ShipKinds.isRing(model)) display.getAttachedOrCreate(RING, RingMotion::new);
        else this.kinds.ofModel(model).ifPresent(kind -> setKind(display, kind));
    }

    private static void setKind(Display display, ShipKind kind) {
        ServerShip ship = display.getAttached(SHIP);
        if (ship == null || ship.kind() != kind) display.setAttached(SHIP, new ServerShip(kind));
    }
    // endregion

    // region Without the resource pack
    private void recogniseBlocks(Entity seat) {
        if (seat.tickCount > NEW && seat.tickCount % CHECK_INTERVAL != 0) return;
        List<Display.BlockDisplay> displays = new ArrayList<>();
        List<ShipKind.Box> boxes = new ArrayList<>();
        for (Entity passenger : seat.getPassengers()) {
            if (!(passenger instanceof Display.BlockDisplay display)) continue;
            ShipKind.Box box = boxOf(display);
            // Its data comes in the next tick
            if (box == null) return;
            displays.add(display);
            boxes.add(box);
        }
        for (ShipKind kind : this.kinds.all()) {
            Optional<ShipKind.Shape> shape = kind.shapeOf(boxes);
            if (shape.isEmpty()) continue;
            dress(displays, boxes, kind, shape.get());
            return;
        }
        for (Display.BlockDisplay display : displays) undress(display);
    }

    private static ShipKind.@Nullable Box boxOf(Display.BlockDisplay display) {
        Display.BlockDisplay.BlockRenderState block = display.blockRenderState();
        if (block == null || display.renderState() == null) return null;
        Vector3fc size = display.renderState().transformation().get(1.0F).scale();
        String name =
                BuiltInRegistries.BLOCK.getKey(block.blockState().getBlock()).getPath();
        return new ShipKind.Box(name, size.x(), size.y(), size.z());
    }

    /** One box draws the hull, one the underside, the others nothing. */
    private static void dress(
            List<Display.BlockDisplay> displays, List<ShipKind.Box> boxes, ShipKind kind, ShipKind.Shape shape) {
        int painted = shape.paintedBox();
        for (int index = 0; index < displays.size(); index++) {
            Display.BlockDisplay display = displays.get(index);
            if (index == painted) {
                setLook(display, kind.lookOf(boxes.get(index).block()));
                setKind(display, kind);
            } else if (index == shape.hull()) {
                setLook(display, ShipKinds.RING);
                display.getAttachedOrCreate(RING, RingMotion::new);
            } else {
                display.setAttached(LOOK, BlockLook.NOTHING);
            }
        }
    }

    private static void setLook(Display.BlockDisplay display, String path) {
        Identifier model = Identifier.fromNamespaceAndPath(ShipKinds.NAMESPACE, path);
        BlockLook look = display.getAttached(LOOK);
        if (look != null && look.model() != null && model.equals(look.model().get(DataComponents.ITEM_MODEL))) return;
        ItemStack item = new ItemStack(Items.PAPER);
        item.set(DataComponents.ITEM_MODEL, model);
        display.setAttached(LOOK, new BlockLook(item));
    }

    private static void undress(Display.BlockDisplay display) {
        display.removeAttached(LOOK);
        display.removeAttached(SHIP);
        display.removeAttached(RING);
    }
    // endregion
}
