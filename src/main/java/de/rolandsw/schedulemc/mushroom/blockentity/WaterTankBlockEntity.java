package de.rolandsw.schedulemc.mushroom.blockentity;

import net.minecraft.world.item.ItemStack;
import de.rolandsw.schedulemc.production.machine.FedMachine;
import java.util.List;
import net.minecraft.network.chat.Component;
import de.rolandsw.schedulemc.production.blockentity.PlantPotBlockEntity;
import de.rolandsw.schedulemc.utility.IUtilityConsumer;
import de.rolandsw.schedulemc.utility.UtilityEventHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import de.rolandsw.schedulemc.utility.PlotUtilityManager;

/**
 * WaterTank-BlockEntity - gibt automatisch Wasser an benachbarte Töpfe
 */
public class WaterTankBlockEntity extends BlockEntity implements IUtilityConsumer, FedMachine {

    private boolean lastActiveState = false;
    private static final int MAX_WATER = 10000; // 10 Eimer
    private static final int WATER_PER_TICK = 1; // Wasser pro Tick an Topf

    private int waterLevel = 0;
    private int tickCounter = 0;

    public WaterTankBlockEntity(BlockPos pos, BlockState state) {
        super(MushroomBlockEntities.WATER_TANK.get(), pos, state);
    }

    public void tick() {
        if (level == null || level.isClientSide) return;
        if (!PlotUtilityManager.areUtilitiesEnabled(getBlockPos())) return;

        tickCounter++;

        // Nur alle 10 Ticks bewässern
        if (tickCounter < 10) return;
        tickCounter = 0;

        // Finde benachbarten Topf zum Bewässern (nur wenn Wasser vorhanden)
        if (waterLevel > 0) {
            waterNeighborPot();
        }

        // Utility-Status immer prüfen – auch wenn kein Wasser (damit Zustandsübergang gemeldet wird)
        boolean currentActive = isActivelyConsuming();
        if (currentActive != lastActiveState) {
            lastActiveState = currentActive;
            UtilityEventHandler.reportBlockEntityActivity(this, currentActive);
        }
    }

    /**
     * Bewässert einen benachbarten Topf
     */
    private void waterNeighborPot() {
        if (level == null || waterLevel <= 0) return;

        // Prüfe alle horizontalen Nachbarn
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            BlockPos neighborPos = worldPosition.relative(dir);
            BlockEntity be = level.getBlockEntity(neighborPos);

            if (be instanceof PlantPotBlockEntity potBE) {
                var potData = potBE.getPotData();

                // Nur bewässern wenn Topf nicht voll ist
                if (potData.getWaterLevel() < potData.getMaxWater()) {
                    int toAdd = Math.min(WATER_PER_TICK, waterLevel);
                    potData.addWater(toAdd);
                    waterLevel -= toAdd;
                    potBE.setChanged();
                    setChanged();

                    // Nur einen Topf pro Tick bewässern
                    return;
                }
            }
        }
    }

    /**
     * Fügt Wasser hinzu
     */
    public int addWater(int amount) {
        int toAdd = Math.min(amount, MAX_WATER - waterLevel);
        waterLevel += toAdd;
        setChanged();
        return toAdd;
    }

    /**
     * Entfernt Wasser
     */
    public int removeWater(int amount) {
        int toRemove = Math.min(amount, waterLevel);
        waterLevel -= toRemove;
        setChanged();
        return toRemove;
    }

    public int getWaterLevel() {
        return waterLevel;
    }

    public int getMaxWater() {
        return MAX_WATER;
    }

    @Override
    public boolean isActivelyConsuming() {
        // Tank verbraucht Wasser, wenn er Wasser hat (kann dann bewässern)
        return waterLevel > 0;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("WaterLevel", waterLevel);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        waterLevel = tag.getInt("WaterLevel");
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag);
        return tag;
    }

    // ── Bedienung ueber das Maschinenfenster ──

    @Override
    public List<FedMachine.Input> inputs() {
        return List.of(
            new FedMachine.Input("gui.machine.slot.water",
                s -> s.is(net.minecraft.world.item.Items.WATER_BUCKET) || s.is(net.minecraft.world.item.Items.BUCKET),
                this::useBucket, () -> ItemStack.EMPTY));
    }

    @Override
    public boolean hasOutputSlot() {
        return false;
    }

    @Override
    public int[] values() {
        return new int[]{FedMachine.permille((float) waterLevel / MAX_WATER), waterLevel};
    }

    /** A water bucket fills the tank, an empty bucket takes water out of it. */
    private ItemStack useBucket(ItemStack carried, net.minecraft.world.entity.player.Player player, boolean onlyOne) {
        boolean filling = carried.is(net.minecraft.world.item.Items.WATER_BUCKET);
        if (filling ? waterLevel > MAX_WATER - 1000 : waterLevel < 1000) {
            return carried;
        }
        if (filling) {
            addWater(1000);
        } else {
            removeWater(1000);
        }
        if (player.isCreative()) {
            return carried;
        }
        ItemStack result = new ItemStack(filling ? net.minecraft.world.item.Items.BUCKET
            : net.minecraft.world.item.Items.WATER_BUCKET);
        if (carried.getCount() == 1) {
            return result;
        }
        carried.shrink(1);
        if (!player.getInventory().add(result)) {
            player.drop(result, false);
        }
        return carried;
    }

    @Override
    public List<Component> lines(int[] values) {
        return List.of(Component.translatable("gui.machine.water", values[1], MAX_WATER),
            Component.translatable("gui.machine.water_hint"));
    }
}
