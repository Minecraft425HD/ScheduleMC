package de.rolandsw.schedulemc.vehicle;

import de.rolandsw.schedulemc.util.EventHelper;
import de.rolandsw.schedulemc.vehicle.blocks.ModBlocks;
import de.rolandsw.schedulemc.vehicle.blocks.tileentity.TileEntityFuelStation;
import de.rolandsw.schedulemc.vehicle.blocks.tileentity.render.TileentitySpecialRendererFuelStation;
import de.rolandsw.schedulemc.vehicle.client.screen.FuelStationScreen;
import de.rolandsw.schedulemc.vehicle.client.screen.WorkshopScreen;
import de.rolandsw.schedulemc.vehicle.events.SoundEvents;
import de.rolandsw.schedulemc.vehicle.events.VehicleSessionHandler;
import de.rolandsw.schedulemc.vehicle.fluids.ModFluids;
import de.rolandsw.schedulemc.vehicle.items.ModItems;
import de.rolandsw.schedulemc.vehicle.network.VehicleNetwork;
import de.rolandsw.schedulemc.vehicle.sounds.ModSounds;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.glfw.GLFW;

/** Registriert alles rund um Fahrzeuge: Entities, Items, Blöcke, Flüssigkeit, Klänge, Menüs und Tasten. */
public class Main {

    public static final String MODID = "schedulemc";

    public static final Logger LOGGER = LogManager.getLogger(Main.MODID);

    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_REGISTER = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, Main.MODID);

    public static final RegistryObject<BlockEntityType<TileEntityFuelStation>> FUEL_STATION_TILE_ENTITY_TYPE = BLOCK_ENTITY_REGISTER.register("fuel_station", () ->
            BlockEntityType.Builder.of(TileEntityFuelStation::new, ModBlocks.FUEL_STATION.get()).build(null)
    );

    public static KeyMapping VEHICLE_GUI_KEY;
    public static KeyMapping START_KEY;
    public static KeyMapping HORN_KEY;

    public Main(IEventBus modEventBus) {
        modEventBus.addListener(this::commonSetup);
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
            modEventBus.addListener(Main.this::clientSetup);
            modEventBus.addListener(Main.this::onRegisterKeyBinds);
        });

        ModFluids.init(modEventBus);
        ModBlocks.init(modEventBus);
        ModItems.init(modEventBus);
        ModSounds.init(modEventBus);
        VehicleRegistry.register(modEventBus);
        VehicleMenus.register(modEventBus);
        BLOCK_ENTITY_REGISTER.register(modEventBus);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        EventHelper.handleEvent(() -> {
            MinecraftForge.EVENT_BUS.register(new VehicleSessionHandler());
            VehicleNetwork.register();
        }, "commonSetup");
    }

    @OnlyIn(Dist.CLIENT)
    private void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            BlockEntityRenderers.register(FUEL_STATION_TILE_ENTITY_TYPE.get(), TileentitySpecialRendererFuelStation::new);
            MenuScreens.register(VehicleMenus.FUEL_STATION.get(), FuelStationScreen::new);
            MenuScreens.register(VehicleMenus.WORKSHOP.get(), WorkshopScreen::new);
            MinecraftForge.EVENT_BUS.register(new SoundEvents());
            ItemBlockRenderTypes.setRenderLayer(ModFluids.DIESEL.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModFluids.DIESEL_FLOWING.get(), RenderType.translucent());
        });
    }

    @OnlyIn(Dist.CLIENT)
    private void onRegisterKeyBinds(RegisterKeyMappingsEvent event) {
        VEHICLE_GUI_KEY = new KeyMapping("key.vehicle_gui", GLFW.GLFW_KEY_I, "category.vehicle");
        START_KEY = new KeyMapping("key.vehicle_start", GLFW.GLFW_KEY_R, "category.vehicle");
        HORN_KEY = new KeyMapping("key.vehicle_horn", GLFW.GLFW_KEY_H, "category.vehicle");
        event.register(VEHICLE_GUI_KEY);
        event.register(START_KEY);
        event.register(HORN_KEY);
    }
}
