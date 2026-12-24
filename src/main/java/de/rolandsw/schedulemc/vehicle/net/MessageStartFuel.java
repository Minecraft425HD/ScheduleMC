package de.rolandsw.schedulemc.vehicle.net;

import de.rolandsw.schedulemc.vehicle.blocks.tileentity.TileEntityFuelStation;
import de.maxhenkel.corelib.net.Message;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.network.NetworkEvent;

public class MessageStartFuel implements Message<MessageStartFuel> {

    private boolean start;
    private BlockPos pos;

    public MessageStartFuel() {
    }

    public MessageStartFuel(BlockPos pos, boolean start) {
        this.pos = pos;
        this.start = start;
    }

    @Override
    public Dist getExecutingSide() {
        return Dist.DEDICATED_SERVER;
    }

    @Override
    public void executeServerSide(NetworkEvent.Context context) {
        BlockEntity te = de.rolandsw.schedulemc.util.PacketHandler.loadedBlockEntity(context.getSender().level(), pos);

        if (te instanceof TileEntityFuelStation && context.getSender().distanceToSqr(pos.getCenter()) <= 64) {
            TileEntityFuelStation tank = (TileEntityFuelStation) te;

            // Wenn STOP gedrückt wird, erstelle sofort die Rechnung
            if (!start && tank.isFueling()) {
                tank.finalizeFuelingSession();
            }

            tank.setFueling(start);
            tank.synchronize();
        }
    }

    @Override
    public MessageStartFuel fromBytes(FriendlyByteBuf buf) {
        this.start = buf.readBoolean();
        this.pos = buf.readBlockPos();
        return this;
    }

    @Override
    public void toBytes(FriendlyByteBuf buf) {
        buf.writeBoolean(start);
        buf.writeBlockPos(pos);
    }

}
