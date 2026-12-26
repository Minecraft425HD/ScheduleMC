package de.rolandsw.schedulemc.weapon.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.rolandsw.schedulemc.weapon.entity.WeaponBulletEntity;
import de.rolandsw.schedulemc.weapon.item.WeaponItems;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/** Zeichnet Geschosse als Leuchtspur: ein gluehender Kern mit weicherem Schein, je nach Munitionsart. */
@OnlyIn(Dist.CLIENT)
public class WeaponBulletRenderer extends EntityRenderer<WeaponBulletEntity> {

    /** Farbe, Laenge und Dicke der Spur. */
    private record Trail(int red, int green, int blue, int alpha, float length, float width) {
    }

    private static final Trail STANDARD = new Trail(255, 215, 120, 170, 1.1F, 0.018F);
    private static final Trail ARMOR_PIERCING = new Trail(170, 215, 255, 190, 1.6F, 0.016F);
    private static final Trail TRACER = new Trail(255, 70, 30, 235, 3.2F, 0.035F);
    private static final Trail RUBBER = new Trail(45, 45, 50, 255, 0.45F, 0.04F);

    public WeaponBulletRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    private static Trail trailOf(String ammoTypeId) {
        if (WeaponItems.AMMO_TRACER.get().getDescriptionId().equals(ammoTypeId)) return TRACER;
        if (WeaponItems.AMMO_AP.get().getDescriptionId().equals(ammoTypeId)) return ARMOR_PIERCING;
        if (WeaponItems.AMMO_RUBBER.get().getDescriptionId().equals(ammoTypeId)) return RUBBER;
        return STANDARD;
    }

    @Override
    public void render(WeaponBulletEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        Vec3 delta = entity.getDeltaMovement();
        double speed = delta.length();
        if (speed < 0.001) return;

        Trail trail = trailOf(entity.getAmmoTypeId());
        Vec3 dir = delta.normalize();
        // Die Spur waechst aus der Muendung heraus, statt hinter dem Schuetzen zu beginnen
        float travelled = (float) (speed * (entity.tickCount + partialTick));
        float length = Math.min(trail.length, Math.max(0.0F, travelled - 1.2F));
        if (length <= 0.0F) return;
        Vec3 back = dir.scale(-length);

        // Gummigeschosse gluehen nicht: deckend zeichnen, sonst waere Dunkles unsichtbar
        VertexConsumer buf = bufferSource.getBuffer(trail == RUBBER ? RenderType.debugQuads() : RenderType.lightning());
        streak(buf, poseStack, dir, back, trail.width, trail, trail.alpha);
        if (trail != RUBBER) streak(buf, poseStack, dir, back.scale(0.7), trail.width * 2.4F, trail, trail.alpha / 4);
    }

    /** Zwei gekreuzte, von beiden Seiten sichtbare Flaechen, die nach hinten auslaufen. */
    private void streak(VertexConsumer buf, PoseStack ps, Vec3 dir, Vec3 back, float halfWidth, Trail trail, int alpha) {
        Vec3 arbitrary = Math.abs(dir.y) < 0.9 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0);
        Vec3 right = dir.cross(arbitrary).normalize();
        Vec3 up = dir.cross(right).normalize();
        for (Vec3 side : new Vec3[]{right.scale(halfWidth), up.scale(halfWidth)}) {
            Vec3 frontLeft = side;
            Vec3 frontRight = side.scale(-1);
            Vec3 backLeft = back.add(side.scale(0.3));
            Vec3 backRight = back.add(side.scale(-0.3));
            vertex(buf, ps, backLeft, trail, 0);
            vertex(buf, ps, frontLeft, trail, alpha);
            vertex(buf, ps, frontRight, trail, alpha);
            vertex(buf, ps, backRight, trail, 0);
            vertex(buf, ps, backRight, trail, 0);
            vertex(buf, ps, frontRight, trail, alpha);
            vertex(buf, ps, frontLeft, trail, alpha);
            vertex(buf, ps, backLeft, trail, 0);
        }
    }

    private void vertex(VertexConsumer buf, PoseStack ps, Vec3 pos, Trail trail, int alpha) {
        buf.vertex(ps.last().pose(), (float) pos.x, (float) pos.y, (float) pos.z)
           .color(trail.red, trail.green, trail.blue, alpha)
           .endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(WeaponBulletEntity entity) {
        return new ResourceLocation("textures/misc/unknown_server.png");
    }
}
