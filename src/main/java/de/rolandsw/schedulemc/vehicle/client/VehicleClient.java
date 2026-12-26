package de.rolandsw.schedulemc.vehicle.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.rolandsw.schedulemc.config.ModConfigHandler;
import de.rolandsw.schedulemc.vehicle.Main;
import de.rolandsw.schedulemc.vehicle.TireSeasonType;
import de.rolandsw.schedulemc.vehicle.VehicleMenus;
import de.rolandsw.schedulemc.vehicle.VehicleRegistry;
import de.rolandsw.schedulemc.vehicle.VehicleType;
import de.rolandsw.schedulemc.vehicle.client.screen.TireChangeScreen;
import de.rolandsw.schedulemc.vehicle.client.screen.VehicleScreen;
import de.rolandsw.schedulemc.vehicle.entity.VehicleEntity;
import de.rolandsw.schedulemc.vehicle.network.VehicleNetwork;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

import java.lang.reflect.Method;

/** Darstellung, Tasten und Kamera der Fahrzeuge. */
public final class VehicleClient {
    private VehicleClient() {}

    @Mod.EventBusSubscriber(modid = Main.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        @SubscribeEvent
        public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
            for (VehicleType type : VehicleType.values())
                event.registerEntityRenderer(VehicleRegistry.entity(type), context -> new VehicleRenderer(context, type));
        }

        @SubscribeEvent
        public static void client(FMLClientSetupEvent event) {
            event.enqueueWork(() -> MenuScreens.register(VehicleMenus.VEHICLE.get(), VehicleScreen::new));
            VehicleEntity.clientEffects = VehicleEffects::tick;
            VehicleEntity.clientCrashReport = speed -> VehicleNetwork.CHANNEL.sendToServer(new VehicleNetwork.Crash(speed));
            VehicleNetwork.tireChangeScreen = message -> Minecraft.getInstance().setScreen(new TireChangeScreen(
                    message.vehicleId(), TireSeasonType.values()[message.season()], message.summerSwaps(), message.winterSwaps()));
        }
    }

    @Mod.EventBusSubscriber(modid = Main.MODID, value = Dist.CLIENT)
    public static final class Game {
        /** Camera.move ist geschützt */
        private static final Method MOVE_CAMERA = ObfuscationReflectionHelper.findMethod(Camera.class, "m_90568_", double.class, double.class, double.class);

        private static LivingEntity tilted;
        private static boolean starterDown;
        private static boolean wasRiding;

        /** Insassen neigen sich mit dem Fahrzeug (Wheelie, Flugzeug). */
        @SubscribeEvent(priority = EventPriority.LOWEST)
        public static void beforeRider(RenderLivingEvent.Pre<?, ?> event) {
            if (!(event.getEntity().getVehicle() instanceof VehicleEntity vehicle)) return;
            float pitch = vehicle.pitch(event.getPartialTick()), roll = vehicle.roll(event.getPartialTick());
            if (pitch == 0 && roll == 0) return;
            float yaw = 180 - Mth.rotLerp(event.getPartialTick(), vehicle.yRotO, vehicle.getYRot());
            tilted = event.getEntity();
            PoseStack pose = event.getPoseStack();
            pose.pushPose();
            pose.translate(0, VehicleEntity.SEAT_DEPTH, 0);
            pose.mulPose(Axis.YP.rotationDegrees(yaw));
            pose.mulPose(Axis.XP.rotationDegrees(pitch));
            pose.mulPose(Axis.ZP.rotationDegrees(roll));
            pose.mulPose(Axis.YP.rotationDegrees(-yaw));
            pose.translate(0, -VehicleEntity.SEAT_DEPTH, 0);
        }

        @SubscribeEvent
        public static void afterRider(RenderLivingEvent.Post<?, ?> event) {
            if (tilted != event.getEntity()) return;
            tilted = null;
            event.getPoseStack().popPose();
        }

        /** Außenkamera bei langen Fahrzeugen weiter weg, sonst steckt sie im Heck. */
        @SubscribeEvent
        public static void camera(ViewportEvent.ComputeCameraAngles event) {
            if (!event.getCamera().isDetached() || !(event.getCamera().getEntity().getVehicle() instanceof VehicleEntity vehicle)) return;
            double zoom = ModConfigHandler.VEHICLE_CLIENT.vehicleZoom.get();
            double further = Math.max(0, vehicle.type.dimensions.length() * 0.95 - 2.5 + (zoom - 6) * 0.5);
            Vec3 from = event.getCamera().getPosition();
            Vec3 back = new Vec3(event.getCamera().getLookVector()).scale(-1);
            HitResult hit = vehicle.level().clip(new ClipContext(from, from.add(back.scale(further + 0.3)), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, vehicle));
            if (hit.getType() != HitResult.Type.MISS) further = Math.max(0, hit.getLocation().distanceTo(from) - 0.3);
            try {
                MOVE_CAMERA.invoke(event.getCamera(), -further, 0.0, 0.0);
            } catch (ReflectiveOperationException error) {
                throw new IllegalStateException(error);
            }
        }

        /** Beim Fahren keine Hand zeigen, sie würde die Scheibe verdecken. */
        @SubscribeEvent
        public static void hand(RenderHandEvent event) {
            LocalPlayer player = Minecraft.getInstance().player;
            if (player != null && player.getVehicle() instanceof VehicleEntity vehicle && vehicle.getDriver() == player) event.setCanceled(true);
        }

        /** Tasten des Fahrers weitergeben, beim Einsteigen Außenansicht. */
        @SubscribeEvent
        public static void tick(TickEvent.PlayerTickEvent event) {
            Minecraft mc = Minecraft.getInstance();
            if (event.phase != TickEvent.Phase.START || !(event.player instanceof LocalPlayer player) || player != mc.player) return;
            VehicleEntity vehicle = player.getVehicle() instanceof VehicleEntity v ? v : null;
            if ((vehicle != null) != wasRiding && ModConfigHandler.VEHICLE_CLIENT.thirdPersonEnter.get()) {
                mc.options.setCameraType(vehicle != null ? CameraType.THIRD_PERSON_BACK : CameraType.FIRST_PERSON);
            }
            wasRiding = vehicle != null;

            boolean driving = vehicle != null && vehicle.getDriver() == player;
            boolean starter = driving && Main.START_KEY != null && Main.START_KEY.isDown();
            if (starter != starterDown) {
                starterDown = starter;
                VehicleNetwork.CHANNEL.sendToServer(new VehicleNetwork.Starter(starter));
            }
            while (Main.HORN_KEY != null && Main.HORN_KEY.consumeClick()) {
                if (driving) VehicleNetwork.CHANNEL.sendToServer(new VehicleNetwork.Horn());
            }
            while (Main.VEHICLE_GUI_KEY != null && Main.VEHICLE_GUI_KEY.consumeClick()) {
                if (vehicle != null) VehicleNetwork.CHANNEL.sendToServer(new VehicleNetwork.OpenMenu());
            }
            if (driving) {
                vehicle.setInput(player.input.forwardImpulse, player.input.leftImpulse,
                        player.input.jumping ? 1 : mc.options.keySprint.isDown() ? -1 : 0);
            }
        }
    }
}
