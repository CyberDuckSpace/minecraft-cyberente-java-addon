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

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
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
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.phys.Vec3;

/** Everything of the cars that Minecraft has to know: entities, items and the damage type. */
public final class CarContent {

    /**
     * The namespace of all car content, from when the car was a mod of its own. Never change it, or worlds lose their
     * cars.
     */
    private static final String NAMESPACE = "cyberente_addon";

    private static final String BATTLE_CAR_ID = "battle_car";
    private static final float CAR_WIDTH = 1.6F;
    // Seen in driving direction: +X is left, +Z is front. The first seat is the driver.
    private static final Vec3 DRIVER_SEAT = new Vec3(0.31, 0.65, -0.25);
    private static final Vec3 PASSENGER_SEAT = new Vec3(-0.31, 0.65, -0.25);

    public static final ResourceKey<DamageType> RAM_DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, id(BATTLE_CAR_ID));

    public static final EntityType<BattleCar> BATTLE_CAR = registerEntity();
    public static final Item BATTLE_CAR_ITEM = registerItem(
            BATTLE_CAR_ID,
            "item.cyberente_addon.battle_car.controls",
            properties -> new CarItem(BATTLE_CAR, properties));

    private static final Map<CarModel, EntityType<ColoredCar>> COLORED_CARS = new EnumMap<>(CarModel.class);
    private static final Map<CarModel, Item> COLORED_CAR_ITEMS = new EnumMap<>(CarModel.class);

    static {
        for (CarModel model : CarModel.values()) {
            EntityType<ColoredCar> type = registerEntity(model);
            COLORED_CARS.put(model, type);
            COLORED_CAR_ITEMS.put(
                    model,
                    registerItem(
                            model.id(),
                            "item.cyberente_addon.colored_car.controls",
                            properties -> new ColoredCarItem(
                                    type, properties.component(DataComponents.BASE_COLOR, CarModel.DEFAULT_COLOR))));
        }
    }

    /** Whether the server knows the items: without the mod it kicks a player who takes one. */
    private static volatile BooleanSupplier serverKnowsItems = () -> true;

    private CarContent() {}

    /** The creative inventory asks this when it is opened for the first time on a server. */
    public static void showItemsIf(BooleanSupplier known) {
        serverKnowsItems = known;
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(NAMESPACE, path);
    }

    public static EntityType<ColoredCar> entityOf(CarModel model) {
        return COLORED_CARS.get(model);
    }

    public static Item itemOf(CarModel model) {
        return COLORED_CAR_ITEMS.get(model);
    }

    public static ItemStack coloredItem(CarModel model, DyeColor color) {
        ItemStack item = new ItemStack(itemOf(model));
        item.set(DataComponents.BASE_COLOR, color);
        return item;
    }

    /** Loads this class, which registers entities and items, and adds the items to the creative menu. */
    public static void register() {
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT).register(output -> {
            if (serverKnowsItems.getAsBoolean()) output.accept(BATTLE_CAR_ITEM);
        });
        Registry.register(
                BuiltInRegistries.CREATIVE_MODE_TAB,
                id("cars"),
                FabricCreativeModeTab.builder()
                        .title(Component.translatable("itemGroup.cyberente_addon.cars"))
                        .icon(() -> coloredItem(CarModel.SPORTS, CarModel.DEFAULT_COLOR))
                        .displayItems((parameters, output) -> {
                            if (!serverKnowsItems.getAsBoolean()) return;
                            output.accept(BATTLE_CAR_ITEM);
                            for (CarModel model : CarModel.values()) {
                                CarModel.COLORS.forEach(color -> output.accept(coloredItem(model, color)));
                            }
                        })
                        .build());
    }

    private static EntityType<BattleCar> registerEntity() {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, id(BATTLE_CAR_ID));
        EntityType<BattleCar> type = EntityType.Builder.<BattleCar>of(BattleCar::new, MobCategory.MISC)
                .noLootTable()
                .sized(CAR_WIDTH, 1.8F)
                .passengerAttachments(DRIVER_SEAT, PASSENGER_SEAT)
                .fireImmune()
                .clientTrackingRange(10)
                .build(key);
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, type);
    }

    private static EntityType<ColoredCar> registerEntity(CarModel model) {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, id(model.id()));
        EntityType<ColoredCar> type = EntityType.Builder.<ColoredCar>of(
                        (entityType, level) -> new ColoredCar(model, entityType, level), MobCategory.MISC)
                .noLootTable()
                .sized(CAR_WIDTH, model.height())
                .passengerAttachments(model.seats().toArray(Vec3[]::new))
                .fireImmune()
                .clientTrackingRange(10)
                .build(key);
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, type);
    }

    private static Item registerItem(String id, String controlsKey, Function<Item.Properties, Item> factory) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id(id));
        Component controls = Component.translatable(controlsKey).withStyle(ChatFormatting.GRAY);
        Item.Properties properties = new Item.Properties()
                .stacksTo(1)
                .component(DataComponents.LORE, new ItemLore(List.of(controls)))
                .setId(key);
        return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(properties));
    }
}
