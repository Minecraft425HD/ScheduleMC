package de.rolandsw.schedulemc.vehicle;

import de.rolandsw.schedulemc.vehicle.menu.FuelStationMenu;
import de.rolandsw.schedulemc.vehicle.menu.VehicleMenu;
import de.rolandsw.schedulemc.vehicle.menu.WorkshopMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Menü-Typen der Fahrzeuge, Zapfsäule und Werkstatt. */
public final class VehicleMenus {
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, Main.MODID);

    public static final RegistryObject<MenuType<VehicleMenu>> VEHICLE = MENUS.register("vehicle",
            () -> IForgeMenuType.create(VehicleMenu::new));
    public static final RegistryObject<MenuType<FuelStationMenu>> FUEL_STATION = MENUS.register("fuel_station",
            () -> IForgeMenuType.create(FuelStationMenu::new));
    public static final RegistryObject<MenuType<WorkshopMenu>> WORKSHOP = MENUS.register("workshop",
            () -> IForgeMenuType.create(WorkshopMenu::new));

    private VehicleMenus() {}

    public static void register(IEventBus modEventBus) {
        MENUS.register(modEventBus);
    }
}
