package de.rolandsw.schedulemc.poppy.blocks;

import de.rolandsw.schedulemc.ScheduleMC;
import de.rolandsw.schedulemc.poppy.PoppyType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.function.Supplier;

/**
 * Registry für alle Mohn-bezogenen Blöcke
 */
public class PoppyBlocks {

    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, ScheduleMC.MOD_ID);

    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, ScheduleMC.MOD_ID);

    // Pflanzen-Blöcke (keine Items, nur intern verwendet)
    public static final RegistryObject<Block> AFGHAN_PLANT = BLOCKS.register("afghan_poppy_plant",
            () -> new PoppyPlantBlock(PoppyType.AFGHAN));
    public static final RegistryObject<Block> TURKISH_PLANT = BLOCKS.register("turkish_poppy_plant",
            () -> new PoppyPlantBlock(PoppyType.TURKISH));
    public static final RegistryObject<Block> INDIAN_PLANT = BLOCKS.register("indian_poppy_plant",
            () -> new PoppyPlantBlock(PoppyType.INDIAN));

    // Verarbeitungs-Blöcke
    public static final RegistryObject<Block> SCORING_MACHINE = registerBlockWithItem("scoring_machine",
            () -> new ScoringMachineBlock(BlockBehaviour.Properties.copy(Blocks.IRON_BLOCK)
                    .strength(3.5F, 6.0F)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()
                    .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));

    public static final RegistryObject<Block> OPIUM_PRESS = registerBlockWithItem("opium_press",
            () -> new OpiumPressBlock(BlockBehaviour.Properties.copy(Blocks.IRON_BLOCK)
                    .strength(4.0F, 6.0F)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()
                    .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));

    public static final RegistryObject<Block> COOKING_STATION = registerBlockWithItem("cooking_station",
            () -> new CookingStationBlock(BlockBehaviour.Properties.copy(Blocks.IRON_BLOCK)
                    .strength(3.0F, 6.0F)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()
                    .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));

    public static final RegistryObject<Block> HEROIN_REFINERY = registerBlockWithItem("heroin_refinery",
            () -> new HeroinRefineryBlock(BlockBehaviour.Properties.copy(Blocks.IRON_BLOCK)
                    .strength(4.0F, 6.0F)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()
                    .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));

    private static RegistryObject<Block> registerBlockWithItem(String name, Supplier<Block> blockSupplier) {
        RegistryObject<Block> block = BLOCKS.register(name, blockSupplier);
        ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
        return block;
    }
}
