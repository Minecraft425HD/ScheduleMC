package de.rolandsw.schedulemc.tobacco.menu;

import de.rolandsw.schedulemc.ScheduleMC;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registrierung aller Menu Types
 */
public class ModMenuTypes {

    public static final DeferredRegister<MenuType<?>> MENUS =
        DeferredRegister.create(ForgeRegistries.MENU_TYPES, ScheduleMC.MOD_ID);

    public static final RegistryObject<MenuType<TobaccoNegotiationMenu>> TOBACCO_NEGOTIATION_MENU =
        MENUS.register("tobacco_negotiation_menu", () ->
            IForgeMenuType.create(TobaccoNegotiationMenu::new));

    public static final RegistryObject<MenuType<SmallPackagingTableMenu>> SMALL_PACKAGING_TABLE_MENU =
        MENUS.register("small_packaging_table_menu", () ->
            IForgeMenuType.create(SmallPackagingTableMenu::new));

    public static final RegistryObject<MenuType<MediumPackagingTableMenu>> MEDIUM_PACKAGING_TABLE_MENU =
        MENUS.register("medium_packaging_table_menu", () ->
            IForgeMenuType.create(MediumPackagingTableMenu::new));

    public static final RegistryObject<MenuType<LargePackagingTableMenu>> LARGE_PACKAGING_TABLE_MENU =
        MENUS.register("large_packaging_table_menu", () ->
            IForgeMenuType.create(LargePackagingTableMenu::new));

    public static final RegistryObject<MenuType<SmallDryingRackMenu>> SMALL_DRYING_RACK_MENU =
        MENUS.register("small_drying_rack_menu", () ->
            IForgeMenuType.create(SmallDryingRackMenu::new));

    public static final RegistryObject<MenuType<MediumDryingRackMenu>> MEDIUM_DRYING_RACK_MENU =
        MENUS.register("medium_drying_rack_menu", () ->
            IForgeMenuType.create(MediumDryingRackMenu::new));

    public static final RegistryObject<MenuType<BigDryingRackMenu>> BIG_DRYING_RACK_MENU =
        MENUS.register("big_drying_rack_menu", () ->
            IForgeMenuType.create(BigDryingRackMenu::new));

    public static final RegistryObject<MenuType<SmallFermentationBarrelMenu>> SMALL_FERMENTATION_BARREL_MENU =
        MENUS.register("small_fermentation_barrel_menu", () ->
            IForgeMenuType.create(SmallFermentationBarrelMenu::new));

    public static final RegistryObject<MenuType<MediumFermentationBarrelMenu>> MEDIUM_FERMENTATION_BARREL_MENU =
        MENUS.register("medium_fermentation_barrel_menu", () ->
            IForgeMenuType.create(MediumFermentationBarrelMenu::new));
    public static final RegistryObject<MenuType<de.rolandsw.schedulemc.production.machine.FeedMachineMenu>> FEED_MACHINE_MENU =
        MENUS.register("feed_machine_menu", () ->
            IForgeMenuType.create(de.rolandsw.schedulemc.production.machine.FeedMachineMenu::new));


    public static final RegistryObject<MenuType<BigFermentationBarrelMenu>> BIG_FERMENTATION_BARREL_MENU =
        MENUS.register("big_fermentation_barrel_menu", () ->
            IForgeMenuType.create(BigFermentationBarrelMenu::new));
}
