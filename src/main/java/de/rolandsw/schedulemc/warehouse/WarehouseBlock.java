package de.rolandsw.schedulemc.warehouse;

import de.rolandsw.schedulemc.region.PlotManager;
import de.rolandsw.schedulemc.region.PlotRegion;
import de.rolandsw.schedulemc.warehouse.menu.WarehouseMenu;
import de.rolandsw.schedulemc.production.multiblock.MultiblockMachineBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.Nullable;

/**
 * Warehouse Block - Physischer Block für Warehouse-System
 *
 * Nur Admins können interagieren
 */
public class WarehouseBlock extends MultiblockMachineBlock {

    /** Regal: 3 Bloecke breit, 3 hoch, 2 tief. */
    public WarehouseBlock(Properties properties) {
        super(properties, 3, 3, 2, new double[][]{{0, 0, 0.5, 48, 48, 31.5}});
    }

    @Override
    protected boolean hasSplitModel() {
        return true;
    }

    @Override
    protected boolean needsPower() {
        return false;
    }

    // === BLOCK ENTITY ===

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new WarehouseBlockEntity(pos, state);
    }

    /**
     * Wird aufgerufen, wenn der Block platziert wird
     * Setzt automatisch die Shop-ID, wenn Warehouse in einem Shop-Plot platziert wird
     */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);

        if (!level.isClientSide && level instanceof ServerLevel serverLevel) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof WarehouseBlockEntity warehouse) {
                // Initialize warehouse with current game time
                warehouse.initializeOnPlace(level);

                // Register with WarehouseManager for global delivery system
                WarehouseManager.registerWarehouse(serverLevel, pos);

                // Prüfe ob Warehouse in einem Plot liegt
                PlotRegion plot = PlotManager.getPlotAt(pos);
                // Auch auf Grundstuecken, die einem Spieler gehoeren (Spielerladen)
                if (plot != null && (plot.getType().isShop() || plot.getType().isTowingYard()
                        || plot.getOwnerUUID() != null && !plot.getOwnerUUID().isEmpty())) {
                    // Setze Shop-ID automatisch auf Plot-ID (auch für Towing Yards)
                    warehouse.setShopId(plot.getPlotId());

                    // Erstelle ShopAccount wenn noch nicht vorhanden
                    de.rolandsw.schedulemc.economy.ShopAccountManager.getOrCreateAccount(plot.getPlotId());

                    // Setze Warehouse-Position im Plot (wichtig für Towing Yards)
                    plot.setWarehouseLocation(pos);
                    de.rolandsw.schedulemc.region.PlotManager.markDirty();

                    if (placer instanceof Player player) {
                        player.displayClientMessage(
                            Component.translatable("message.warehouse.linked_to_plot", plot.getPlotId()),
                            true
                        );
                    }
                }
            }
        }
    }

    /** Liefert true, solange Ware im Lager liegt (dann sind die Kisten zu sehen). */
    @Override
    protected boolean tickMachine(BlockEntity machine) {
        if (machine instanceof WarehouseBlockEntity warehouse && warehouse.getLevel() != null) {
            WarehouseBlockEntity.tick(warehouse.getLevel(), warehouse.getBlockPos(), warehouse.getBlockState(), warehouse);
            return warehouse.getTotalItems() > 0;
        }
        return false;
    }

    // === INTERACTION ===

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos clicked, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        BlockPos pos = masterPos(clicked, state);

        // Besitzer verwalten ihren Laden, Admins das Lager (Admins mit eigenem Laden: schleichen)
        if (player instanceof ServerPlayer serverPlayer) {
            if (level.getBlockEntity(pos) instanceof WarehouseBlockEntity shop
                    && !(serverPlayer.isShiftKeyDown() && serverPlayer.hasPermissions(2))
                    && de.rolandsw.schedulemc.delivery.PlayerShopManager.canManage(serverPlayer, shop)) {
                de.rolandsw.schedulemc.delivery.PlayerShopManager.openScreen(serverPlayer, shop);
                return InteractionResult.SUCCESS;
            }
            if (!serverPlayer.hasPermissions(2)) {
                player.displayClientMessage(
                    Component.translatable("message.warehouse.admin_only"),
                    true
                );
                return InteractionResult.FAIL;
            }

            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof WarehouseBlockEntity warehouse) {
                // Öffne GUI
                NetworkHooks.openScreen(serverPlayer, new MenuProvider() {
                    @Override
                    public Component getDisplayName() {
                        return Component.translatable("gui.warehouse.title");
                    }

                    @Override
                    public AbstractContainerMenu createMenu(int id, Inventory playerInventory, Player player) {
                        return new WarehouseMenu(id, playerInventory, warehouse, pos);
                    }
                }, pos);
            }
        }

        return InteractionResult.SUCCESS;
    }

    // === BLOCK REMOVAL ===

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock())) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof WarehouseBlockEntity warehouse) {
                if (!level.isClientSide) {
                    // Items aus allen Slots auf den Boden fallen lassen
                    for (WarehouseSlot slot : warehouse.getSlots()) {
                        Item item = slot.getAllowedItem();
                        int stock = slot.getStock();
                        if (item != null && stock > 0) {
                            int maxStackSize = item.getMaxStackSize();
                            while (stock > 0) {
                                int dropCount = Math.min(stock, maxStackSize);
                                Block.popResource(level, pos, new ItemStack(item, dropCount));
                                stock -= dropCount;
                            }
                        }
                    }

                    // Unregister from WarehouseManager
                    if (level instanceof ServerLevel serverLevel) {
                        WarehouseManager.unregisterWarehouse(serverLevel, pos);
                    }
                }
            }
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }
}
