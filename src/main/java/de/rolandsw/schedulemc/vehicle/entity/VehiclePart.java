package de.rolandsw.schedulemc.vehicle.entity;

import de.rolandsw.schedulemc.vehicle.VehicleDimensions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.entity.PartEntity;

/** Ein Kasten der Hitbox. Zusammen folgen sie der Form des Fahrzeugs, eine einzelne Entity-Hitbox ist immer quadratisch. */
public class VehiclePart extends PartEntity<VehicleEntity> {
    private final EntityDimensions size;

    public VehiclePart(VehicleEntity vehicle, VehicleDimensions.Box box) {
        super(vehicle);
        this.size = EntityDimensions.scalable((float) box.width(), (float) box.height());
        this.refreshDimensions();
    }

    @Override protected void defineSynchedData() {}
    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
    @Override public boolean isPickable() { return true; }
    /** Spieler und Tiere stoßen an und können auf Haube und Dach stehen. */
    @Override public boolean canBeCollidedWith() { return !getParent().isRemoved(); }
    @Override public boolean shouldBeSaved() { return false; }
    @Override public EntityDimensions getDimensions(Pose pose) { return size; }
    @Override public boolean is(Entity other) { return this == other || getParent() == other; }
    @Override public ItemStack getPickResult() { return getParent().getPickResult(); }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        return getParent().interact(player, hand);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return getParent().hurt(source, amount);
    }
}
