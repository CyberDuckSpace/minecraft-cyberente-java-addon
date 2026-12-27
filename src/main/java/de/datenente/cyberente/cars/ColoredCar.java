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
package de.datenente.cyberente.cars;

import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** A car of a {@link CarModel}. A dye gives it another color, the item keeps it. */
public class ColoredCar extends Car {

    private static final EntityDataAccessor<DyeColor> COLOR =
            SynchedEntityData.defineId(ColoredCar.class, EntityDataSerializers.DYE_COLOR);
    private static final String COLOR_KEY = "color";

    private final CarModel model;

    public ColoredCar(CarModel model, EntityType<? extends ColoredCar> type, Level level) {
        super(type, level, model.seats().size(), model.maxSpeed());
        this.model = model;
    }

    public CarModel getModel() {
        return this.model;
    }

    // region Color

    public DyeColor getColor() {
        return this.entityData.get(COLOR);
    }

    /** @return false if there is no such car */
    public boolean setColor(DyeColor color) {
        if (!CarModel.COLORS.contains(color)) {
            return false;
        }
        this.entityData.set(COLOR, color);
        return true;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        ItemStack item = player.getItemInHand(hand);
        DyeColor color = item.get(DataComponents.DYE);
        if (color == null || color == this.getColor() || !CarModel.COLORS.contains(color)) {
            return super.interact(player, hand, location);
        }
        if (!this.level().isClientSide()) {
            this.setColor(color);
            item.consume(1, player);
            this.level().playSound(null, this.blockPosition(), SoundEvents.DYE_USE, SoundSource.PLAYERS, 1.0F, 1.0F);
        }
        return InteractionResult.SUCCESS;
    }

    // endregion

    // region Item

    @Override
    protected Item getDropItem() {
        return CarContent.itemOf(this.model);
    }

    @Override
    protected ItemStack asItem() {
        return CarContent.coloredItem(this.model, this.getColor());
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        this.applyImplicitComponentIfPresent(components, DataComponents.BASE_COLOR);
        super.applyImplicitComponents(components);
    }

    @Override
    protected <T> boolean applyImplicitComponent(DataComponentType<T> type, T value) {
        if (type == DataComponents.BASE_COLOR) {
            return this.setColor(castComponentValue(DataComponents.BASE_COLOR, value));
        }
        return super.applyImplicitComponent(type, value);
    }

    // endregion

    // region Data

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(COLOR, CarModel.DEFAULT_COLOR);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        input.read(COLOR_KEY, DyeColor.CODEC).ifPresent(this::setColor);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.store(COLOR_KEY, DyeColor.CODEC, this.getColor());
    }

    // endregion
}
