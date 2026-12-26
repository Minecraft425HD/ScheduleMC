package de.rolandsw.schedulemc.delivery;

import de.rolandsw.schedulemc.region.PlotManager;
import de.rolandsw.schedulemc.region.PlotRegion;
import de.rolandsw.schedulemc.util.Tx;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Markiert auf dem eigenen Warengrundstueck einen Lieferparkplatz.
 * Schleichen + Rechtsklick entfernt ihn wieder.
 */
public class DeliverySpotItem extends Item {

    public DeliverySpotItem() {
        super(new Item.Properties().stacksTo(1));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!(context.getPlayer() instanceof ServerPlayer player)) return InteractionResult.SUCCESS;
        BlockPos pos = context.getClickedPos().above();
        PlotRegion plot = PlotManager.getPlotAt(context.getClickedPos());
        if (plot == null) plot = PlotManager.getPlotAt(pos);
        player.sendSystemMessage(toggle(player, plot, pos));
        return InteractionResult.SUCCESS;
    }

    private Component toggle(ServerPlayer player, @Nullable PlotRegion plot, BlockPos pos) {
        if (plot == null || !DeliveryManager.isOwner(plot, player.getUUID()) && !player.hasPermissions(2)) {
            return Tx.c("§cParking spots can only be set on your own plot.");
        }
        List<BlockPos> spots = plot.getDeliverySpots();
        if (player.isShiftKeyDown()) {
            // Auch ein Klick auf den Parkplatz selbst (Fass oder Boden darunter) zaehlt
            if (spots.remove(pos) || spots.remove(pos.below())) {
                PlotManager.markDirty();
                return Tx.c("§eDelivery parking spot removed (%s/%s).", spots.size(), DeliveryManager.maxSpots(plot));
            }
            return Tx.c("§7There is no delivery parking spot here.");
        }
        if (!DeliveryManager.isWarehousePlot(player.serverLevel(), plot)) {
            return Tx.c("§cThis plot has no warehouse. Place a warehouse block on it first.");
        }
        if (spots.contains(pos)) return Tx.c("§7There already is a delivery parking spot here.");
        int max = DeliveryManager.maxSpots(plot);
        if (spots.size() >= max) {
            return Tx.c("§cThis warehouse plot can only have %s delivery parking spot(s).", max);
        }
        spots.add(pos);
        PlotManager.markDirty();
        return Tx.c("§aDelivery parking spot added (%s/%s).", spots.size(), max);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Tx.c("§7Right-click: add a delivery parking spot"));
        tooltip.add(Tx.c("§7Sneak + right-click: remove it"));
    }
}
