package de.rolandsw.schedulemc.client;
import de.rolandsw.schedulemc.util.EventHelper;

import de.rolandsw.schedulemc.ScheduleMC;
import de.rolandsw.schedulemc.secretdoors.SecretDoors;
import de.rolandsw.schedulemc.secretdoors.client.DoorFillerBlockEntityRenderer;
import de.rolandsw.schedulemc.secretdoors.client.ElevatorBlockEntityRenderer;
import de.rolandsw.schedulemc.secretdoors.client.HiddenSwitchBlockEntityRenderer;
import de.rolandsw.schedulemc.secretdoors.client.SecretDoorBlockEntityRenderer;
import de.rolandsw.schedulemc.mapview.MapViewConstants;
import de.rolandsw.schedulemc.mapview.integration.forge.ForgeEvents;
import de.rolandsw.schedulemc.mapview.integration.forge.ForgePacketBridge;
import de.rolandsw.schedulemc.economy.menu.EconomyMenuTypes;
import de.rolandsw.schedulemc.economy.screen.ATMScreen;
import de.rolandsw.schedulemc.tobacco.menu.ModMenuTypes;
import de.rolandsw.schedulemc.tobacco.screen.SmallPackagingTableScreen;
import de.rolandsw.schedulemc.tobacco.screen.MediumPackagingTableScreen;
import de.rolandsw.schedulemc.tobacco.screen.LargePackagingTableScreen;
import de.rolandsw.schedulemc.tobacco.screen.TobaccoNegotiationScreen;
import de.rolandsw.schedulemc.tobacco.screen.SmallDryingRackScreen;
import de.rolandsw.schedulemc.tobacco.screen.MediumDryingRackScreen;
import de.rolandsw.schedulemc.tobacco.screen.BigDryingRackScreen;
import de.rolandsw.schedulemc.tobacco.screen.SmallFermentationBarrelScreen;
import de.rolandsw.schedulemc.tobacco.screen.MediumFermentationBarrelScreen;
import de.rolandsw.schedulemc.tobacco.screen.BigFermentationBarrelScreen;
import de.rolandsw.schedulemc.warehouse.menu.WarehouseMenuTypes;
import de.rolandsw.schedulemc.warehouse.screen.WarehouseScreen;
import de.rolandsw.schedulemc.meth.menu.MethMenuTypes;
import de.rolandsw.schedulemc.meth.screen.ReductionKettleScreen;
import de.rolandsw.schedulemc.lsd.menu.LSDMenuTypes;
import de.rolandsw.schedulemc.lsd.screen.MicroDoserScreen;
import de.rolandsw.schedulemc.mdma.menu.MDMAMenuTypes;
import de.rolandsw.schedulemc.mdma.screen.PillPressScreen;
import de.rolandsw.schedulemc.cannabis.items.CannabisItems;
import de.rolandsw.schedulemc.cannabis.items.CannabisSeedItem;
import de.rolandsw.schedulemc.cannabis.menu.CannabisMenuTypes;
import de.rolandsw.schedulemc.cannabis.screen.TrimStationScreen;
import de.rolandsw.schedulemc.cannabis.screen.CuringJarScreen;
import de.rolandsw.schedulemc.cannabis.screen.HashPressScreen;
import de.rolandsw.schedulemc.cannabis.screen.OilExtractorScreen;
import de.rolandsw.schedulemc.coca.menu.CocaMenuTypes;
import de.rolandsw.schedulemc.coca.screen.ExtractionVatScreen;
import de.rolandsw.schedulemc.coca.screen.RefineryScreen;
import de.rolandsw.schedulemc.coca.screen.CrackCookerScreen;
import de.rolandsw.schedulemc.poppy.menu.PoppyMenuTypes;
import de.rolandsw.schedulemc.poppy.screen.ScoringMachineScreen;
import de.rolandsw.schedulemc.poppy.screen.OpiumPressScreen;
import de.rolandsw.schedulemc.poppy.screen.CookingStationScreen;
import de.rolandsw.schedulemc.poppy.screen.HeroinRefineryScreen;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import de.rolandsw.schedulemc.towing.menu.TowingMenuTypes;
import de.rolandsw.schedulemc.towing.screen.TowingInvoiceScreen;
import de.rolandsw.schedulemc.coffee.menu.CoffeeMenuTypes;
import de.rolandsw.schedulemc.coffee.screen.*;
import de.rolandsw.schedulemc.wine.menu.WineMenuTypes;
import de.rolandsw.schedulemc.wine.screen.*;
import de.rolandsw.schedulemc.cheese.menu.CheeseMenuTypes;
import de.rolandsw.schedulemc.cheese.screen.*;
import de.rolandsw.schedulemc.honey.menu.HoneyMenuTypes;
import de.rolandsw.schedulemc.honey.screen.*;
import de.rolandsw.schedulemc.chocolate.menu.ChocolateMenuTypes;
import de.rolandsw.schedulemc.chocolate.screen.*;
import de.rolandsw.schedulemc.beer.menu.BeerMenuTypes;
import de.rolandsw.schedulemc.beer.screen.*;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/**
 * CLIENT-SIDE Event Handler für Screen-Registrierung
 */
@Mod.EventBusSubscriber(modid = ScheduleMC.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientModEvents {

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        EventHelper.handleEvent(() -> {
            // Initialize LightMapmod
            ForgeEvents forgeEvents = new ForgeEvents();
            MapViewConstants.setEvents(forgeEvents);
            MapViewConstants.setPacketBridge(new ForgePacketBridge());
            forgeEvents.initEvents(MapViewConstants.getLightMapInstance());

            event.enqueueWork(() -> {
                // Initialize MapDataManager on the main thread (required for texture creation)
                forgeEvents.preInitClientPublic();
                forgeEvents.registerPacketsPublic();

                MenuScreens.register(EconomyMenuTypes.ATM_MENU.get(), ATMScreen::new);
                MenuScreens.register(ModMenuTypes.FEED_MACHINE_MENU.get(), de.rolandsw.schedulemc.production.machine.FeedMachineScreen::new);
                MenuScreens.register(ModMenuTypes.SMALL_PACKAGING_TABLE_MENU.get(), SmallPackagingTableScreen::new);
                MenuScreens.register(ModMenuTypes.MEDIUM_PACKAGING_TABLE_MENU.get(), MediumPackagingTableScreen::new);
                MenuScreens.register(ModMenuTypes.LARGE_PACKAGING_TABLE_MENU.get(), LargePackagingTableScreen::new);
                MenuScreens.register(ModMenuTypes.TOBACCO_NEGOTIATION_MENU.get(), TobaccoNegotiationScreen::new);
                MenuScreens.register(WarehouseMenuTypes.WAREHOUSE_MENU.get(), WarehouseScreen::new);
                MenuScreens.register(ModMenuTypes.SMALL_DRYING_RACK_MENU.get(), SmallDryingRackScreen::new);
                MenuScreens.register(ModMenuTypes.MEDIUM_DRYING_RACK_MENU.get(), MediumDryingRackScreen::new);
                MenuScreens.register(ModMenuTypes.BIG_DRYING_RACK_MENU.get(), BigDryingRackScreen::new);
                MenuScreens.register(ModMenuTypes.SMALL_FERMENTATION_BARREL_MENU.get(), SmallFermentationBarrelScreen::new);
                MenuScreens.register(ModMenuTypes.MEDIUM_FERMENTATION_BARREL_MENU.get(), MediumFermentationBarrelScreen::new);
                MenuScreens.register(ModMenuTypes.BIG_FERMENTATION_BARREL_MENU.get(), BigFermentationBarrelScreen::new);

                // Meth-System
                MenuScreens.register(MethMenuTypes.REDUCTION_KETTLE_MENU.get(), ReductionKettleScreen::new);

                // LSD-System
                MenuScreens.register(LSDMenuTypes.MICRO_DOSER_MENU.get(), MicroDoserScreen::new);

                // MDMA-System
                MenuScreens.register(MDMAMenuTypes.PILL_PRESS_MENU.get(), PillPressScreen::new);

                // Cannabis-System
                MenuScreens.register(CannabisMenuTypes.TRIM_STATION_MENU.get(), TrimStationScreen::new);
                MenuScreens.register(CannabisMenuTypes.CURING_JAR_MENU.get(),   CuringJarScreen::new);
                MenuScreens.register(CannabisMenuTypes.HASH_PRESS_MENU.get(),   HashPressScreen::new);
                MenuScreens.register(CannabisMenuTypes.OIL_EXTRACTOR_MENU.get(), OilExtractorScreen::new);

                // Coca-System
                MenuScreens.register(CocaMenuTypes.EXTRACTION_VAT_MENU.get(), ExtractionVatScreen::new);
                MenuScreens.register(CocaMenuTypes.REFINERY_MENU.get(), RefineryScreen::new);
                MenuScreens.register(CocaMenuTypes.CRACK_COOKER_MENU.get(), CrackCookerScreen::new);

                // Mohn-System
                MenuScreens.register(PoppyMenuTypes.SCORING_MACHINE_MENU.get(), ScoringMachineScreen::new);
                MenuScreens.register(PoppyMenuTypes.OPIUM_PRESS_MENU.get(), OpiumPressScreen::new);
                MenuScreens.register(PoppyMenuTypes.COOKING_STATION_MENU.get(), CookingStationScreen::new);
                MenuScreens.register(PoppyMenuTypes.HEROIN_REFINERY_MENU.get(), HeroinRefineryScreen::new);
                ItemProperties.register(CannabisItems.CANNABIS_SEED.get(),
                        new ResourceLocation(ScheduleMC.MOD_ID, "strain"),
                        (stack, level, entity, seed) -> CannabisSeedItem.getStrain(stack).ordinal());

                // Towing-System
                MenuScreens.register(TowingMenuTypes.TOWING_INVOICE.get(), TowingInvoiceScreen::new);

                // Coffee-System
                MenuScreens.register(CoffeeMenuTypes.WET_PROCESSING_STATION_MENU.get(), WetProcessingStationScreen::new);
                MenuScreens.register(CoffeeMenuTypes.SMALL_COFFEE_ROASTER_MENU.get(), SmallCoffeeRoasterScreen::new);
                MenuScreens.register(CoffeeMenuTypes.MEDIUM_COFFEE_ROASTER_MENU.get(), MediumCoffeeRoasterScreen::new);
                MenuScreens.register(CoffeeMenuTypes.LARGE_COFFEE_ROASTER_MENU.get(), LargeCoffeeRoasterScreen::new);
                MenuScreens.register(CoffeeMenuTypes.COFFEE_GRINDER_MENU.get(), CoffeeGrinderScreen::new);
                MenuScreens.register(CoffeeMenuTypes.COFFEE_PACKAGING_TABLE_MENU.get(), CoffeePackagingTableScreen::new);

                // Wine-System
                MenuScreens.register(WineMenuTypes.CRUSHING_STATION_MENU.get(), CrushingStationScreen::new);
                MenuScreens.register(WineMenuTypes.SMALL_WINE_PRESS_MENU.get(), SmallWinePressScreen::new);
                MenuScreens.register(WineMenuTypes.MEDIUM_WINE_PRESS_MENU.get(), MediumWinePressScreen::new);
                MenuScreens.register(WineMenuTypes.LARGE_WINE_PRESS_MENU.get(), LargeWinePressScreen::new);
                MenuScreens.register(WineMenuTypes.SMALL_FERMENTATION_TANK_MENU.get(), SmallFermentationTankScreen::new);
                MenuScreens.register(WineMenuTypes.MEDIUM_FERMENTATION_TANK_MENU.get(), MediumFermentationTankScreen::new);
                MenuScreens.register(WineMenuTypes.LARGE_FERMENTATION_TANK_MENU.get(), LargeFermentationTankScreen::new);
                MenuScreens.register(WineMenuTypes.SMALL_AGING_BARREL_MENU.get(), SmallAgingBarrelScreen::new);
                MenuScreens.register(WineMenuTypes.MEDIUM_AGING_BARREL_MENU.get(), MediumAgingBarrelScreen::new);
                MenuScreens.register(WineMenuTypes.LARGE_AGING_BARREL_MENU.get(), LargeAgingBarrelScreen::new);
                MenuScreens.register(WineMenuTypes.WINE_BOTTLING_STATION_MENU.get(), WineBottlingStationScreen::new);

                // Cheese-System
                MenuScreens.register(CheeseMenuTypes.PASTEURIZATION_STATION_MENU.get(), PasteurizationStationScreen::new);
                MenuScreens.register(CheeseMenuTypes.CURDLING_VAT_MENU.get(), CurdlingVatScreen::new);
                MenuScreens.register(CheeseMenuTypes.SMALL_CHEESE_PRESS_MENU.get(), SmallCheesePressScreen::new);
                MenuScreens.register(CheeseMenuTypes.MEDIUM_CHEESE_PRESS_MENU.get(), MediumCheesePressScreen::new);
                MenuScreens.register(CheeseMenuTypes.LARGE_CHEESE_PRESS_MENU.get(), LargeCheesePressScreen::new);
                MenuScreens.register(CheeseMenuTypes.SMALL_AGING_CAVE_MENU.get(), SmallAgingCaveScreen::new);
                MenuScreens.register(CheeseMenuTypes.MEDIUM_AGING_CAVE_MENU.get(), MediumAgingCaveScreen::new);
                MenuScreens.register(CheeseMenuTypes.LARGE_AGING_CAVE_MENU.get(), LargeAgingCaveScreen::new);
                MenuScreens.register(CheeseMenuTypes.PACKAGING_STATION_MENU.get(), PackagingStationScreen::new);

                // Honey-System
                MenuScreens.register(HoneyMenuTypes.BEEHIVE_MENU.get(), BeehiveScreen::new);
                MenuScreens.register(HoneyMenuTypes.ADVANCED_BEEHIVE_MENU.get(), AdvancedBeehiveScreen::new);
                MenuScreens.register(HoneyMenuTypes.APIARY_MENU.get(), ApiaryScreen::new);
                MenuScreens.register(HoneyMenuTypes.HONEY_EXTRACTOR_MENU.get(), HoneyExtractorScreen::new);
                MenuScreens.register(HoneyMenuTypes.CENTRIFUGAL_EXTRACTOR_MENU.get(), CentrifugalExtractorScreen::new);
                MenuScreens.register(HoneyMenuTypes.FILTERING_STATION_MENU.get(), FilteringStationScreen::new);
                MenuScreens.register(HoneyMenuTypes.SMALL_AGING_CHAMBER_MENU.get(), SmallAgingChamberScreen::new);
                MenuScreens.register(HoneyMenuTypes.MEDIUM_AGING_CHAMBER_MENU.get(), MediumAgingChamberScreen::new);
                MenuScreens.register(HoneyMenuTypes.LARGE_AGING_CHAMBER_MENU.get(), LargeAgingChamberScreen::new);
                MenuScreens.register(HoneyMenuTypes.PROCESSING_STATION_MENU.get(), ProcessingStationScreen::new);
                MenuScreens.register(HoneyMenuTypes.CREAMING_STATION_MENU.get(), CreamingStationScreen::new);
                MenuScreens.register(HoneyMenuTypes.BOTTLING_STATION_MENU.get(), de.rolandsw.schedulemc.honey.screen.BottlingStationScreen::new);

                // Chocolate-System
                MenuScreens.register(ChocolateMenuTypes.ROASTING_STATION_MENU.get(), RoastingStationScreen::new);
                MenuScreens.register(ChocolateMenuTypes.WINNOWING_MACHINE_MENU.get(), WinnowingMachineScreen::new);
                MenuScreens.register(ChocolateMenuTypes.GRINDING_MILL_MENU.get(), GrindingMillScreen::new);
                MenuScreens.register(ChocolateMenuTypes.PRESSING_STATION_MENU.get(), PressingStationScreen::new);
                MenuScreens.register(ChocolateMenuTypes.SMALL_CONCHING_MACHINE_MENU.get(), SmallConchingMachineScreen::new);
                MenuScreens.register(ChocolateMenuTypes.MEDIUM_CONCHING_MACHINE_MENU.get(), MediumConchingMachineScreen::new);
                MenuScreens.register(ChocolateMenuTypes.LARGE_CONCHING_MACHINE_MENU.get(), LargeConchingMachineScreen::new);
                MenuScreens.register(ChocolateMenuTypes.TEMPERING_STATION_MENU.get(), TemperingStationScreen::new);
                MenuScreens.register(ChocolateMenuTypes.SMALL_MOLDING_STATION_MENU.get(), SmallMoldingStationScreen::new);
                MenuScreens.register(ChocolateMenuTypes.MEDIUM_MOLDING_STATION_MENU.get(), MediumMoldingStationScreen::new);
                MenuScreens.register(ChocolateMenuTypes.LARGE_MOLDING_STATION_MENU.get(), LargeMoldingStationScreen::new);
                MenuScreens.register(ChocolateMenuTypes.ENROBING_MACHINE_MENU.get(), EnrobingMachineScreen::new);
                MenuScreens.register(ChocolateMenuTypes.COOLING_TUNNEL_MENU.get(), CoolingTunnelScreen::new);
                MenuScreens.register(ChocolateMenuTypes.WRAPPING_STATION_MENU.get(), WrappingStationScreen::new);

                // Beer-System
                MenuScreens.register(BeerMenuTypes.MALTING_STATION_MENU.get(), MaltingStationScreen::new);
                MenuScreens.register(BeerMenuTypes.MASH_TUN_MENU.get(), MashTunScreen::new);
                MenuScreens.register(BeerMenuTypes.SMALL_BREW_KETTLE_MENU.get(), SmallBrewKettleScreen::new);
                MenuScreens.register(BeerMenuTypes.MEDIUM_BREW_KETTLE_MENU.get(), MediumBrewKettleScreen::new);
                MenuScreens.register(BeerMenuTypes.LARGE_BREW_KETTLE_MENU.get(), LargeBrewKettleScreen::new);
                MenuScreens.register(BeerMenuTypes.SMALL_BEER_FERMENTATION_TANK_MENU.get(), SmallBeerFermentationTankScreen::new);
                MenuScreens.register(BeerMenuTypes.MEDIUM_BEER_FERMENTATION_TANK_MENU.get(), MediumBeerFermentationTankScreen::new);
                MenuScreens.register(BeerMenuTypes.LARGE_BEER_FERMENTATION_TANK_MENU.get(), LargeBeerFermentationTankScreen::new);
                MenuScreens.register(BeerMenuTypes.SMALL_CONDITIONING_TANK_MENU.get(), SmallConditioningTankScreen::new);
                MenuScreens.register(BeerMenuTypes.MEDIUM_CONDITIONING_TANK_MENU.get(), MediumConditioningTankScreen::new);
                MenuScreens.register(BeerMenuTypes.LARGE_CONDITIONING_TANK_MENU.get(), LargeConditioningTankScreen::new);
                MenuScreens.register(BeerMenuTypes.BOTTLING_STATION_MENU.get(), de.rolandsw.schedulemc.beer.screen.BottlingStationScreen::new);
            });
        }, "onClientSetup");
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(SecretDoors.SECRET_DOOR_BE.get(), SecretDoorBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(SecretDoors.DOOR_FILLER_BE.get(), DoorFillerBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(SecretDoors.ELEVATOR_BE.get(), ElevatorBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(SecretDoors.HIDDEN_SWITCH_BE.get(), HiddenSwitchBlockEntityRenderer::new);
    }
}
