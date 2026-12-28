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

import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelModifier;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.CompositeModel;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.RangeSelectItemModel;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

/**
 * The item model of a server car: with moving parts on a car in the world, as the resource pack made it everywhere else.
 *
 * @param moving the same model made of {@link MovingPart}s
 * @param exhausts where the pipes end, in blocks from the middle of the model, +Z is the front
 */
record ServerCarModel(ItemModel still, ItemModel moving, List<Vector3fc> exhausts) implements ItemModel {

    private static final Logger LOGGER = LogUtils.getLogger();

    @Override
    public void update(
            ItemStackRenderState output,
            ItemStack item,
            ItemModelResolver resolver,
            ItemDisplayContext context,
            @Nullable ClientLevel level,
            @Nullable ItemOwner owner,
            int seed) {
        ItemModel model = ServerCars.carOf(owner, context) == null ? this.still : this.moving;
        model.update(output, item, resolver, context, level, owner, seed);
    }

    /** Replaces the models of cars while Minecraft loads them; every problem leaves the model as it is. */
    static ItemModel replace(ItemModel model, ModelModifier.AfterBakeItem.Context context) {
        if (!CarNames.isCar(context.itemId())) return model;
        try {
            List<Vector3fc> exhausts = new ArrayList<>();
            return movable(context.sourceModel(), part -> exhausts.addAll(part.exhausts()))
                    .map(moving -> moving.bake(context.bakingContext(), context.transformation()))
                    .<ItemModel>map(moving -> new ServerCarModel(model, moving, List.copyOf(exhausts)))
                    .orElse(model);
        } catch (RuntimeException problem) {
            LOGGER.warn("The wheels of {} will not turn, it has no lights", context.itemId(), problem);
            return model;
        }
    }

    /** The same model made of moving parts; empty if there is something in it that this mod does not know. */
    private static Optional<ItemModel.Unbaked> movable(ItemModel.Unbaked model, Consumer<MovingPart> baked) {
        return switch (model) {
            case CuboidItemModelWrapper.Unbaked part
            when part.tints().isEmpty() -> Optional.of(new MovingPart.Unbaked(part, baked));
            case CompositeModel.Unbaked composite ->
                movable(composite.models(), baked)
                        .map(models -> new CompositeModel.Unbaked(models, composite.transformation()));
            case RangeSelectItemModel.Unbaked range -> movable(range, baked);
            default -> Optional.empty();
        };
    }

    private static Optional<List<ItemModel.Unbaked>> movable(
            List<ItemModel.Unbaked> models, Consumer<MovingPart> baked) {
        List<ItemModel.Unbaked> moving = new ArrayList<>();
        for (ItemModel.Unbaked model : models) {
            Optional<ItemModel.Unbaked> part = movable(model, baked);
            if (part.isEmpty()) return Optional.empty();
            moving.add(part.get());
        }
        return Optional.of(moving);
    }

    /** The mouth of the battle car: which model is shown depends on a number in the item. */
    private static Optional<ItemModel.Unbaked> movable(RangeSelectItemModel.Unbaked range, Consumer<MovingPart> baked) {
        List<ItemModel.Unbaked> models = new ArrayList<>();
        range.entries().forEach(entry -> models.add(entry.model()));
        range.fallback().ifPresent(models::add);
        return movable(models, baked).map(moving -> {
            List<RangeSelectItemModel.Entry> entries = new ArrayList<>();
            for (RangeSelectItemModel.Entry entry : range.entries()) {
                entries.add(new RangeSelectItemModel.Entry(entry.threshold(), moving.get(entries.size())));
            }
            Optional<ItemModel.Unbaked> fallback = range.fallback().map(model -> moving.getLast());
            return new RangeSelectItemModel.Unbaked(
                    range.transformation(), range.property(), range.scale(), entries, fallback);
        });
    }
}
