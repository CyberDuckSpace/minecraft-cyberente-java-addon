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

import java.util.List;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.phys.Vec3;

/** Everything of the cars that Minecraft has to know: entity, item and damage type. */
public final class CarContent {

    /**
     * The namespace of all car content, from when the car was a mod of its own. Never change it, or worlds lose their
     * cars.
     */
    private static final String NAMESPACE = "cyberente_addon";

    private static final String BATTLE_CAR_ID = "battle_car";
    // Seen in driving direction: +X is left, +Z is front. The first seat is the driver.
    private static final Vec3 DRIVER_SEAT = new Vec3(0.31, 0.65, -0.25);
    private static final Vec3 PASSENGER_SEAT = new Vec3(-0.31, 0.65, -0.25);

    public static final ResourceKey<DamageType> RAM_DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, id(BATTLE_CAR_ID));

    public static final EntityType<BattleCar> BATTLE_CAR = registerEntity();
    public static final Item BATTLE_CAR_ITEM = registerItem();

    private CarContent() {}

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(NAMESPACE, path);
    }

    /** Loads this class, which registers entity and item, and adds the item to the creative menu. */
    public static void register() {
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT)
                .register(output -> output.accept(BATTLE_CAR_ITEM));
    }

    private static EntityType<BattleCar> registerEntity() {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, id(BATTLE_CAR_ID));
        EntityType<BattleCar> type = EntityType.Builder.<BattleCar>of(BattleCar::new, MobCategory.MISC)
                .noLootTable()
                .sized(1.6F, 1.8F)
                .passengerAttachments(DRIVER_SEAT, PASSENGER_SEAT)
                .fireImmune()
                .clientTrackingRange(10)
                .build(key);
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, type);
    }

    private static Item registerItem() {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id(BATTLE_CAR_ID));
        Component controls = Component.translatable("item.cyberente_addon.battle_car.controls")
                .withStyle(ChatFormatting.GRAY);
        return Registry.register(
                BuiltInRegistries.ITEM,
                key,
                new BattleCarItem(new Item.Properties()
                        .stacksTo(1)
                        .component(DataComponents.LORE, new ItemLore(List.of(controls)))
                        .setId(key)));
    }
}
