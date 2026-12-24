package de.rolandsw.schedulemc.vehicle.events;
import de.rolandsw.schedulemc.util.EventHelper;
import de.rolandsw.schedulemc.config.ModConfigHandler;

import de.rolandsw.schedulemc.vehicle.entity.vehicle.base.EntityGenericVehicle;
import de.rolandsw.schedulemc.vehicle.entity.vehicle.base.EntityVehicleBase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.event.RenderTooltipEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

@OnlyIn(Dist.CLIENT)
public class RenderEvents {

    private static final Minecraft mc = Minecraft.getInstance();

    @SubscribeEvent
    public void onRender(ViewportEvent.ComputeCameraAngles evt) {
        EventHelper.handleEvent(() -> {
            // DISABLED: Camera.move() and getMaxZoom() are private/protected in 1.20.1
            // This feature provided custom camera zoom when riding vehicles, but is not critical
            /* DISABLED DUE TO API CHANGE IN 1.20.1
            if (getVehicle() != null && !mc.options.getCameraType().isFirstPerson()) {
                evt.getCamera().move(-evt.getCamera().getMaxZoom(ModConfigHandler.VEHICLE_CLIENT.vehicleZoom.get() - 4D), 0D, 0D);
            }
            */
        }, "onRender");
    }

    @SubscribeEvent
    public void onRender(InputEvent.MouseScrollingEvent evt) {
        EventHelper.handleEvent(() -> {
            if (getVehicle() != null && !mc.options.getCameraType().isFirstPerson()) {
                // Keep hotbar scrolling available while driving in 3rd person.
                // Optional zoom control is still possible with CTRL + mouse wheel.
                if (!Screen.hasControlDown()) {
                    return;
                }
                ModConfigHandler.VEHICLE_CLIENT.vehicleZoom.set(Math.max(1D, Math.min(20D, ModConfigHandler.VEHICLE_CLIENT.vehicleZoom.get() - evt.getScrollDelta())));
                ModConfigHandler.VEHICLE_CLIENT.vehicleZoom.save();
                evt.setCanceled(true);
            }
        }, "onRender");
    }

    private static EntityGenericVehicle getVehicle() {
        if (mc.player == null) {
            return null;
        }
        Entity e = mc.player.getVehicle();
        if (e instanceof EntityGenericVehicle) {
            return (EntityGenericVehicle) e;
        }
        return null;
    }

    @SubscribeEvent
    public void renderToolTip(RenderTooltipEvent.Pre event) {
        EventHelper.handleEvent(() -> {
            ItemStack stack = event.getItemStack();

            if (!stack.hasTag()) {
                return;
            }
            CompoundTag compound = stack.getTag();
            if (!compound.contains("trading_item") && !compound.getBoolean("trading_item")) {
                return;
            }
            event.setCanceled(true);
        }, "renderToolTip");
    }

    @SubscribeEvent
    public void renderPlayerPre(RenderPlayerEvent.Pre event) {
        EventHelper.handleEvent(() -> {
            // der gezeichnete Spieler zaehlt, nicht der eigene
            if (event.getEntity().getVehicle() instanceof EntityGenericVehicle vehicle) {
                event.getPoseStack().pushPose();
                event.getPoseStack().scale(EntityVehicleBase.SCALE_FACTOR, EntityVehicleBase.SCALE_FACTOR, EntityVehicleBase.SCALE_FACTOR);
                event.getPoseStack().translate(0D, (event.getEntity().getBbHeight() - (event.getEntity().getBbHeight() * EntityVehicleBase.SCALE_FACTOR)) / 1.5D + vehicle.getPlayerYOffset(), 0D);
            }
        }, "renderPlayerPre");
    }

    @SubscribeEvent
    public void renderPlayerPost(RenderPlayerEvent.Post event) {
        EventHelper.handleEvent(() -> {
            if (event.getEntity().getVehicle() instanceof EntityGenericVehicle) {
                event.getPoseStack().popPose();
            }
        }, "renderPlayerPost");
    }

}
