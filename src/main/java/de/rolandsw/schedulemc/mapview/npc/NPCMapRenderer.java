package de.rolandsw.schedulemc.mapview.npc;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import de.rolandsw.schedulemc.npc.data.NPCType;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/**
 * NPCMapRenderer - Rendert NPCs auf der Minimap und Worldmap
 *
 * Filterregeln:
 * - Polizei-NPCs werden NICHT angezeigt
 * - NPCs auf der Arbeit werden NICHT angezeigt
 * - NPCs zuhause werden NICHT angezeigt
 * - Alle anderen NPCs werden als Marker angezeigt
 */
public class NPCMapRenderer {

    // Marker-Farben nach NPC-Typ
    private static final int COLOR_CITIZEN = 0xFF4CAF50;    // Grün für Bewohner
    private static final int COLOR_MERCHANT = 0xFFFF9800;  // Orange für Verkäufer
    private static final int COLOR_DEFAULT = 0xFF2196F3;     // Blau als Default

    // Marker-Größe
    private static final float MARKER_SIZE = 4.0f;
    private static final float MARKER_BORDER = 1.0f;
    private static final float MINIMAP_MARKER_SCALE = 0.55f; // die Minimap ist nur 64 Pixel breit

    // Precomputed sin/cos table for circle rendering (avoids trig per frame per NPC)
    private static final int CIRCLE_SEGMENTS = 16;
    private static final float[] COS_TABLE = new float[CIRCLE_SEGMENTS + 1];
    private static final float[] SIN_TABLE = new float[CIRCLE_SEGMENTS + 1];

    static {
        for (int i = 0; i <= CIRCLE_SEGMENTS; i++) {
            float angle = (float) (i * 2 * Math.PI / CIRCLE_SEGMENTS);
            COS_TABLE[i] = (float) Math.cos(angle);
            SIN_TABLE[i] = (float) Math.sin(angle);
        }
    }

    // Animation
    private float pulseAnimation = 0;
    private static final float PULSE_SPEED = 0.05f;

    /**
     * Rendert alle sichtbaren NPCs auf der Minimap
     *
     * @param graphics GuiGraphics-Kontext
     * @param centerX Kartenzentrum X (Spieler-Position)
     * @param centerZ Kartenzentrum Z
     * @param mapSize Kartengröße in Pixeln
     * @param zoom Zoom-Faktor (Blöcke pro Pixel)
     * @param mapX Karten-Position X auf Screen
     * @param mapY Karten-Position Y auf Screen
     * @param rotation Kartenrotation in Grad
     */
    public void renderOnMinimap(GuiGraphics graphics, int centerX, int centerZ,
                                 int mapSize, float zoom, int mapX, int mapY, float rotation) {
        List<CustomNPCEntity> visibleNPCs = getVisibleNPCs(centerX, centerZ, (int)(mapSize * zoom / 2));

        if (visibleNPCs.isEmpty()) {
            return;
        }

        // Update Animation
        pulseAnimation += PULSE_SPEED;
        if (pulseAnimation > Math.PI * 2) {
            pulseAnimation = 0;
        }

        PoseStack poseStack = graphics.pose();
        poseStack.pushPose();

        // Verschiebe zum Kartenzentrum
        poseStack.translate(mapX, mapY, 0);

        // Rotation anwenden (falls Karte rotiert)
        if (rotation != 0) {
            poseStack.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(-rotation));
        }

        // Rendere jeden NPC
        for (CustomNPCEntity npc : visibleNPCs) {
            renderNPCMarker(poseStack, npc, centerX, centerZ, mapSize, zoom);
        }

        poseStack.popPose();
    }

    /**
     * NPC-Marker auf einer Vollbildkarte, deren Mitte den Block (mapCenterX, mapCenterZ) zeigt
     * und auf der ein Block pixelsPerBlock GUI-Pixel breit ist.
     */
    public void renderOnWorldmap(GuiGraphics graphics, double mapCenterX, double mapCenterZ,
                                 int screenCenterX, int screenCenterY, float pixelsPerBlock,
                                 int halfWidth, int halfHeight) {
        int searchRadius = (int) (Math.max(halfWidth, halfHeight) / pixelsPerBlock) + 1;
        List<CustomNPCEntity> visibleNPCs = getVisibleNPCs((int) mapCenterX, (int) mapCenterZ, searchRadius);

        if (visibleNPCs.isEmpty()) {
            return;
        }

        pulseAnimation += PULSE_SPEED;
        if (pulseAnimation > Math.PI * 2) {
            pulseAnimation = 0;
        }

        PoseStack poseStack = graphics.pose();
        poseStack.pushPose();

        for (CustomNPCEntity npc : visibleNPCs) {
            float relX = (float) ((npc.getX() - mapCenterX) * pixelsPerBlock);
            float relZ = (float) ((npc.getZ() - mapCenterZ) * pixelsPerBlock);
            if (Math.abs(relX) <= halfWidth && Math.abs(relZ) <= halfHeight) {
                renderNPCMarkerAt(poseStack, npc, screenCenterX + relX, screenCenterY + relZ, 1.0f);
            }
        }

        poseStack.popPose();
    }

    
/**
     * Rendert einen einzelnen NPC-Marker
     */
    private void renderNPCMarker(PoseStack poseStack, CustomNPCEntity npc,
                                  int centerX, int centerZ, int mapSize, float zoom) {
        // Berechne relative Position
        float relX = (npc.getBlockX() - centerX) / zoom;
        float relZ = (npc.getBlockZ() - centerZ) / zoom;

        // Prüfe ob innerhalb der Karte
        float halfSize = mapSize / 2.0f;
        if (relX * relX + relZ * relZ > (halfSize - 2) * (halfSize - 2)) { // runde Minimap
            return;
        }

        renderNPCMarkerAt(poseStack, npc, relX, relZ, MINIMAP_MARKER_SCALE);
    }

    /**
     * Rendert einen NPC-Marker an einer bestimmten Position
     */
    private void renderNPCMarkerAt(PoseStack poseStack, CustomNPCEntity npc, float x, float y, float scale) {
        int color = getColorForNPC(npc);

        // Pulsierender Effekt
        float pulse = 1.0f + 0.2f * (float) Math.sin(pulseAnimation);
        float size = MARKER_SIZE * pulse;

        poseStack.pushPose();
        poseStack.translate(x, y, 0);
        poseStack.scale(scale, scale, 1.0f);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull(); // Kreise laufen im Uhrzeigersinn und wuerden sonst verworfen
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        Matrix4f matrix = poseStack.last().pose();

        // Äußerer Rand (schwarz)
        drawCircle(matrix, 0, 0, size + MARKER_BORDER, 0xFF000000, 0.8f);

        // Innerer Kreis (Farbe nach Typ)
        drawCircle(matrix, 0, 0, size, color, 1.0f);

        // Highlight in der Mitte
        drawCircle(matrix, 0, 0, size * 0.4f, 0xFFFFFFFF, 0.5f);

        RenderSystem.enableCull();
        RenderSystem.disableBlend();

        poseStack.popPose();
    }

    /**
     * Zeichnet einen gefüllten Kreis (1.20.1 API)
     */
    private void drawCircle(Matrix4f matrix, float x, float y, float radius, int color, float alpha) {
        float r = ((color >> 16) & 0xFF) / 255.0f;
        float g = ((color >> 8) & 0xFF) / 255.0f;
        float b = (color & 0xFF) / 255.0f;

        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR);

        // Zentrum
        buffer.vertex(matrix, x, y, 0).color(r, g, b, alpha).endVertex();

        // Kreispunkte (precomputed sin/cos)
        for (int i = 0; i <= CIRCLE_SEGMENTS; i++) {
            float px = x + COS_TABLE[i] * radius;
            float py = y + SIN_TABLE[i] * radius;
            buffer.vertex(matrix, px, py, 0).color(r, g, b, alpha * 0.8f).endVertex();
        }

        Tesselator.getInstance().end();
    }

    /**
     * Gibt die Farbe für einen NPC basierend auf seinem Typ zurück
     */
    private int getColorForNPC(CustomNPCEntity npc) {
        NPCType type = npc.getNpcType();

        switch (type) {
            case CITIZEN:
                return COLOR_CITIZEN;
            case MERCHANT:
                return COLOR_MERCHANT;
            case POLICE:
                // Sollte nie erreicht werden (gefiltert)
                return 0xFF0000FF;
            default:
                return COLOR_DEFAULT;
        }
    }

    /**
     * Findet alle sichtbaren NPCs in einem Radius
     * Filtert Polizei und NPCs auf Arbeit/Zuhause
     */
    private List<CustomNPCEntity> getVisibleNPCs(int centerX, int centerZ, int radius) {
        List<CustomNPCEntity> result = new ArrayList<>();

        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return result;
        }

        // Suche in AABB
        AABB searchBox = new AABB(
                centerX - radius, -64, centerZ - radius,
                centerX + radius, 320, centerZ + radius
        );

        // Explizit casten um Mehrdeutigkeit zu vermeiden
        Entity nullEntity = null;
        for (Entity entity : level.getEntities(nullEntity, searchBox, e -> e instanceof CustomNPCEntity)) {
            CustomNPCEntity npc = (CustomNPCEntity) entity;

            // Filter: Keine Polizei-NPCs
            if (npc.getNpcType() == NPCType.POLICE) {
                continue;
            }

            // Filter: NPCs auf Arbeit oder Zuhause
            NPCActivityStatus status = npc.getActivityStatus();
            if (!status.isVisibleOnMap()) {
                continue;
            }

            result.add(npc);
        }

        return result;
    }

    /**
     * Rendert NPC-Namen bei Hover (für Worldmap)
     */
    public void renderNPCTooltip(GuiGraphics graphics, int mouseX, int mouseY,
                                 double mapCenterX, double mapCenterZ,
                                 int screenCenterX, int screenCenterY, float pixelsPerBlock) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }

        // Block unter dem Mauszeiger
        double worldX = mapCenterX + (mouseX - screenCenterX) / pixelsPerBlock;
        double worldZ = mapCenterZ + (mouseY - screenCenterY) / pixelsPerBlock;
        double reach = Math.max(1.0, 5.0 / pixelsPerBlock); // Markerradius in Bloecken

        AABB searchBox = new AABB(
                worldX - reach, -64, worldZ - reach,
                worldX + reach, 320, worldZ + reach
        );

        Entity nullEntity = null;
        for (Entity entity : level.getEntities(nullEntity, searchBox, e -> e instanceof CustomNPCEntity)) {
            CustomNPCEntity npc = (CustomNPCEntity) entity;
            NPCActivityStatus status = npc.getActivityStatus();
            if (npc.getNpcType() != NPCType.POLICE && status.isVisibleOnMap()) {
                // Zeige Tooltip für ersten sichtbaren NPC
                String name = npc.getNpcName();
                String typeStr = npc.getNpcType().getDisplayName().getString();
                graphics.renderTooltip(
                        Minecraft.getInstance().font,
                        net.minecraft.network.chat.Component.literal(name + " (" + typeStr + ")"),
                        mouseX, mouseY
                );
                return;
            }
        }
    }
}
