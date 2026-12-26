package de.rolandsw.schedulemc.npc.overhead;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.joml.Matrix4f;

import java.util.List;

/** Zeichnet Statusanzeigen und Sprechblasen als Billboard ueber dem Namensschild. */
@OnlyIn(Dist.CLIENT)
public final class NPCOverheadRenderer {

    private static final int WRAP_WIDTH = 120;
    private static final int[] COLORS = {0xFFFFFF, 0xFFAA00, 0xFF5555, 0x55AAFF, 0xFFD700}; // NORMAL, WARNING, ALERT, RADIO, QUEST

    /** Zeilenumbruch je Eintrag zwischenspeichern (sonst jedes Bild neu); kleiner LRU-Cache. */
    private static final java.util.Map<OverheadRules.Entry, List<FormattedCharSequence>> LINES =
        new java.util.LinkedHashMap<>(64, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(java.util.Map.Entry<OverheadRules.Entry, List<FormattedCharSequence>> eldest) {
                return size() > 128;
            }
        };

    private NPCOverheadRenderer() {
    }

    /** Beim Verlassen der Welt (Sprachwechsel/Neuladen): Zwischenspeicher leeren. */
    public static void clearCache() {
        LINES.clear();
    }

    public static void render(Entity entity, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || entity.isInvisible()) return;
        long now = mc.level.getGameTime();
        List<OverheadRules.Entry> entries = NPCOverheadClient.active(entity.getId(), now);
        if (entries.isEmpty()) return;

        Font font = mc.font;
        float y = entity.getBbHeight() + 0.75f;
        for (OverheadRules.Entry e : entries) {
            float alpha = OverheadRules.alpha(now, e.startTick(), e.endTick());
            if (alpha <= 0.02f) continue;
            List<FormattedCharSequence> lines = LINES.computeIfAbsent(e, k -> {
                List<FormattedCharSequence> split = font.split(
                    Component.translatable(k.key(), k.args().toArray()), WRAP_WIDTH);
                return split.size() > OverheadRules.MAX_LINES ? split.subList(0, OverheadRules.MAX_LINES) : split;
            });

            int a = Math.max(4, (int) (alpha * 255)) << 24;
            int color = (COLORS[Math.min(e.style(), COLORS.length - 1)]) | a;
            int bg = ((int) (alpha * 0x60)) << 24;
            // Statusanzeigen auch durch Waende sichtbar (Warnungen wie "ruft die Polizei"), Sprechblasen normal
            Font.DisplayMode mode = e.status() ? Font.DisplayMode.SEE_THROUGH : Font.DisplayMode.NORMAL;

            float blockHeight = lines.size() * 10f * 0.025f;
            poseStack.pushPose();
            poseStack.translate(0.0, y, 0.0);
            poseStack.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
            poseStack.scale(-0.025f, -0.025f, 0.025f);
            Matrix4f matrix = poseStack.last().pose();
            for (int i = 0; i < lines.size(); i++) {
                FormattedCharSequence line = lines.get(i);
                float x = -font.width(line) / 2f;
                font.drawInBatch(line, x, i * 10f, color, false, matrix, buffer, mode, bg, packedLight);
            }
            poseStack.popPose();
            y += blockHeight + 0.12f;
        }
    }
}
