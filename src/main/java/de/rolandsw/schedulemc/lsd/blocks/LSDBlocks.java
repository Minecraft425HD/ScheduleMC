package de.rolandsw.schedulemc.lsd.blocks;

import de.rolandsw.schedulemc.ScheduleMC;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.function.Supplier;

/**
 * Registrierung aller LSD-Blöcke
 */
public class LSDBlocks {

    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, ScheduleMC.MOD_ID);

    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, ScheduleMC.MOD_ID);

    // ═══════════════════════════════════════════════════════════
    // FERMENTATIONS-TANK (Schritt 1)
    // ═══════════════════════════════════════════════════════════

    public static final RegistryObject<Block> FERMENTATION_TANK = registerBlockWithItem(
            "fermentation_tank",
            () -> new FermentationTankBlock(
                    BlockBehaviour.Properties.of()
                            .strength(3.0f)
                            .sound(SoundType.GLASS)
                            .noOcclusion()
                            .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)
            )
    );

    // ═══════════════════════════════════════════════════════════
    // DESTILLATIONS-APPARAT (Schritt 2)
    // ═══════════════════════════════════════════════════════════

    public static final RegistryObject<Block> DISTILLATION_APPARATUS = registerBlockWithItem(
            "distillation_apparatus",
            () -> new DistillationApparatusBlock(
                    BlockBehaviour.Properties.of()
                            .strength(3.0f)
                            .sound(SoundType.GLASS)
                            .noOcclusion()
                            .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)
                            .lightLevel(state -> 6)
            )
    );

    // ═══════════════════════════════════════════════════════════
    // MIKRO-DOSIERER (Schritt 3) - Mit GUI
    // ═══════════════════════════════════════════════════════════

    public static final RegistryObject<Block> MICRO_DOSER = registerBlockWithItem(
            "micro_doser",
            () -> new MicroDoserBlock(
                    BlockBehaviour.Properties.of()
                            .strength(3.5f)
                            .sound(SoundType.METAL)
                            .noOcclusion()
                            .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)
            )
    );

    // ═══════════════════════════════════════════════════════════
    // PERFORATIONS-PRESSE (Schritt 4 - Final)
    // ═══════════════════════════════════════════════════════════

    public static final RegistryObject<Block> PERFORATION_PRESS = registerBlockWithItem(
            "perforation_press",
            () -> new PerforationPressBlock(
                    BlockBehaviour.Properties.of()
                            .strength(4.0f)
                            .sound(SoundType.METAL)
                            .noOcclusion()
                            .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)
            )
    );

    private static <T extends Block> RegistryObject<T> registerBlockWithItem(String name, Supplier<T> block) {
        RegistryObject<T> registeredBlock = BLOCKS.register(name, block);
        ITEMS.register(name, () -> new BlockItem(registeredBlock.get(), new Item.Properties()));
        return registeredBlock;
    }
}
