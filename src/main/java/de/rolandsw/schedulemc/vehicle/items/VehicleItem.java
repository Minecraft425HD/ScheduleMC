package de.rolandsw.schedulemc.vehicle.items;

import de.rolandsw.schedulemc.region.PlotManager;
import de.rolandsw.schedulemc.region.PlotRegion;
import de.rolandsw.schedulemc.vehicle.VehicleRegistry;
import de.rolandsw.schedulemc.vehicle.VehicleType;
import de.rolandsw.schedulemc.vehicle.entity.VehicleEntity;
import de.rolandsw.schedulemc.vehicle.vehicle.VehicleOwnershipTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Stellt das Fahrzeug auf den angeklickten Boden, Front in Blickrichtung. Das geht nur einmal: Aufgestellte
 * Fahrzeuge kann niemand wieder aufnehmen. Gekaufte Boote und Flugzeuge bringen Besitzer und Kennzeichen mit.
 */
public class VehicleItem extends Item {
    private static final String TAG_OWNER = "Owner";
    private static final String TAG_PLATE = "Plate";
    private static final String TAG_PAINT = "Paint";

    public final VehicleType type;

    public VehicleItem(VehicleType type, Properties properties) {
        super(properties);
        this.type = type;
    }

    /** Daten eines gekauften Fahrzeugs ins Item schreiben. */
    public static void setPurchaseData(ItemStack stack, UUID owner, String plate, int paint) {
        CompoundTag tag = stack.getOrCreateTag();
        tag.putUUID(TAG_OWNER, owner);
        tag.putString(TAG_PLATE, plate);
        tag.putInt(TAG_PAINT, paint);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        // Das Boot kommt über use() aufs Wasser
        if (type.kind == VehicleType.Kind.WATER) return InteractionResult.PASS;
        return place(context.getLevel(), context.getPlayer(), context.getItemInHand(), context.getClickLocation(), context.getRotation());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (type.kind != VehicleType.Kind.WATER) return InteractionResultHolder.pass(stack);
        BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.ANY);
        if (hit.getType() != HitResult.Type.BLOCK || !level.getFluidState(hit.getBlockPos()).is(FluidTags.WATER)) return InteractionResultHolder.pass(stack);
        return new InteractionResultHolder<>(place(level, player, stack, hit.getLocation().add(0, -VehicleType.BOAT_DRAUGHT, 0), player.getYRot()), stack);
    }

    private InteractionResult place(Level level, @Nullable Player player, ItemStack stack, Vec3 target, float yaw) {
        VehicleEntity vehicle = VehicleRegistry.entity(type).create(level);
        if (vehicle == null) return InteractionResult.FAIL;
        if (player != null) {
            // Lange Fahrzeuge so weit nach vorne rücken, dass der Spieler nicht im Weg steht
            Vec3 front = Vec3.directionFromRotation(0, yaw);
            double back = type.dimensions.hitbox().stream().mapToDouble(k -> k.z() + k.width() / 2).max().orElse(0);
            double missing = back + 0.7 - target.subtract(player.position()).dot(front);
            if (missing > 0) target = target.add(front.scale(missing));
        }
        vehicle.moveTo(target.x, target.y + 0.01, target.z, yaw, 0);
        if (!vehicle.hasRoom()) return InteractionResult.FAIL;
        // auf fremde Grundstücke stellt niemand Fahrzeuge (Straßen außerhalb bleiben erlaubt)
        if (player instanceof ServerPlayer serverPlayer && !serverPlayer.hasPermissions(2)) {
            PlotRegion plot = PlotManager.getPlotAt(BlockPos.containing(target));
            if (plot != null && plot.hasOwner() && !plot.hasAccess(serverPlayer.getUUID(), BlockPos.containing(target))) {
                serverPlayer.sendSystemMessage(Component.translatable("message.plot.no_rights_owner", plot.getOwnerName()));
                return InteractionResult.FAIL;
            }
        }
        if (!level.isClientSide) {
            prepare((ServerLevel) level, vehicle, player, stack);
            level.addFreshEntity(vehicle);
            level.gameEvent(player, GameEvent.ENTITY_PLACE, target);
            if (player == null || !player.getAbilities().instabuild) stack.shrink(1);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private void prepare(ServerLevel level, VehicleEntity vehicle, @Nullable Player player, ItemStack stack) {
        vehicle.fillNewVehicle();
        CompoundTag tag = stack.getTag();
        if (tag != null && tag.hasUUID(TAG_OWNER)) {
            vehicle.setOwnerId(tag.getUUID(TAG_OWNER));
            vehicle.setPlate(tag.getString(TAG_PLATE));
            vehicle.setPaintColor(tag.getInt(TAG_PAINT));
        } else if (player != null) {
            vehicle.setOwnerId(player.getUUID());
        }
        // jedes aufgestellte Fahrzeug trägt ein Kennzeichen; gekaufte bringen ihres mit
        if (type.isStateVehicle()) vehicle.setPlate(VehicleOwnershipTracker.get(level).nextStatePlate(type));
        else if (player != null && vehicle.getPlate().isEmpty()) vehicle.setPlate(VehicleOwnershipTracker.get(level).nextPlate(player));
    }
}
