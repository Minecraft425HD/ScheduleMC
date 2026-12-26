package de.rolandsw.schedulemc.vehicle.items;

import de.rolandsw.schedulemc.vehicle.Main;
import de.rolandsw.schedulemc.vehicle.TireType;
import de.rolandsw.schedulemc.vehicle.blocks.ModBlocks;
import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {

    private static final DeferredRegister<Item> ITEM_REGISTER = DeferredRegister.create(ForgeRegistries.ITEMS, Main.MODID);

    // Player-facing items (remain in item system)
    public static final RegistryObject<ItemDieselCanister> DIESEL_CANISTER = ITEM_REGISTER.register("full_diesel_can", () -> new ItemDieselCanister());
    public static final RegistryObject<ItemRepairKit> REPAIR_KIT = ITEM_REGISTER.register("maintenance_kit", () -> new ItemRepairKit());
    public static final RegistryObject<ItemKey> KEY = ITEM_REGISTER.register("key", () -> new ItemKey());
    public static final RegistryObject<ItemBattery> BATTERY = ITEM_REGISTER.register("starter_battery", () -> new ItemBattery());

    public static final RegistryObject<VehicleSpawnTool> VEHICLE_SPAWN_TOOL = ITEM_REGISTER.register("spawn_tool", () -> new VehicleSpawnTool());

    // Tire items (remain as physical items, shown in creative tab)
    public static final RegistryObject<TireItem> STANDARD_TIRE = ITEM_REGISTER.register("standard_tire", () -> new TireItem(TireType.STANDARD));
    public static final RegistryObject<TireItem> SPORT_TIRE = ITEM_REGISTER.register("sport_tire", () -> new TireItem(TireType.SPORT));
    public static final RegistryObject<TireItem> PREMIUM_TIRE = ITEM_REGISTER.register("premium_tire", () -> new TireItem(TireType.PREMIUM));
    public static final RegistryObject<TireItem> OFFROAD_TIRE = ITEM_REGISTER.register("offroad_tire", () -> new TireItem(TireType.OFFROAD));
    public static final RegistryObject<TireItem> ALLTERRAIN_TIRE = ITEM_REGISTER.register("allterrain_tire", () -> new TireItem(TireType.ALLTERRAIN));
    public static final RegistryObject<TireItem> HEAVY_DUTY_TIRE = ITEM_REGISTER.register("heavyduty_tire", () -> new TireItem(TireType.HEAVYDUTY));
    public static final RegistryObject<TireItem> WINTER_TIRE = ITEM_REGISTER.register("winter_tire", () -> new TireItem(TireType.WINTER));
    public static final RegistryObject<TireItem> ALLSEASON_TIRE = ITEM_REGISTER.register("allseason_tire", () -> new TireItem(TireType.ALLSEASON));
    public static final RegistryObject<TireItem> OFFROAD_WINTER_TIRE = ITEM_REGISTER.register("offroad_winter_tire", () -> new TireItem(TireType.OFFROAD_WINTER));

    public static final RegistryObject<ItemCarJack> WAGON_JACK = ITEM_REGISTER.register("wagon_jack", ItemCarJack::new);

    public static final RegistryObject<Item> FUEL_STATION = ITEM_REGISTER.register("fuel_station", () -> ModBlocks.FUEL_STATION.get().toItem());
    public static final RegistryObject<Item> PAINT_SHOP = ITEM_REGISTER.register("paint_shop", () -> ModBlocks.PAINT_SHOP.get().toItem());
    public static final RegistryObject<Item> LICENSE_PLATE = ITEM_REGISTER.register("license_plate", () -> new ItemLicensePlate());
    public static final RegistryObject<Item> WORKSHOP = ITEM_REGISTER.register("workshop", () -> ModBlocks.WORKSHOP.get().toItem());

    public static Item tire(TireType type) {
        return switch (type) {
            case STANDARD -> STANDARD_TIRE.get();
            case SPORT -> SPORT_TIRE.get();
            case PREMIUM -> PREMIUM_TIRE.get();
            case WINTER -> WINTER_TIRE.get();
            case OFFROAD -> OFFROAD_TIRE.get();
            case ALLTERRAIN -> ALLTERRAIN_TIRE.get();
            case HEAVYDUTY -> HEAVY_DUTY_TIRE.get();
            case ALLSEASON -> ALLSEASON_TIRE.get();
            case OFFROAD_WINTER -> OFFROAD_WINTER_TIRE.get();
        };
    }

    public static void init(IEventBus modEventBus) {
        ITEM_REGISTER.register(modEventBus);
    }

}
