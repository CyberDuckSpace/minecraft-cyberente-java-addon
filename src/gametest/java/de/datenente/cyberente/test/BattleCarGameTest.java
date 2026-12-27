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

import de.datenente.cyberente.cars.BattleCar;
import de.datenente.cyberente.cars.CarContent;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Tests of the car in a real world, on the server. */
public class BattleCarGameTest {

    private static final Input SPACE = new Input(false, false, false, false, true, false, false);
    private static final Vec3 START = new Vec3(4.0, 1.0, 1.0);
    private static final Vec3 IN_FRONT = new Vec3(4.0, 1.0, 4.0);

    @GameTest
    public void strikeHurtsAndPushesMobs(GameTestHelper helper) {
        ServerPlayer driver = driver(helper);
        Mob cow = mob(helper, EntityTypes.COW);
        double start = cow.getZ();
        driver.setLastClientInput(SPACE);
        helper.runAfterDelay(2, () -> helper.assertTrue(cow.isAlive(), "the mouth opens before it bites"));
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(cow.getHealth() <= 0.0F, "10 damage kill a cow");
            helper.assertTrue(cow.getLastHurtByPlayer() == driver, "the driver gets the kill");
            helper.assertTrue(cow.getZ() > start, "the cow flies forward");
            helper.succeed();
        });
    }

    @GameTest
    public void strikeNeedsTimeToReload(GameTestHelper helper) {
        ServerPlayer driver = driver(helper);
        Mob golem = mob(helper, EntityTypes.IRON_GOLEM);
        driver.setLastClientInput(SPACE);
        helper.runAfterDelay(15, () -> {
            helper.assertValueEqual(golem.getHealth(), golem.getMaxHealth() - 10.0F, "health after one strike");
            helper.succeed();
        });
    }

    @GameTest
    public void drivingIntoMobsHurtsThem(GameTestHelper helper) {
        BattleCar car = (BattleCar) driver(helper).getVehicle();
        Mob golem = mob(helper, EntityTypes.IRON_GOLEM);
        helper.onEachTick(() -> {
            if (car.getZ() < golem.getZ()) {
                car.setPos(car.position().add(0.0, 0.0, 0.5));
            }
        });
        helper.succeedWhen(() -> helper.assertTrue(golem.getHealth() < golem.getMaxHealth(), "the golem is hurt"));
    }

    @GameTest
    public void parkedCarIsHarmless(GameTestHelper helper) {
        driver(helper);
        Mob cow = mob(helper, EntityTypes.COW);
        helper.runAfterDelay(20, () -> {
            helper.assertValueEqual(cow.getHealth(), cow.getMaxHealth(), "health");
            helper.succeed();
        });
    }

    @GameTest
    public void petsAndVillagersAreSafe(GameTestHelper helper) {
        ServerPlayer driver = driver(helper);
        Wolf wolf = (Wolf) mob(helper, EntityTypes.WOLF);
        wolf.tame(driver);
        Mob villager = mob(helper, EntityTypes.VILLAGER);
        driver.setLastClientInput(SPACE);
        helper.runAfterDelay(10, () -> {
            helper.assertValueEqual(wolf.getHealth(), wolf.getMaxHealth(), "health of the wolf");
            helper.assertValueEqual(villager.getHealth(), villager.getMaxHealth(), "health of the villager");
            helper.succeed();
        });
    }

    @GameTest
    public void brokenCarDropsItself(GameTestHelper helper) {
        BattleCar car = car(helper);
        car.hurtServer(helper.getLevel(), helper.getLevel().damageSources().generic(), 100.0F);
        helper.assertTrue(car.isRemoved(), "the car is gone");
        helper.assertItemEntityPresent(CarContent.BATTLE_CAR_ITEM);
        helper.succeed();
    }

    @GameTest
    public void driverCannotDamageTheCar(GameTestHelper helper) {
        ServerPlayer driver = driver(helper);
        BattleCar car = (BattleCar) driver.getVehicle();
        car.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(driver), 100.0F);
        helper.assertTrue(car.isAlive(), "the car is still there");
        helper.succeed();
    }

    private static void floor(GameTestHelper helper) {
        for (int x = 0; x < 8; x++) {
            for (int z = 0; z < 8; z++) {
                helper.setBlock(x, 0, z, Blocks.STONE);
            }
        }
    }

    private static BattleCar car(GameTestHelper helper) {
        floor(helper);
        return helper.spawn(CarContent.BATTLE_CAR, START);
    }

    private static ServerPlayer driver(GameTestHelper helper) {
        BattleCar car = car(helper);
        ServerPlayer driver = helper.makeMockServerPlayerInLevel();
        helper.assertTrue(driver.startRiding(car), "the player gets in");
        return driver;
    }

    private static Mob mob(GameTestHelper helper, EntityType<? extends Mob> type) {
        return helper.spawnWithNoFreeWill(type, IN_FRONT);
    }
}
