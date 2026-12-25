package de.rolandsw.schedulemc.gang.client;

import com.mojang.blaze3d.vertex.PoseStack;
import de.rolandsw.schedulemc.gang.network.PlayerGangInfo;
import de.rolandsw.schedulemc.util.EventHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderNameTagEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Rendert Gang-Tag, Sterne, Rang und Level-Fortschritt ueber Spielerkoepfen.
 *
 * Anzeige:
 *   §c[MAFIA §4★★★§c] §7Underboss
 *          Spielername              (Vanilla)
 *   §6Lv.18 §a████████░░ §772%
 *
 * Nutzt Forges RenderNameTagEvent um zusaetzliche Textzeilen
 * ueber und unter dem Vanilla-Nametag zu rendern.
 */
@Mod.EventBusSubscriber(value = Dist.CLIENT, modid = "schedulemc")
public class GangNametagRenderer {

    /** Die Zeilen eines Spielers, gemerkt solange seine Gang-Daten gelten. */
    private static final Map<PlayerGangInfo, Lines> LINES = new WeakHashMap<>();

    private record Lines(@Nullable Component top, float topX, Component bottom, float bottomX) {
        static Lines of(PlayerGangInfo info, Font font) {
            String topText = buildTopLine(info);
            Component top = topText.isEmpty() ? null : Component.literal(topText);
            Component bottom = Component.literal(info.getFormattedLevel());
            return new Lines(top, top == null ? 0.0f : -font.width(top) / 2.0f, bottom, -font.width(bottom) / 2.0f);
        }
    }

    @SubscribeEvent
    public static void onRenderNameTag(RenderNameTagEvent event) {
        EventHelper.handleEvent(() -> {
            if (!(event.getEntity() instanceof Player player)) return;

            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) return;

            // Eigenen Nametag nicht modifizieren (nur andere Spieler)
            if (player.getUUID().equals(mc.player.getUUID())) return;
            // Wie beim normalen Namensschild: nicht ueber weite Strecken, nicht bei Unsichtbaren
            if (player.isInvisible() || player.isDiscrete()
                    || mc.getEntityRenderDispatcher().distanceToSqr(player) > 4096.0D) return;

            PlayerGangInfo info = ClientGangCache.getPlayerInfo(player.getUUID());
            if (info == null) return;

            // Vanilla-Nametag bleibt bestehen, wir rendern zusaetzliche Zeilen
            PoseStack poseStack = event.getPoseStack();
            MultiBufferSource buffer = event.getMultiBufferSource();
            int packedLight = event.getPackedLight();
            Font font = mc.font;

            // Die Texte aendern sich nur mit neuen Gang-Daten und werden nicht in jedem Bild neu gebaut
            Lines lines = LINES.computeIfAbsent(info, key -> Lines.of(key, font));
            if (lines.top() != null) {
                renderLine(player, poseStack, buffer, font, lines.top(), lines.topX(), 0.3f, packedLight);
            }
            renderLine(player, poseStack, buffer, font, lines.bottom(), lines.bottomX(), -0.3f, packedLight);

        }, "onRenderNameTag");
    }

    /**
     * Baut die obere Zeile: [TAG ★★★] Rang
     */
    private static String buildTopLine(PlayerGangInfo info) {
        StringBuilder sb = new StringBuilder();
        if (info.isInGang()) {
            sb.append(info.getFormattedGangTag());
            sb.append(' ');
            sb.append(info.getRankColorCode()).append(info.getRankName());
        }
        return sb.toString();
    }

    /** Zeile ueber/unter dem Namensschild, zur Kamera gedreht und auf Schriftgroesse verkleinert. */
    private static void renderLine(Player player, PoseStack poseStack, MultiBufferSource buffer,
                                   Font font, Component component, float x, float yOffset, int packedLight) {
        poseStack.pushPose();
        poseStack.translate(0.0, player.getNameTagOffsetY() + yOffset, 0.0);
        poseStack.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
        poseStack.scale(-0.025F, -0.025F, 0.025F);

        Matrix4f matrix = poseStack.last().pose();
        font.drawInBatch(component, x, 0, 0x20FFFFFF, false, matrix, buffer,
                Font.DisplayMode.SEE_THROUGH, 0x40000000, packedLight);
        font.drawInBatch(component, x, 0, -1, false, matrix, buffer,
                Font.DisplayMode.NORMAL, 0, packedLight);
        poseStack.popPose();
    }
}
