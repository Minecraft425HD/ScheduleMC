package de.rolandsw.schedulemc.mdma.blocks;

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
 * Registrierung aller MDMA-Blöcke
 */
public class MDMABlocks {

    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, ScheduleMC.MOD_ID);

    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, ScheduleMC.MOD_ID);

    // ═══════════════════════════════════════════════════════════
    // REAKTIONS-KESSEL (Schritt 1)
    // ═══════════════════════════════════════════════════════════

    public static final RegistryObject<Block> REACTION_KETTLE = registerBlockWithItem(
            "reaction_kettle",
            () -> new ReactionKettleBlock(
                    BlockBehaviour.Properties.of()
                            .strength(3.5f)
                            .sound(SoundType.METAL)
                            .noOcclusion()
            .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)
                            .lightLevel(state -> state.getValue(ReactionKettleBlock.LIT) ? 4 : 0)
            )
    );

    // ═══════════════════════════════════════════════════════════
    // TROCKNUNGS-OFEN (Schritt 2)
    // ═══════════════════════════════════════════════════════════

    public static final RegistryObject<Block> DRYING_OVEN = registerBlockWithItem(
            "drying_oven",
            () -> new DryingOvenBlock(
                    BlockBehaviour.Properties.of()
                            .strength(3.5f)
                            .sound(SoundType.METAL)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT) ? 8 : 0)
                            .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)
            )
    );

    // ═══════════════════════════════════════════════════════════
    // PILLEN-PRESSE (Schritt 3) - Mit Timing-Minigame!
    // ═══════════════════════════════════════════════════════════

    public static final RegistryObject<Block> PILL_PRESS = registerBlockWithItem(
            "pill_press",
            () -> new PillPressBlock(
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
