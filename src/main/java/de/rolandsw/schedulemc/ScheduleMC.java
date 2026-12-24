package de.rolandsw.schedulemc;

import com.mojang.logging.LogUtils;
import de.rolandsw.schedulemc.util.EventHelper;
import de.rolandsw.schedulemc.util.ModConstants;
import de.rolandsw.schedulemc.util.ThreadPoolManager;
import de.rolandsw.schedulemc.commands.*;
import de.rolandsw.schedulemc.economy.commands.HospitalCommand;
import de.rolandsw.schedulemc.util.HealthCheckManager;
import de.rolandsw.schedulemc.economy.commands.StateCommand;
import de.rolandsw.schedulemc.npc.commands.NPCCommand;
import de.rolandsw.schedulemc.warehouse.commands.WarehouseCommand;
import de.rolandsw.schedulemc.economy.PlayerJoinHandler;
import de.rolandsw.schedulemc.events.BlockProtectionHandler;
import de.rolandsw.schedulemc.events.InventoryRestrictionHandler;
import de.rolandsw.schedulemc.npc.events.NPCStealingHandler;
import de.rolandsw.schedulemc.tobacco.events.TobaccoBottleHandler;
import de.rolandsw.schedulemc.economy.events.CashSlotRestrictionHandler;
import de.rolandsw.schedulemc.economy.network.EconomyNetworkHandler;
import de.rolandsw.schedulemc.economy.EconomyManager;
import de.rolandsw.schedulemc.tobacco.network.ModNetworking;
import de.rolandsw.schedulemc.economy.WalletManager;
import de.rolandsw.schedulemc.economy.TransactionHistory;
import de.rolandsw.schedulemc.economy.InterestManager;
import de.rolandsw.schedulemc.economy.LoanManager;
import de.rolandsw.schedulemc.economy.CreditScoreManager;
import de.rolandsw.schedulemc.economy.CreditLoanManager;
import de.rolandsw.schedulemc.economy.TaxManager;
import de.rolandsw.schedulemc.economy.SavingsAccountManager;
import de.rolandsw.schedulemc.economy.OverdraftManager;
import de.rolandsw.schedulemc.economy.RecurringPaymentManager;
import de.rolandsw.schedulemc.client.network.SmartphoneNetworkHandler;
import de.rolandsw.schedulemc.messaging.MessageManager;
import de.rolandsw.schedulemc.messaging.network.MessageNetworkHandler;
import de.rolandsw.schedulemc.player.PlayerTracker;
import de.rolandsw.schedulemc.achievement.network.AchievementNetworkHandler;
import de.rolandsw.schedulemc.achievement.AchievementManager;
import de.rolandsw.schedulemc.economy.events.RespawnHandler;
import de.rolandsw.schedulemc.region.PlotManager;
import de.rolandsw.schedulemc.managers.*;
import de.rolandsw.schedulemc.config.ModConfigHandler;
import de.rolandsw.schedulemc.util.IncrementalSaveManager;
import de.rolandsw.schedulemc.items.ModItems;
import de.rolandsw.schedulemc.items.PlotSelectionTool;
import de.rolandsw.schedulemc.tobacco.items.TobaccoItems;
import de.rolandsw.schedulemc.tobacco.business.BusinessMetricsUpdateHandler;
import de.rolandsw.schedulemc.tobacco.blocks.TobaccoBlocks;
import de.rolandsw.schedulemc.tobacco.blockentity.TobaccoBlockEntities;
import de.rolandsw.schedulemc.coca.items.CocaItems;
import de.rolandsw.schedulemc.coca.blocks.CocaBlocks;
import de.rolandsw.schedulemc.coca.blockentity.CocaBlockEntities;
import de.rolandsw.schedulemc.coca.menu.CocaMenuTypes;
import de.rolandsw.schedulemc.poppy.items.PoppyItems;
import de.rolandsw.schedulemc.poppy.blocks.PoppyBlocks;
import de.rolandsw.schedulemc.poppy.blockentity.PoppyBlockEntities;
import de.rolandsw.schedulemc.poppy.menu.PoppyMenuTypes;
import de.rolandsw.schedulemc.mushroom.items.MushroomItems;
import de.rolandsw.schedulemc.mushroom.blocks.MushroomBlocks;
import de.rolandsw.schedulemc.mushroom.blockentity.MushroomBlockEntities;
import de.rolandsw.schedulemc.meth.items.MethItems;
import de.rolandsw.schedulemc.meth.blocks.MethBlocks;
import de.rolandsw.schedulemc.meth.blockentity.MethBlockEntities;
import de.rolandsw.schedulemc.meth.menu.MethMenuTypes;
import de.rolandsw.schedulemc.lsd.items.LSDItems;
import de.rolandsw.schedulemc.lsd.blocks.LSDBlocks;
import de.rolandsw.schedulemc.lsd.blockentity.LSDBlockEntities;
import de.rolandsw.schedulemc.lsd.menu.LSDMenuTypes;
import de.rolandsw.schedulemc.mdma.items.MDMAItems;
import de.rolandsw.schedulemc.mdma.blocks.MDMABlocks;
import de.rolandsw.schedulemc.mdma.blockentity.MDMABlockEntities;
import de.rolandsw.schedulemc.mdma.menu.MDMAMenuTypes;
import de.rolandsw.schedulemc.cannabis.items.CannabisItems;
import de.rolandsw.schedulemc.cannabis.blocks.CannabisBlocks;
import de.rolandsw.schedulemc.cannabis.blockentity.CannabisBlockEntities;
import de.rolandsw.schedulemc.cannabis.menu.CannabisMenuTypes;
import de.rolandsw.schedulemc.coffee.items.CoffeeItems;
import de.rolandsw.schedulemc.coffee.blocks.CoffeeBlocks;
import de.rolandsw.schedulemc.coffee.blockentity.CoffeeBlockEntities;
import de.rolandsw.schedulemc.coffee.menu.CoffeeMenuTypes;
import de.rolandsw.schedulemc.coffee.network.CoffeeNetworking;
import de.rolandsw.schedulemc.wine.items.WineItems;
import de.rolandsw.schedulemc.wine.blocks.WineBlocks;
import de.rolandsw.schedulemc.wine.blockentity.WineBlockEntities;
import de.rolandsw.schedulemc.wine.menu.WineMenuTypes;
import de.rolandsw.schedulemc.wine.network.WineNetworking;
import de.rolandsw.schedulemc.cheese.items.CheeseItems;
import de.rolandsw.schedulemc.cheese.blocks.CheeseBlocks;
import de.rolandsw.schedulemc.cheese.blockentity.CheeseBlockEntities;
import de.rolandsw.schedulemc.cheese.menu.CheeseMenuTypes;
import de.rolandsw.schedulemc.cheese.network.CheeseNetworking;
import de.rolandsw.schedulemc.honey.items.HoneyItems;
import de.rolandsw.schedulemc.honey.blocks.HoneyBlocks;
import de.rolandsw.schedulemc.honey.blockentity.HoneyBlockEntities;
import de.rolandsw.schedulemc.honey.menu.HoneyMenuTypes;
import de.rolandsw.schedulemc.honey.network.HoneyNetworking;
import de.rolandsw.schedulemc.chocolate.items.ChocolateItems;
import de.rolandsw.schedulemc.chocolate.blocks.ChocolateBlocks;
import de.rolandsw.schedulemc.chocolate.blockentity.ChocolateBlockEntities;
import de.rolandsw.schedulemc.chocolate.menu.ChocolateMenuTypes;
import de.rolandsw.schedulemc.chocolate.network.ChocolateNetworking;
import de.rolandsw.schedulemc.beer.items.BeerItems;
import de.rolandsw.schedulemc.beer.blocks.BeerBlocks;
import de.rolandsw.schedulemc.beer.blockentity.BeerBlockEntities;
import de.rolandsw.schedulemc.beer.menu.BeerMenuTypes;
import de.rolandsw.schedulemc.beer.network.BeerNetworking;
import de.rolandsw.schedulemc.tobacco.menu.ModMenuTypes;
import de.rolandsw.schedulemc.tobacco.entity.ModEntities;
import de.rolandsw.schedulemc.economy.blocks.EconomyBlocks;
import de.rolandsw.schedulemc.economy.menu.EconomyMenuTypes;
import de.rolandsw.schedulemc.warehouse.WarehouseBlocks;
import de.rolandsw.schedulemc.warehouse.WarehouseManager;
import de.rolandsw.schedulemc.warehouse.menu.WarehouseMenuTypes;
import de.rolandsw.schedulemc.warehouse.network.WarehouseNetworkHandler;
import de.rolandsw.schedulemc.economy.StateAccount;
import de.rolandsw.schedulemc.economy.ShopAccountManager;
import de.rolandsw.schedulemc.npc.entity.NPCEntities;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.npc.items.NPCItems;
import de.rolandsw.schedulemc.npc.menu.NPCMenuTypes;
import de.rolandsw.schedulemc.npc.network.NPCNetworkHandler;
import de.rolandsw.schedulemc.vehicle.Main;
import de.rolandsw.schedulemc.utility.UtilityRegistry;
import de.rolandsw.schedulemc.utility.PlotUtilityManager;
import de.rolandsw.schedulemc.utility.UtilityEventHandler;
import de.rolandsw.schedulemc.utility.commands.UtilityCommand;
import de.rolandsw.schedulemc.lock.items.LockItems;
import de.rolandsw.schedulemc.lock.DoorLockHandler;
import de.rolandsw.schedulemc.lock.LockCommand;
import de.rolandsw.schedulemc.lock.LockManager;
import de.rolandsw.schedulemc.weapon.item.WeaponItems;
import de.rolandsw.schedulemc.weapon.entity.WeaponEntities;
import de.rolandsw.schedulemc.weapon.sound.WeaponSounds;
import de.rolandsw.schedulemc.weapon.particle.WeaponParticles;
import de.rolandsw.schedulemc.weapon.config.WeaponConfig;
import de.rolandsw.schedulemc.weapon.network.WeaponPackets;
import de.rolandsw.schedulemc.weapon.handler.WeaponServerEventHandler;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(ScheduleMC.MOD_ID)
@SuppressWarnings("PMD.UnusedPrivateMethod")
public class ScheduleMC {

    public static final String MOD_ID = "schedulemc";
    public static final Logger LOGGER = LogUtils.getLogger();
    private int tickCounter = 0; // Für periodische Saves der noch nicht migrierten Manager
    private int economyTickCounter = 0; // Für periodische Wirtschafts-Updates
    private int gangSyncTickCounter = 0; // Für periodische Gang-Sync
    private long lastDayTime = -1; // Für Tageswechsel-Erkennung

    // Incremental Save Manager - Optimized Data Persistence
    private IncrementalSaveManager saveManager;

    // Vehicle Mod integration
    private static volatile Main vehicleMod;

    public ScheduleMC() {
        this(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public ScheduleMC(IEventBus modEventBus) {
        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(this::onEntityAttributeCreation);
        modEventBus.addListener(this::onConfigReload);

        // Register client-side packet handlers only on client
        net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT, () -> () -> {
            modEventBus.addListener(this::clientSetup);
        });

        // Initialize Vehicle Mod
        vehicleMod = new Main(modEventBus);  // NOPMD

        ModItems.ITEMS.register(modEventBus);
        TobaccoItems.ITEMS.register(modEventBus);
        TobaccoBlocks.BLOCKS.register(modEventBus);
        TobaccoBlocks.ITEMS.register(modEventBus);

        // Koka-System registrieren
        CocaItems.ITEMS.register(modEventBus);
        CocaBlocks.BLOCKS.register(modEventBus);
        CocaBlocks.ITEMS.register(modEventBus);
        CocaBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        CocaMenuTypes.MENUS.register(modEventBus);

        // Mohn-System registrieren
        PoppyItems.ITEMS.register(modEventBus);
        PoppyBlocks.BLOCKS.register(modEventBus);
        PoppyBlocks.ITEMS.register(modEventBus);
        PoppyBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        PoppyMenuTypes.MENUS.register(modEventBus);

        // Pilz-System registrieren
        MushroomItems.ITEMS.register(modEventBus);
        MushroomBlocks.BLOCKS.register(modEventBus);
        MushroomBlocks.ITEMS.register(modEventBus);
        MushroomBlockEntities.BLOCK_ENTITIES.register(modEventBus);

        // Meth-System registrieren
        MethItems.ITEMS.register(modEventBus);
        MethBlocks.BLOCKS.register(modEventBus);
        MethBlocks.ITEMS.register(modEventBus);
        MethBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        MethMenuTypes.MENUS.register(modEventBus);

        // LSD-System registrieren
        LSDItems.ITEMS.register(modEventBus);
        LSDBlocks.BLOCKS.register(modEventBus);
        LSDBlocks.ITEMS.register(modEventBus);
        LSDBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        LSDMenuTypes.MENUS.register(modEventBus);

        // MDMA-System registrieren
        MDMAItems.ITEMS.register(modEventBus);
        MDMABlocks.BLOCKS.register(modEventBus);
        MDMABlocks.ITEMS.register(modEventBus);
        MDMABlockEntities.BLOCK_ENTITIES.register(modEventBus);
        MDMAMenuTypes.MENUS.register(modEventBus);

        // Cannabis-System registrieren
        CannabisItems.ITEMS.register(modEventBus);
        CannabisBlocks.BLOCKS.register(modEventBus);
        CannabisBlocks.ITEMS.register(modEventBus);
        CannabisBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        CannabisMenuTypes.MENUS.register(modEventBus);

        // Coffee-System registrieren
        CoffeeItems.ITEMS.register(modEventBus);
        CoffeeBlocks.BLOCKS.register(modEventBus);
        CoffeeBlocks.ITEMS.register(modEventBus);
        CoffeeBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        CoffeeMenuTypes.MENUS.register(modEventBus);

        // Wine-System registrieren
        WineItems.ITEMS.register(modEventBus);
        WineBlocks.BLOCKS.register(modEventBus);
        WineBlocks.ITEMS.register(modEventBus);
        WineBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        WineMenuTypes.MENUS.register(modEventBus);

        // Cheese-System registrieren
        CheeseItems.ITEMS.register(modEventBus);
        CheeseBlocks.BLOCKS.register(modEventBus);
        CheeseBlocks.ITEMS.register(modEventBus);
        CheeseBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        CheeseMenuTypes.MENUS.register(modEventBus);

        // Honey-System registrieren
        HoneyItems.ITEMS.register(modEventBus);
        HoneyBlocks.BLOCKS.register(modEventBus);
        HoneyBlocks.ITEMS.register(modEventBus);
        HoneyBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        HoneyMenuTypes.MENUS.register(modEventBus);

        // Chocolate-System registrieren
        ChocolateItems.ITEMS.register(modEventBus);
        ChocolateBlocks.BLOCKS.register(modEventBus);
        ChocolateBlocks.ITEMS.register(modEventBus);
        ChocolateBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        ChocolateMenuTypes.MENUS.register(modEventBus);

        // Beer-System registrieren
        BeerItems.ITEMS.register(modEventBus);
        BeerBlocks.BLOCKS.register(modEventBus);
        BeerBlocks.ITEMS.register(modEventBus);
        BeerBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        BeerMenuTypes.MENUS.register(modEventBus);

        EconomyBlocks.BLOCKS.register(modEventBus);
        EconomyBlocks.ITEMS.register(modEventBus);
        de.rolandsw.schedulemc.region.blocks.PlotBlocks.BLOCKS.register(modEventBus);
        de.rolandsw.schedulemc.region.blocks.PlotBlocks.ITEMS.register(modEventBus);
        TobaccoBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        EconomyBlocks.BLOCK_ENTITIES.register(modEventBus);
        WarehouseBlocks.BLOCKS.register(modEventBus);
        WarehouseBlocks.ITEMS.register(modEventBus);
        WarehouseBlocks.BLOCK_ENTITIES.register(modEventBus);
        ModMenuTypes.MENUS.register(modEventBus);
        EconomyMenuTypes.MENUS.register(modEventBus);
        WarehouseMenuTypes.MENUS.register(modEventBus);
        ModEntities.ENTITIES.register(modEventBus);
        NPCItems.ITEMS.register(modEventBus);
        NPCEntities.ENTITIES.register(modEventBus);
        NPCMenuTypes.MENUS.register(modEventBus);

        // Lock-System registrieren
        LockItems.ITEMS.register(modEventBus);
        de.rolandsw.schedulemc.towing.menu.TowingMenuTypes.MENUS.register(modEventBus);

        // Geheime Türen System registrieren
        de.rolandsw.schedulemc.secretdoors.SecretDoors.BLOCKS.register(modEventBus);
        de.rolandsw.schedulemc.secretdoors.SecretDoors.ITEMS.register(modEventBus);
        de.rolandsw.schedulemc.secretdoors.SecretDoors.BLOCK_ENTITIES.register(modEventBus);

        // Ventilator-System registrieren (Multiblock-Booster für Trocknungsgestelle)
        de.rolandsw.schedulemc.fan.blocks.FanBlocks.BLOCKS.register(modEventBus);
        de.rolandsw.schedulemc.fan.blocks.FanBlocks.ITEMS.register(modEventBus);

        // Waffen-System registrieren
        WeaponItems.ITEMS.register(modEventBus);
        WeaponEntities.ENTITIES.register(modEventBus);
        WeaponSounds.SOUNDS.register(modEventBus);
        WeaponParticles.PARTICLES.register(modEventBus);

        ModCreativeTabs.CREATIVE_MODE_TABS.register(modEventBus);

        ModLoadingContext context = ModLoadingContext.get();
        // Gameplay config is per world: <world>/serverconfig/schedulemc-server.toml (template: defaultconfigs/)
        context.registerConfig(ModConfig.Type.SERVER, ModConfigHandler.SPEC, "schedulemc-server.toml");
        context.registerConfig(ModConfig.Type.CLIENT, ModConfigHandler.CLIENT_SPEC);
        context.registerConfig(ModConfig.Type.SERVER, WeaponConfig.SPEC, "schedulemc-weapons.toml");

        // Register config screen (client-side only)
        net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT, () -> () -> {
            context.registerExtensionPoint(
                net.minecraftforge.client.ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new net.minecraftforge.client.ConfigScreenHandler.ConfigScreenFactory(
                    (minecraft, screen) -> new de.rolandsw.schedulemc.client.gui.ConfigScreen(screen)
                )
            );
        });

        MinecraftForge.EVENT_BUS.register(this);
        MinecraftForge.EVENT_BUS.register(new BlockProtectionHandler());
        MinecraftForge.EVENT_BUS.register(new PlayerJoinHandler());
        MinecraftForge.EVENT_BUS.register(new de.rolandsw.schedulemc.events.PlayerDisconnectHandler());
        MinecraftForge.EVENT_BUS.register(new TobaccoBottleHandler());
        MinecraftForge.EVENT_BUS.register(new CashSlotRestrictionHandler());
        MinecraftForge.EVENT_BUS.register(new InventoryRestrictionHandler());
        MinecraftForge.EVENT_BUS.register(new NPCStealingHandler());
        MinecraftForge.EVENT_BUS.register(new de.rolandsw.schedulemc.npc.events.EntityRemoverHandler());
        MinecraftForge.EVENT_BUS.register(new de.rolandsw.schedulemc.npc.events.NPCKnockoutHandler());
        MinecraftForge.EVENT_BUS.register(new de.rolandsw.schedulemc.npc.events.PoliceAIHandler());
        MinecraftForge.EVENT_BUS.register(new de.rolandsw.schedulemc.npc.events.PoliceDoorBlockHandler());
        MinecraftForge.EVENT_BUS.register(de.rolandsw.schedulemc.npc.events.NPCNameSyncHandler.class);
        MinecraftForge.EVENT_BUS.register(RespawnHandler.class);
        MinecraftForge.EVENT_BUS.register(BusinessMetricsUpdateHandler.class);
        MinecraftForge.EVENT_BUS.register(WarehouseManager.class);
        MinecraftForge.EVENT_BUS.register(UtilityEventHandler.class);
        MinecraftForge.EVENT_BUS.register(new DoorLockHandler());
        MinecraftForge.EVENT_BUS.register(new WeaponServerEventHandler());

        LOGGER.info("ScheduleMC initialized");
    }
    
    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            EconomyNetworkHandler.register();
            NPCNetworkHandler.register();
            ModNetworking.register();
            CoffeeNetworking.register();
            WineNetworking.register();
            CheeseNetworking.register();
            HoneyNetworking.register();
            ChocolateNetworking.register();
            BeerNetworking.register();
            SmartphoneNetworkHandler.register();
            MessageNetworkHandler.register();
            WarehouseNetworkHandler.register();
            AchievementNetworkHandler.register();
            de.rolandsw.schedulemc.level.network.ProducerLevelNetworkHandler.register();
            de.rolandsw.schedulemc.region.network.PlotNetworkHandler.register();
            de.rolandsw.schedulemc.npc.crime.prison.network.PrisonNetworkHandler.register();
            de.rolandsw.schedulemc.player.network.PlayerSettingsNetworkHandler.register();
            de.rolandsw.schedulemc.towing.network.TowingNetworkHandler.register();
            de.rolandsw.schedulemc.territory.network.TerritoryNetworkHandler.register();
            de.rolandsw.schedulemc.gang.network.GangNetworkHandler.register();
            de.rolandsw.schedulemc.mission.network.MissionNetworkHandler.register();
            de.rolandsw.schedulemc.delivery.network.DeliveryNetworkHandler.register();
            de.rolandsw.schedulemc.lock.network.LockNetworkHandler.register();
            WeaponPackets.register();

            // MapView (LightMap) network packets - must be registered on both client and server
            de.rolandsw.schedulemc.mapview.integration.forge.ForgeEvents.registerNetworkPackets();

            // Utility-System initialisieren
            UtilityRegistry.registerDefaults();
            UtilityRegistry.resolveBlockReferences();
            LOGGER.info("Utility-System initialisiert");
        });

        // Vehicle Mod handles its own setup via event bus (registered in Main constructor)
    }

    private void clientSetup(final net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            // Register client-bound packets that reference Screen classes
            // These must be registered client-side only to avoid loading Screen classes on the server
            de.rolandsw.schedulemc.territory.network.TerritoryNetworkHandler.registerClientPackets();
            de.rolandsw.schedulemc.npc.crime.prison.network.PrisonNetworkHandler.registerClientPackets();
            LOGGER.info("Client-side packets registered");
        });
    }

    private void onEntityAttributeCreation(EntityAttributeCreationEvent event) {
        event.put(NPCEntities.CUSTOM_NPC.get(), CustomNPCEntity.createAttributes().build());
    }

    private void onConfigReload(ModConfigEvent event) {
        // Only the per-world server config feeds these values; it is not available for the other config types,
        // and no longer while it is being unloaded
        if (!(event instanceof ModConfigEvent.Unloading)
                && event.getConfig().getType() == ModConfig.Type.SERVER
                && event.getConfig().getModId().equals(MOD_ID)) {
            de.rolandsw.schedulemc.config.ConfigHooks.apply();
        }
    }

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        EventHelper.handleEvent(() -> {
            PlotCommand.register(event.getDispatcher());
            MoneyCommand.register(event.getDispatcher());
            // LoanCommand removed - now handled via CreditAdvisor NPC
            // DailyCommand removed - now automatic on login
            HospitalCommand.register(event.getDispatcher());
            NPCCommand.register(event.getDispatcher(), event.getBuildContext());
            de.rolandsw.schedulemc.npc.commands.AdminToolsCommand.register(event.getDispatcher());
            WarehouseCommand.register(event.getDispatcher(), event.getBuildContext());

            StateCommand.register(event.getDispatcher());
            UtilityCommand.register(event.getDispatcher());
            HealthCommand.register(event.getDispatcher());
            de.rolandsw.schedulemc.commands.PerfCommand.register(event.getDispatcher());
            de.rolandsw.schedulemc.commands.PoliceDebugCommand.register(event.getDispatcher());
            de.rolandsw.schedulemc.commands.CityCommand.register(event.getDispatcher());
            de.rolandsw.schedulemc.commands.EconomyAdminCommand.register(event.getDispatcher());
            de.rolandsw.schedulemc.commands.CompanionCommand.register(event.getDispatcher());
            de.rolandsw.schedulemc.npc.crime.prison.PrisonCommand.register(event.getDispatcher());
            de.rolandsw.schedulemc.territory.MapCommand.register(event.getDispatcher());
            de.rolandsw.schedulemc.npc.crime.BountyCommand.register(event.getDispatcher());
            de.rolandsw.schedulemc.npc.crime.CrimeRecordCommand.register(event.getDispatcher());
            de.rolandsw.schedulemc.market.MarketCommand.register(event.getDispatcher());
            de.rolandsw.schedulemc.managers.TutorialCommand.register(event.getDispatcher());
            de.rolandsw.schedulemc.gang.GangCommand.register(event.getDispatcher());
            de.rolandsw.schedulemc.commands.AdminCommand.register(event.getDispatcher());
            LockCommand.register(event.getDispatcher());
            de.rolandsw.schedulemc.secretdoors.SecretDoorCommand.register(event.getDispatcher());

            // Vehicle Mod handles its own commands via event bus (registered in Main.commonSetup)
        }, "onRegisterCommands");
    }

    @SubscribeEvent
    public void onServerAboutToStart(ServerAboutToStartEvent event) {
        // All world-bound data lives in <world>/schedulemc/ - must be set before any manager loads
        de.rolandsw.schedulemc.util.WorldLifecycle.resetAll();
        de.rolandsw.schedulemc.util.WorldPaths.init(event.getServer());
        de.rolandsw.schedulemc.config.ConfigHooks.apply();
        LOGGER.info("World data directory: {}", de.rolandsw.schedulemc.util.WorldPaths.dir());
    }

    @SubscribeEvent
    public void onServerStarted(ServerStartedEvent event) {
        EventHelper.handleEvent(() -> {
            // ═══════════════════════════════════════════════════════════
            // PERFORMANCE: Paralleles Laden unabhängiger Daten beim Start
            // Reduziert Startup-Zeit durch gleichzeitiges File-I/O
            // ═══════════════════════════════════════════════════════════
            LOGGER.info("Loading persistent data in parallel...");
            long startTime = System.currentTimeMillis();
            ExecutorService ioPool = ThreadPoolManager.getIOPool();  // NOPMD

            // OPTIMIERT: Jedes Future mit Exception-Handling wrappen
            // Vorher: Ein fehlgeschlagener Load konnte den gesamten Start blockieren
            String[] loadNames = {
                "PlotManager", "EconomyManager", "DailyRewardManager", "WalletManager",
                "CrimeManager", "NPCNameRegistry", "MessageManager", "PlayerTracker",
                "PlayerSettingsManager", "MembershipManager", "TowingYardManager",
                "StateAccount", "VehicleSpawnRegistry", "FuelStationRegistry",
                "FuelBillManager", "PlotUtilityManager", "PriceManager"
            };
            Runnable[] loadTasks = {
                PlotManager::loadPlots, EconomyManager::loadAccounts,
                DailyRewardManager::load, WalletManager::load,
                de.rolandsw.schedulemc.npc.crime.CrimeManager::load, NPCNameRegistry::loadRegistry,
                MessageManager::loadMessages, PlayerTracker::load,
                de.rolandsw.schedulemc.player.PlayerSettingsManager::load,
                de.rolandsw.schedulemc.towing.MembershipManager::load,
                de.rolandsw.schedulemc.towing.TowingYardManager::load,
                StateAccount::load,
                de.rolandsw.schedulemc.vehicle.vehicle.VehicleSpawnRegistry::load,
                de.rolandsw.schedulemc.vehicle.fuel.FuelStationRegistry::load,
                de.rolandsw.schedulemc.vehicle.fuel.FuelBillManager::load,
                PlotUtilityManager::load,
                de.rolandsw.schedulemc.economy.PriceManager::load,
            };

            CompletableFuture<?>[] parallelLoads = new CompletableFuture[loadTasks.length];
            for (int i = 0; i < loadTasks.length; i++) {
                final String name = loadNames[i];
                final Runnable task = loadTasks[i];
                parallelLoads[i] = CompletableFuture.runAsync(task, ioPool)
                    .exceptionally(ex -> {
                        LOGGER.error("CRITICAL: Failed to load {} - continuing with empty data", name, ex);
                        return null;
                    });
            }

            // Warte auf alle parallelen Loads (kein Hang mehr bei einzelnem Fehler)
            CompletableFuture.allOf(parallelLoads).join();
            long loadTime = System.currentTimeMillis() - startTime;
            LOGGER.info("Parallel data loading completed in {}ms ({} managers)", loadTime, parallelLoads.length);

            // Sequentielle Initialisierungen (haben Abhängigkeiten)
            // OPTIMIERT: Server-Referenz cachen statt event.getServer() wiederholt aufzurufen
            final net.minecraft.server.MinecraftServer server = event.getServer();
            // Prison data lives in the world folder and needs the plots, so it is created only now
            de.rolandsw.schedulemc.npc.crime.prison.PrisonManager.init();
            de.rolandsw.schedulemc.towing.TowingServiceRegistry.initializeDefaultServices();
            MinecraftForge.EVENT_BUS.register(ShopAccountManager.class);
            WarehouseManager.load(server);

            // Crime & Territory Systems - Initialize managers with persistence
            de.rolandsw.schedulemc.npc.crime.BountyManager.initialize(server);
            de.rolandsw.schedulemc.territory.TerritoryManager.initialize(server);

            // Market System - Load market data and enable simulation
            de.rolandsw.schedulemc.market.DynamicMarketManager market =
                de.rolandsw.schedulemc.market.DynamicMarketManager.getInstance();
            market.load();
            market.setEnabled(true);
            LOGGER.info("Crime, Territory, and Market Systems initialized");

            // Economy System - Advanced Features
            EconomyManager.initialize(server);
            TransactionHistory.initialize(server);
            InterestManager.getInstance(server);
            LoanManager.getInstance(server);
            TaxManager.getInstance(server);
            SavingsAccountManager.getInstance(server);
            OverdraftManager.getInstance(server);
            RecurringPaymentManager.getInstance(server);

            // Credit System - NPC-based loans with credit score
            CreditScoreManager.getInstance(server);
            CreditLoanManager.getInstance(server);
            LOGGER.info("Advanced Economy Systems initialized (Transaction History, Interest, Loans, Taxes, Savings, Overdraft, Recurring Payments, Credit Score)");

            // UDPS - Unified Dynamic Pricing System
            de.rolandsw.schedulemc.economy.EconomyController.getInstance().onServerStart();
            de.rolandsw.schedulemc.level.ProducerLevel.getInstance().setServer(server);
            de.rolandsw.schedulemc.level.ProducerLevel.getInstance().loadData();
            LOGGER.info("UDPS (Unified Dynamic Pricing System) and ProducerLevel initialized");

            // Achievement System
            AchievementManager.initialize(server);
            LOGGER.info("Achievement System initialized");

            // Gang System
            de.rolandsw.schedulemc.gang.GangManager.initialize(server);
            java.nio.file.Path configDir = de.rolandsw.schedulemc.util.WorldPaths.dir();
            de.rolandsw.schedulemc.gang.mission.GangMissionManager.initialize(configDir);
            de.rolandsw.schedulemc.gang.scenario.ScenarioManager.initialize(configDir);
            de.rolandsw.schedulemc.mission.scenario.engine.ScenarioEngine.initialize(configDir);
            LOGGER.info("Gang System initialized (incl. Mission Manager + Scenario Manager)");

            // Player Mission System
            // Story-Missionen zuerst registrieren, sonst verwirft das Laden den Fortschritt
            de.rolandsw.schedulemc.mission.network.SavePlayerMissionPacket.rebuildMissionRegistry(
                    de.rolandsw.schedulemc.gang.scenario.ScenarioManager.getInstance());
            de.rolandsw.schedulemc.mission.PlayerMissionManager.initialize(configDir);
            LOGGER.info("Player Mission System initialized");

            // Lock System - Door locks with keys, combination codes, and lock picks
            LockManager.initialize(configDir);
            LOGGER.info("Lock System initialized");

            // NPC Life System Manager - All managers with JSON persistence
            LOGGER.info("Initializing NPC Life System Managers...");
            de.rolandsw.schedulemc.npc.life.social.FactionManager.initialize(server);
            de.rolandsw.schedulemc.npc.life.witness.WitnessManager.initialize(server);
            de.rolandsw.schedulemc.npc.personality.NPCRelationshipManager.initialize(server);
            de.rolandsw.schedulemc.npc.life.companion.CompanionManager.initialize(server);
            de.rolandsw.schedulemc.npc.life.quest.QuestManager.initialize(server);
            de.rolandsw.schedulemc.npc.life.quest.RedemptionQuestManager.initialize(server);
            de.rolandsw.schedulemc.npc.life.economy.NegotiatedDiscounts.initialize(server);
            de.rolandsw.schedulemc.economy.AntiExploitManager.initialize(server);
            de.rolandsw.schedulemc.mission.MissionTrackingStore.initialize(server);
            de.rolandsw.schedulemc.npc.crime.evidence.EvidenceManager.initialize(server);
            de.rolandsw.schedulemc.npc.bank.StockTradingTracker.initialize(server);
            de.rolandsw.schedulemc.npc.life.dialogue.DialogueManager.initialize(server);
            de.rolandsw.schedulemc.npc.life.dialogue.DefaultDialogueTrees.registerAll(
                de.rolandsw.schedulemc.npc.life.dialogue.DialogueManager.getInstance());
            // Dialogbäume für bereits geladene Level nachregistrieren (LevelEvent.Load feuert
            // vor ServerStartedEvent, daher war der Manager damals noch null)
            for (net.minecraft.server.level.ServerLevel lvl : server.getAllLevels()) {
                de.rolandsw.schedulemc.npc.life.dialogue.NPCDialogueProvider.setupForLevel(lvl);
            }
            de.rolandsw.schedulemc.npc.life.social.NPCInteractionManager.initialize(server);
            de.rolandsw.schedulemc.npc.life.world.WorldEventManager.initialize(server);
            de.rolandsw.schedulemc.npc.life.economy.DynamicPriceManager.initialize(server);
            LOGGER.info("NPC Life System Managers initialized (9/9 completed)");
            // Re-initialize manager references in all existing NPCLifeSystemIntegration instances.
            // LevelEvent.Load fires before ServerStartedEvent, so integrations created during level load
            // stored null manager references (managers were not yet initialized at that point).
            for (net.minecraft.server.level.ServerLevel lvl : server.getAllLevels()) {
                de.rolandsw.schedulemc.npc.life.NPCLifeSystemIntegration.get(lvl).reinitializeManagers();
            }

            // Vehicle & Utility-System: Bereits parallel geladen (siehe oben)

            // ═══════════════════════════════════════════════════════════
            // INCREMENTAL SAVE MANAGER - Performance Optimization
            // ═══════════════════════════════════════════════════════════
            LOGGER.info("Initializing IncrementalSaveManager...");
            saveManager = new IncrementalSaveManager();

            // Kritische Manager registrieren (Priority 0-2)
            saveManager.register(EconomyManager.getInstance());
            saveManager.register(PlotManager.getInstance());

            // Crime & Territory Systems (Priority 2)
            saveManager.register(de.rolandsw.schedulemc.npc.crime.BountyManager.initialize(server));
            saveManager.register(de.rolandsw.schedulemc.territory.TerritoryManager.initialize(server));

            // Market System (Priority 3)
            saveManager.register(new de.rolandsw.schedulemc.util.SaveableWrapper(
                "DynamicMarketManager",
                () -> de.rolandsw.schedulemc.market.DynamicMarketManager.getInstance().save(),
                3
            ));

            // Player Systems (Priority 4)
            saveManager.register(new de.rolandsw.schedulemc.util.SaveableWrapper(
                "PlayerTracker",
                de.rolandsw.schedulemc.player.PlayerTracker::saveIfNeeded,
                4
            ));
            saveManager.register(new de.rolandsw.schedulemc.util.SaveableWrapper(
                "PlayerSettingsManager",
                de.rolandsw.schedulemc.player.PlayerSettingsManager::saveIfNeeded,
                4
            ));

            // Wallet & Daily Rewards (Priority 4)
            saveManager.register(new de.rolandsw.schedulemc.util.SaveableWrapper(
                "WalletManager",
                WalletManager::saveIfNeeded,
                4
            ));
            saveManager.register(new de.rolandsw.schedulemc.util.SaveableWrapper(
                "DailyRewardManager",
                DailyRewardManager::saveIfNeeded,
                4
            ));

            // Messaging System (Priority 5)
            saveManager.register(new de.rolandsw.schedulemc.util.SaveableWrapper(
                "MessageManager",
                MessageManager::saveIfNeeded,
                5
            ));

            // NPC Life System Managers (Priority 5) - All 9 managers completed
            saveManager.register(de.rolandsw.schedulemc.npc.life.social.FactionManager.getInstance());
            saveManager.register(de.rolandsw.schedulemc.npc.life.witness.WitnessManager.getInstance());
            saveManager.register(de.rolandsw.schedulemc.npc.personality.NPCRelationshipManager.getInstance());
            saveManager.register(de.rolandsw.schedulemc.npc.life.companion.CompanionManager.getInstance());
            saveManager.register(de.rolandsw.schedulemc.npc.life.quest.QuestManager.getInstance());
            saveManager.register(de.rolandsw.schedulemc.npc.life.quest.RedemptionQuestManager.getInstance());
            saveManager.register(de.rolandsw.schedulemc.npc.life.economy.NegotiatedDiscounts.getInstance());
            saveManager.register(de.rolandsw.schedulemc.economy.AntiExploitManager.getInstance());
            saveManager.register(de.rolandsw.schedulemc.mission.MissionTrackingStore.getInstance());
            saveManager.register(de.rolandsw.schedulemc.npc.crime.evidence.EvidenceManager.getInstance());
            saveManager.register(de.rolandsw.schedulemc.npc.bank.StockTradingTracker.getInstance());
            saveManager.register(de.rolandsw.schedulemc.npc.life.dialogue.DialogueManager.getInstance());
            saveManager.register(de.rolandsw.schedulemc.npc.life.social.NPCInteractionManager.getInstance());
            saveManager.register(de.rolandsw.schedulemc.npc.life.world.WorldEventManager.getInstance());
            saveManager.register(de.rolandsw.schedulemc.npc.life.economy.DynamicPriceManager.getInstance());

            // NPC System (Priority 5)
            saveManager.register(new de.rolandsw.schedulemc.util.SaveableWrapper(
                "NPCNameRegistry",
                de.rolandsw.schedulemc.managers.NPCNameRegistry::saveIfNeeded,
                5
            ));

            // Towing Service (Priority 6)
            saveManager.register(new de.rolandsw.schedulemc.util.SaveableWrapper(
                "MembershipManager",
                de.rolandsw.schedulemc.towing.MembershipManager::saveIfNeeded,
                6
            ));
            saveManager.register(new de.rolandsw.schedulemc.util.SaveableWrapper(
                "TowingYardManager",
                de.rolandsw.schedulemc.towing.TowingYardManager::saveIfNeeded,
                6
            ));

            // Warehouse System (Priority 6)
            saveManager.register(new de.rolandsw.schedulemc.util.SaveableWrapper(
                "WarehouseManager",
                () -> de.rolandsw.schedulemc.warehouse.WarehouseManager.save(server),
                6
            ));

            // Utility System (Priority 6)
            saveManager.register(new de.rolandsw.schedulemc.util.SaveableWrapper(
                "PlotUtilityManager",
                de.rolandsw.schedulemc.utility.PlotUtilityManager::save,
                6
            ));

            // Price events (Priority 6)
            saveManager.register(new de.rolandsw.schedulemc.util.SaveableWrapper(
                "PriceManager",
                de.rolandsw.schedulemc.economy.PriceManager::saveIfNeeded,
                6
            ));

            // State Account (Priority 7)
            saveManager.register(new de.rolandsw.schedulemc.util.SaveableWrapper(
                "StateAccount",
                StateAccount::save,
                7
            ));

            // Economy Advanced Systems (Priority 3)
            // OPTIMIERT: server-Referenz nutzen statt event.getServer() (bereits oben gecacht)
            saveManager.register(InterestManager.getInstance(server));
            saveManager.register(LoanManager.getInstance(server));
            saveManager.register(TaxManager.getInstance(server));
            saveManager.register(SavingsAccountManager.getInstance(server));
            saveManager.register(OverdraftManager.getInstance(server));
            saveManager.register(RecurringPaymentManager.getInstance(server));
            saveManager.register(CreditScoreManager.getInstance(server));
            saveManager.register(CreditLoanManager.getInstance(server));

            // Transaction History (Priority 3)
            saveManager.register(new de.rolandsw.schedulemc.util.SaveableWrapper(
                "TransactionHistory",
                () -> {
                    TransactionHistory history = TransactionHistory.getInstance();
                    if (history != null) {
                        history.save();
                    }
                },
                3
            ));

            // Gang System (Priority 3)
            saveManager.register(de.rolandsw.schedulemc.gang.GangManager.initialize(server));

            // Tutorial (onboarding steps per player)
            saveManager.register(de.rolandsw.schedulemc.managers.TutorialManager.initialize(server));

            // Gang Mission System (Priority 4)
            saveManager.register(new de.rolandsw.schedulemc.util.SaveableWrapper(
                "GangMissionManager",
                () -> {
                    de.rolandsw.schedulemc.gang.mission.GangMissionManager mmSave = de.rolandsw.schedulemc.gang.mission.GangMissionManager.getInstance();
                    if (mmSave != null) mmSave.save();
                },
                4
            ));

            // Player Mission System (Priority 4)
            saveManager.register(new de.rolandsw.schedulemc.util.SaveableWrapper(
                "PlayerMissionManager",
                () -> {
                    de.rolandsw.schedulemc.mission.PlayerMissionManager pmm = de.rolandsw.schedulemc.mission.PlayerMissionManager.getInstance();
                    if (pmm != null) pmm.save();
                },
                4
            ));

            // Lock System (Priority 5)
            saveManager.register(new de.rolandsw.schedulemc.util.SaveableWrapper(
                "LockManager",
                () -> {
                    LockManager lockMgr = LockManager.getInstance();
                    if (lockMgr != null) lockMgr.save();
                },
                5
            ));

            // Vehicle Systems (Priority 5)
            saveManager.register(new de.rolandsw.schedulemc.util.SaveableWrapper(
                "FuelBillManager",
                de.rolandsw.schedulemc.vehicle.fuel.FuelBillManager::saveIfNeeded,
                5
            ));
            saveManager.register(new de.rolandsw.schedulemc.util.SaveableWrapper(
                "VehicleSpawnRegistry",
                de.rolandsw.schedulemc.vehicle.vehicle.VehicleSpawnRegistry::save,
                5
            ));
            saveManager.register(new de.rolandsw.schedulemc.util.SaveableWrapper(
                "FuelStationRegistry",
                de.rolandsw.schedulemc.vehicle.fuel.FuelStationRegistry::save,
                5
            ));

            // Ohne Anmeldung gingen diese Staende beim Beenden verloren
            saveManager.register(AchievementManager.getInstance());
            saveManager.register(de.rolandsw.schedulemc.level.ProducerLevel.getInstance());
            saveManager.register(de.rolandsw.schedulemc.economy.EconomyCycle.getInstance());
            saveManager.register(de.rolandsw.schedulemc.economy.GlobalEconomyTracker.getInstance());
            saveManager.register(new de.rolandsw.schedulemc.util.SaveableWrapper(
                "CrimeManager",
                de.rolandsw.schedulemc.npc.crime.CrimeManager::saveIfNeeded,
                3
            ));

            LOGGER.info("Registered {} managers with IncrementalSaveManager", saveManager.getRegisteredCount());

            // SaveManager starten
            saveManager.start();
            LOGGER.info("IncrementalSaveManager started - automatic background saves active");

            // Health-Check nach Start
            LOGGER.info("Performing initial health check...");
            HealthCheckManager.logHealthCheck();


        }, "onServerStarted");
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        EventHelper.handleServerTickEnd(event, server -> {
            tickCounter++;

            // OPTIMIERUNG: Spieler-Cache für Polizei-KI aktualisieren (einmal pro Tick)
            long currentTick = server.overworld() != null ? server.overworld().getGameTime() : 0;
            de.rolandsw.schedulemc.npc.events.PoliceAIHandler.updatePlayerCache(server, currentTick);
            de.rolandsw.schedulemc.npc.events.PoliceAIHandler.updatePoliceCache(server, currentTick);

            de.rolandsw.schedulemc.market.DynamicMarketManager.getInstance().tick();

            // Abschlepp-Mitgliedschaften: faellige Beitraege einziehen (einmal pro Minute)
            if (tickCounter % 1200 == 0) {
                de.rolandsw.schedulemc.towing.MembershipManager.processPayments(System.currentTimeMillis(), server);
            }

            // Economy Systems - Tick every server tick for day tracking
            if (server.overworld() != null) {
                long dayTime = server.overworld().getDayTime();
                de.rolandsw.schedulemc.economy.PriceManager.setWorldTime(dayTime);
                InterestManager.getInstance(server).tick(dayTime);
                LoanManager.getInstance(server).tick(dayTime);
                TaxManager.getInstance(server).tick(dayTime);
                SavingsAccountManager.getInstance(server).tick(dayTime);
                OverdraftManager.getInstance(server).tick(dayTime);
                RecurringPaymentManager.getInstance(server).tick(dayTime);

                // Credit System
                CreditScoreManager.getInstance(server).tick(dayTime);
                CreditLoanManager.getInstance(server).tick(dayTime);

                // Bank Systems
                de.rolandsw.schedulemc.npc.bank.StockMarketData.getInstance(server).tick(dayTime);
                de.rolandsw.schedulemc.npc.bank.TransferLimitTracker.getInstance(server).tick(dayTime);

                // UDPS - Tageswechsel-Erkennung (24000 Ticks = 1 Minecraft-Tag)
                long currentDay = dayTime / 24000L;
                if (lastDayTime >= 0 && currentDay != lastDayTime / 24000L) {
                    try {
                        de.rolandsw.schedulemc.economy.EconomyController.getInstance().onNewDay();
                        LOGGER.debug("UDPS: New economy day triggered (day {})", currentDay);
                    } catch (Exception e) {
                        LOGGER.error("UDPS: Error during onNewDay", e);
                    }
                }
                lastDayTime = dayTime;
            }

            // UDPS - Periodisches Wirtschafts-Update (alle 60 Sekunden)
            economyTickCounter++;
            if (economyTickCounter >= ModConstants.TICKS_PER_MINUTE) {
                economyTickCounter = 0;
                try {
                    de.rolandsw.schedulemc.economy.EconomyController.getInstance().periodicUpdate();
                } catch (Exception e) {
                    LOGGER.error("UDPS: Error during periodicUpdate", e);
                }
            }

            // Gang-Sync - Periodisches Broadcast (alle 60 Sekunden)
            gangSyncTickCounter++;
            if (gangSyncTickCounter >= ModConstants.TICKS_PER_MINUTE) {
                gangSyncTickCounter = 0;
                try {
                    de.rolandsw.schedulemc.gang.network.GangSyncHelper.broadcastAllPlayerInfos(server);
                    // Wochenbeitraege einziehen (prueft intern ob faellig)
                    de.rolandsw.schedulemc.gang.GangManager.getInstance().collectWeeklyFees(server);
                    de.rolandsw.schedulemc.gang.GangManager.getInstance().awardDailyTerritoryXP(server);
                    // Gang-Missionen: Reset pruefen, neue generieren, Threshold-Check
                    de.rolandsw.schedulemc.gang.mission.GangMissionManager mm = de.rolandsw.schedulemc.gang.mission.GangMissionManager.getInstance();
                    if (mm != null) {
                        mm.checkAndGenerateMissions(server);
                    }
                } catch (Exception e) {
                    LOGGER.error("Gang-Sync: Error during periodic broadcast", e);
                }
            }

            // Lock System - Code-Rotation pruefen (alle 5 Minuten reicht)
            if (tickCounter % ModConstants.TICKS_SAVE_INTERVAL == 100) {
                LockManager lockMgr = LockManager.getInstance();
                if (lockMgr != null) lockMgr.tickCodeRotation();
            }

            // Player-Mission Executor + Proximity-Checker
            try {
                de.rolandsw.schedulemc.mission.scenario.engine.ScenarioEngine.tick(server);
                de.rolandsw.schedulemc.mission.proximity.NPCProximityChecker.tick(server);
            } catch (Exception e) {
                LOGGER.error("PlayerMission: Fehler im Executor/ProximityChecker", e);
            }

            if (tickCounter >= ModConstants.TICKS_SAVE_INTERVAL) {
                tickCounter = 0;
                // ALLE Manager werden jetzt via IncrementalSaveManager gespeichert
                // Nur Business Logic bleibt hier
                RentManager.checkExpiredRents();

                // Memory Leak Prevention - Cleanup abgelaufener Police Search Einträge
                de.rolandsw.schedulemc.npc.events.PoliceSearchBehavior.cleanupExpiredSearches(currentTick);

                // HINWEIS: Alle Saves werden jetzt automatisch vom IncrementalSaveManager gehandhabt
            }
        });
    }

    @SubscribeEvent
    public void onServerStopped(ServerStoppedEvent event) {
        de.rolandsw.schedulemc.util.PlayerLanguage.clear();
        // Bei einem Server-Absturz kommt kein ServerStoppingEvent: Speicher-Zeitplan trotzdem beenden
        if (saveManager != null) saveManager.stop();
        // The final save happened in onServerStopping; now forget this world completely
        de.rolandsw.schedulemc.util.WorldLifecycle.resetAll();
        de.rolandsw.schedulemc.util.WorldPaths.clear();
    }

    /** Player-bound data is written out in full whenever a player leaves (independent of dirty flags). */
    @SubscribeEvent
    public void onPlayerLoggedOutSave(PlayerEvent.PlayerLoggedOutEvent event) {
        if (saveManager != null && event.getEntity() instanceof net.minecraft.server.level.ServerPlayer) {
            saveManager.forceSaveAll();
        }
    }

    @SubscribeEvent
    public void onServerStopping(ServerStoppingEvent event) {
        EventHelper.handleEvent(() -> {
            // ═══════════════════════════════════════════════════════════
            // INCREMENTAL SAVE MANAGER - Final Save & Shutdown
            // ═══════════════════════════════════════════════════════════
            // UDPS - Save economy data before shutdown
            try {
                de.rolandsw.schedulemc.economy.EconomyController.getInstance().onServerShutdown();
                de.rolandsw.schedulemc.level.ProducerLevel.getInstance().saveData();
                LOGGER.info("UDPS and ProducerLevel data saved");
            } catch (Exception e) {
                LOGGER.error("Error saving UDPS data during shutdown", e);
            }

            // Gang System - Save missions + reset singletons
            de.rolandsw.schedulemc.mission.scenario.engine.ScenarioEngine.shutdown();
            de.rolandsw.schedulemc.gang.scenario.ScenarioManager.resetInstance();
            de.rolandsw.schedulemc.gang.mission.GangMissionManager.resetInstance();
            de.rolandsw.schedulemc.gang.GangManager.resetInstance();
            de.rolandsw.schedulemc.managers.TutorialManager.resetInstance();
            LOGGER.info("Gang System saved and reset (incl. Mission Manager + Scenario Manager)");

            // Lock System - Save and reset
            LockManager lockMgr = LockManager.getInstance();
            if (lockMgr != null) lockMgr.save();
            LockManager.resetInstance();
            LOGGER.info("Lock System saved and reset");

            if (saveManager != null) {
                LOGGER.info("Stopping IncrementalSaveManager and performing final save...");
                saveManager.forceSaveAll(); // Finaler Save ALLER Manager (unabhängig vom Dirty-Flag, damit kein Spielerwert verloren geht)
                saveManager.stop();
                LOGGER.info("IncrementalSaveManager stopped successfully");
            }

            // ═══════════════════════════════════════════════════════════
            // THREAD POOL MANAGER - Shutdown all managed thread pools
            // ═══════════════════════════════════════════════════════════
            LOGGER.info("Shutting down ThreadPoolManager...");
            ThreadPoolManager.shutdown();
            LOGGER.info("ThreadPoolManager shutdown completed");

            // HINWEIS: Alle Manager wurden bereits von saveManager.saveAll() gespeichert (Zeile 592)
            // Keine manuellen Saves mehr nötig - IncrementalSaveManager handled alles!
        }, "onServerStopping");
    }

    @SubscribeEvent
    public void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        EventHelper.handleEvent(() -> {
            if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
                // Automatische Daily-Belohnung beim Login
                DailyRewardManager.claimOnLogin(serverPlayer);

                // Hinweis auf bald ablaufende Mieten
                de.rolandsw.schedulemc.managers.RentManager.notifyExpiringRents(serverPlayer);

                // Gang-Sync: Sende alle Gang-Infos an den neuen Spieler
                de.rolandsw.schedulemc.gang.network.GangSyncHelper.sendAllPlayerInfosToPlayer(
                        serverPlayer, serverPlayer.getServer());
                // Broadcast aktualisierte Infos an alle (neuer Spieler hinzugefuegt)
                de.rolandsw.schedulemc.gang.network.GangSyncHelper.broadcastAllPlayerInfos(
                        serverPlayer.getServer());
            }
        }, "onPlayerLoggedIn");
    }

    @SubscribeEvent
    public void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        EventHelper.handleLeftClickBlock(event, player -> {
            ItemStack heldItem = event.getItemStack();

            // Plot Selection Tool
            if (heldItem.getItem() instanceof PlotSelectionTool) {
                BlockPos pos = event.getPos();
                PlotSelectionTool.setPosition1(player.getUUID(), pos);
                player.displayClientMessage(de.rolandsw.schedulemc.util.Tx.c("§a✓ Position 1 set!\n§7Coordinates: §f%s, %s, %s", pos.getX(), pos.getY(), pos.getZ()), true);
                player.playSound(net.minecraft.sounds.SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0f, 1.0f);
                event.setCanceled(true);
            }

            // Vehicle Spawn Tool (Linksklick)
            if (heldItem.getItem() instanceof de.rolandsw.schedulemc.vehicle.items.VehicleSpawnTool) {
                de.rolandsw.schedulemc.vehicle.items.VehicleSpawnTool.handleLeftClick(player, heldItem, event.getPos().above());
                event.setCanceled(true);
            }
        });
    }
}
