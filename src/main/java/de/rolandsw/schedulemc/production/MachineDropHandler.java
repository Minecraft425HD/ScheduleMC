package de.rolandsw.schedulemc.production;

import de.rolandsw.schedulemc.ScheduleMC;
import de.rolandsw.schedulemc.production.blockentity.AbstractItemHandlerBlockEntity;
import de.rolandsw.schedulemc.tobacco.blockentity.AbstractDryingRackBlockEntity;
import de.rolandsw.schedulemc.tobacco.blockentity.AbstractPackagingTableBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.items.ItemStackHandler;

/** Gibt den Inhalt einer Maschine heraus, wenn ein Spieler sie abbaut. */
@Mod.EventBusSubscriber(modid = ScheduleMC.MOD_ID)
public final class MachineDropHandler {

    /** LOWEST: erst wenn der Grundstuecksschutz den Abbau nicht verboten hat. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof Level level) || level.isClientSide) {
            return;
        }
        BlockEntity be = level.getBlockEntity(event.getPos());
        // Mehrblock-Gestell und -Tisch droppen in Block.onRemove (der Abbau kann jeden Teil treffen)
        if (!(be instanceof AbstractItemHandlerBlockEntity machine)
            || be instanceof AbstractDryingRackBlockEntity
            || be instanceof AbstractPackagingTableBlockEntity) {
            return;
        }
        drop(level, event.getPos(), machine);
    }

    public static void drop(Level level, BlockPos pos, AbstractItemHandlerBlockEntity machine) {
        ItemStackHandler handler = machine.getItemHandler();
        if (handler == null) {
            return;
        }
        for (int slot = 0; slot < handler.getSlots(); slot++) {
            // Fermentationsfass: liefert je Entnahme nur eine Sorte, deshalb wiederholen
            for (int i = 0; i < 64; i++) {
                var taken = handler.extractItem(slot, 64, false);
                if (taken.isEmpty()) {
                    break;
                }
                Block.popResource(level, pos, taken);
            }
            // Waehrend der Verarbeitung gesperrte Zutaten
            var rest = handler.getStackInSlot(slot).copy();
            while (!rest.isEmpty()) {
                Block.popResource(level, pos, rest.split(rest.getMaxStackSize()));
            }
        }
    }

    private MachineDropHandler() {
    }
}
