package de.rolandsw.schedulemc.npc.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import de.rolandsw.schedulemc.ScheduleMC;
import de.rolandsw.schedulemc.npc.client.model.CustomNPCModel;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Renderer für Custom NPCs mit Player-Skin Support
 * OPTIMIERT: Cached ResourceLocations für bessere Performance
 */
@OnlyIn(Dist.CLIENT)
public class CustomNPCRenderer extends MobRenderer<CustomNPCEntity, CustomNPCModel> {

    // Cached ResourceLocations (Performance-Optimierung)
    private static final ResourceLocation DEFAULT_SKIN =
        ResourceLocation.fromNamespaceAndPath(ScheduleMC.MOD_ID, "textures/entity/npc/default.png");
    private static final ResourceLocation POLICE_SKIN =
        ResourceLocation.fromNamespaceAndPath(ScheduleMC.MOD_ID, "textures/entity/npc/police_officer.png");
    private static final ResourceLocation STEVE_SKIN =
        ResourceLocation.fromNamespaceAndPath("minecraft", "textures/entity/player/wide/steve.png");
    private static final ResourceLocation ALEX_SKIN =
        ResourceLocation.fromNamespaceAndPath("minecraft", "textures/entity/player/slim/alex.png");

    // Cache für Custom Skins (verhindert wiederholtes Laden)
    private static final Map<String, ResourceLocation> customSkinCache = new ConcurrentHashMap<>();

    public CustomNPCRenderer(EntityRendererProvider.Context context) {
        super(context, new CustomNPCModel(context.bakeLayer(CustomNPCModel.LAYER_LOCATION)), 0.5F);
        this.addLayer(new NPCHeldItemLayer(this)); // Waffe in der Hand (Polizei im Kampf)
    }

    @Override
    public ResourceLocation getTextureLocation(CustomNPCEntity entity) {
        String skinFileName = entity.getSkinFileName();

        // Prüfe auf Standard-Minecraft-Skins (gecached)
        if ("steve".equals(skinFileName)) {
            return STEVE_SKIN;
        } else if ("alex".equals(skinFileName)) {
            return ALEX_SKIN;
        }

        // Prüfe, ob es ein Custom Skin ist (endet mit .png)
        ResourceLocation skin = skinFileName.endsWith(".png") && !"default.png".equals(skinFileName)
            // Lade den Custom Skin dynamisch (mit Cache)
            ? customSkinCache.computeIfAbsent(skinFileName, CustomSkinManager::loadCustomSkin)
            : DEFAULT_SKIN;

        // Polizisten ohne eigenen Skin tragen Uniform
        if (DEFAULT_SKIN.equals(skin) && entity.getNpcType() == de.rolandsw.schedulemc.npc.data.NPCType.POLICE) {
            return POLICE_SKIN;
        }
        return skin;
    }

    @Override
    public void render(CustomNPCEntity entity, float entityYaw, float partialTicks,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        if (entity.isDriving()) {
            NPCCar.draw(entity, partialTicks, poseStack, buffer, packedLight);
            net.minecraft.world.phys.Vec3 seat = NPCCar.seatOffset(entity);
            poseStack.pushPose();
            poseStack.translate(seat.x, seat.y, seat.z);
            super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
            poseStack.popPose();
        } else {
            super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
        }
        de.rolandsw.schedulemc.npc.overhead.NPCOverheadRenderer.render(entity, poseStack, buffer, packedLight);
    }

    /** Beim Fahren sitzt der NPC in Fahrtrichtung, auch wenn sein Körper noch anders gedreht ist. */
    @Override
    protected void setupRotations(CustomNPCEntity entity, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTicks) {
        super.setupRotations(entity, poseStack, ageInTicks, entity.isDriving() ? entity.getVehicleYaw() : rotationYaw, partialTicks);
    }

    @Override
    protected boolean shouldShowName(CustomNPCEntity entity) {
        return true; // Name immer anzeigen
    }
}
