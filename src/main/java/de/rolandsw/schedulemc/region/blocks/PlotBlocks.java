package de.rolandsw.schedulemc.region.blocks;

import de.rolandsw.schedulemc.ScheduleMC;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registrierung aller Plot-Blöcke
 */
public class PlotBlocks {

    public static final DeferredRegister<Block> BLOCKS =
        DeferredRegister.create(ForgeRegistries.BLOCKS, ScheduleMC.MOD_ID);

    public static final DeferredRegister<Item> ITEMS =
        DeferredRegister.create(ForgeRegistries.ITEMS, ScheduleMC.MOD_ID);

    // ═══════════════════════════════════════════════════════════
    // PLOT-INFO-SCHILD (Sign)
    // ═══════════════════════════════════════════════════════════

    public static final RegistryObject<Block> PLOT_INFO_BLOCK = BLOCKS.register("plot_info_block",
        () -> new PlotInfoBlock(BlockBehaviour.Properties.of()
            .strength(1.0f)
            .sound(SoundType.WOOD)
            .noOcclusion()
            .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)
            .ignitedByLava()));

    public static final RegistryObject<Item> PLOT_INFO_BLOCK_ITEM = ITEMS.register("plot_info_block",
        () -> new BlockItem(PLOT_INFO_BLOCK.get(), new Item.Properties()));

    public static final RegistryObject<Block> INDUSTRIAL_FLOOR = BLOCKS.register("industrial_floor",
        () -> new Block(BlockBehaviour.Properties.copy(Blocks.POLISHED_DIORITE)));

    public static final RegistryObject<Item> INDUSTRIAL_FLOOR_ITEM = ITEMS.register("industrial_floor",
        () -> new BlockItem(INDUSTRIAL_FLOOR.get(), new Item.Properties()));

    public static final RegistryObject<Block> SPEED_CAMERA = BLOCKS.register("speed_camera",
        () -> new de.rolandsw.schedulemc.traffic.SpeedCameraBlock(BlockBehaviour.Properties.of()
            .strength(3.0f)
            .sound(SoundType.METAL)
            .noOcclusion()));

    public static final RegistryObject<Item> SPEED_CAMERA_ITEM = ITEMS.register("speed_camera",
        () -> new BlockItem(SPEED_CAMERA.get(), new Item.Properties()));
}
