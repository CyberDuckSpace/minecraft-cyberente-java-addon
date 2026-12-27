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
package de.datenente.cyberente.test;

import de.datenente.cyberente.cars.CarContent;
import de.datenente.cyberente.cars.CarModel;
import de.datenente.cyberente.cars.ColoredCar;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Tests of the colored cars in a real world, on the server. */
public class ColoredCarGameTest {

    private static final Vec3 PLACE = new Vec3(4.0, 1.0, 4.0);

    @GameTest
    public void itemAndCarKeepTheColor(GameTestHelper helper) {
        ColoredCar car = car(helper, CarModel.VAN);
        ItemStack item = CarContent.coloredItem(CarModel.VAN, DyeColor.BLUE);
        EntityType.<ColoredCar>createDefaultStackConfig(helper.getLevel(), item, null)
                .apply(car);
        helper.assertValueEqual(car.getColor(), DyeColor.BLUE, "color from the item");
        car.hurtServer(helper.getLevel(), helper.getLevel().damageSources().generic(), 100.0F);
        ItemStack drop = helper.getEntities(EntityTypes.ITEM).stream()
                .map(ItemEntity::getItem)
                .findFirst()
                .orElse(ItemStack.EMPTY);
        helper.assertTrue(drop.is(CarContent.itemOf(CarModel.VAN)), "the van drops itself");
        helper.assertValueEqual(drop.get(DataComponents.BASE_COLOR), DyeColor.BLUE, "color of the drop");
        helper.succeed();
    }

    @GameTest
    public void dyePaintsTheCar(GameTestHelper helper) {
        ColoredCar car = car(helper, CarModel.ROVER);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DYE.pink(), 2));
        car.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
        helper.assertValueEqual(car.getColor(), DyeColor.PINK, "color");
        helper.assertTrue(!player.isPassenger(), "painting is not getting in");
        car.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
        helper.assertTrue(player.isPassenger(), "the same color again gets in");
        helper.succeed();
    }

    @GameTest
    public void everyCarHasItsSeats(GameTestHelper helper) {
        for (CarModel model : CarModel.values()) {
            ColoredCar car = car(helper, model);
            for (int seat = 0; seat < model.seats().size(); seat++) {
                helper.assertTrue(helper.makeMockServerPlayerInLevel().startRiding(car), "a seat in " + model);
            }
            helper.assertTrue(!helper.makeMockServerPlayerInLevel().startRiding(car), model + " is full");
            car.discard();
        }
        helper.succeed();
    }

    @GameTest
    public void everyCarHasARecipe(GameTestHelper helper) {
        for (CarModel model : CarModel.values()) {
            helper.assertTrue(
                    helper.getLevel()
                            .getServer()
                            .getRecipeManager()
                            .byKey(ResourceKey.create(Registries.RECIPE, CarContent.id(model.id())))
                            .isPresent(),
                    "a recipe for " + model);
        }
        helper.succeed();
    }

    private static ColoredCar car(GameTestHelper helper, CarModel model) {
        for (int x = 0; x < 8; x++) {
            for (int z = 0; z < 8; z++) {
                helper.setBlock(x, 0, z, Blocks.STONE);
            }
        }
        return helper.spawn(CarContent.entityOf(model), PLACE);
    }
}
