package de.rolandsw.schedulemc.vehicle;

import de.rolandsw.schedulemc.vehicle.entity.VehicleEntity;
import de.rolandsw.schedulemc.vehicle.items.VehicleItem;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Ein Entity-Typ und ein Item je Fahrzeug. */
public final class VehicleRegistry {
    /** Höchstbestand je Fahrzeugmodell beim Händler und im Lager. */
    public static final int MAX_STOCK = 20;

    private static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, Main.MODID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, Main.MODID);

    private static final Map<VehicleType, RegistryObject<EntityType<VehicleEntity>>> ENTITIES = new EnumMap<>(VehicleType.class);
    private static final Map<VehicleType, RegistryObject<Item>> VEHICLE_ITEMS = new EnumMap<>(VehicleType.class);

    static {
        for (VehicleType type : VehicleType.values()) {
            ENTITIES.put(type, ENTITY_TYPES.register(type.id, () -> EntityType.Builder
                    .<VehicleEntity>of((entityType, level) -> new VehicleEntity(entityType, level, type), MobCategory.MISC)
                    .sized(Math.min(type.dimensions.width(), 2.4F) * 0.7F, type.dimensions.height())
                    .clientTrackingRange(10)
                    .updateInterval(2)
                    .build(type.id)));
            VEHICLE_ITEMS.put(type, ITEMS.register(type.id, () -> new VehicleItem(type, new Item.Properties().stacksTo(1))));
        }
    }

    private VehicleRegistry() {}

    public static void register(IEventBus modEventBus) {
        ENTITY_TYPES.register(modEventBus);
        ITEMS.register(modEventBus);
    }

    public static EntityType<VehicleEntity> entity(VehicleType type) {
        return ENTITIES.get(type).get();
    }

    public static Item item(VehicleType type) {
        return VEHICLE_ITEMS.get(type).get();
    }

    public static List<Item> items() {
        return VEHICLE_ITEMS.values().stream().map(RegistryObject::get).toList();
    }
}
