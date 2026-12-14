package de.rolandsw.schedulemc.mapview.npc;

import de.rolandsw.schedulemc.npc.crime.CrimeManager;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Zeichnet den Suchkreis der Polizei (letzte bekannte Position + wachsender Radius)
 * auf die Vollbild-Weltkarte. Sichtbar nur während der Spieler gesucht wird; der Kreis
 * blinkt im gleichen Takt wie die Sterne im HUD.
 */
public final class SearchCircleRenderer {

    private static final int SEGMENTS = 96;
    private static final int COLOR = 0xFFFF3030;

    private SearchCircleRenderer() {}

    /**
     * Minimap: Kreis wird um die Spielerposition ({@code centerX/centerZ}) relativ zum Kartenmittelpunkt
     * gezeichnet, mit derselben Rotation und Skalierung wie die NPC-Marker. Punkte außerhalb der
     * quadratischen Karte werden nicht gezeichnet.
     *
     * @param zoom     Blöcke pro Pixel
     * @param rotation Kartenrotation in Grad (0 wenn die Karte nicht rotiert)
     */
    public static void renderOnMinimap(GuiGraphics graphics, int centerX, int centerZ,
                                       int mapSize, float zoom, int mapX, int mapY, float rotation) {
        if (!isVisible()) {
            return;
        }
        com.mojang.blaze3d.vertex.PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(mapX, mapY, 0);
        if (rotation != 0) {
            pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(-rotation));
        }
        double half = mapSize / 2.0;
        double cx = (CrimeManager.getClientSearchX() - centerX) / (double) zoom;
        double cy = (CrimeManager.getClientSearchZ() - centerZ) / (double) zoom;
        double r = CrimeManager.getClientSearchRadius() / (double) zoom;
        for (int i = 0; i < SEGMENTS; i++) {
            double a = 2.0 * Math.PI * i / SEGMENTS;
            double dx = cx + Math.cos(a) * r;
            double dy = cy + Math.sin(a) * r;
            if (Math.abs(dx) <= half && Math.abs(dy) <= half) {
                graphics.fill((int) Math.round(dx), (int) Math.round(dy),
                        (int) Math.round(dx) + 1, (int) Math.round(dy) + 1, COLOR);
            }
        }
        if (Math.abs(cx) <= half && Math.abs(cy) <= half) {
            graphics.fill((int) cx - 1, (int) cy - 1, (int) cx + 1, (int) cy + 1, COLOR);
        }
        pose.popPose();
    }

    private static boolean isVisible() {
        return CrimeManager.isClientSearching() && CrimeManager.getClientSearchRadius() > 0
                && (System.currentTimeMillis() / 250) % 2 == 0;
    }

    /**
     * @param centerScreenX Bildschirm-X der Kartenmitte
     * @param centerScreenY Bildschirm-Y der Kartenmitte
     * @param mapCenterX    Welt-X der Kartenmitte
     * @param mapCenterZ    Welt-Z der Kartenmitte
     * @param mapToGui      GUI-Pixel pro Block
     */
    public static void renderOnWorldmap(GuiGraphics graphics, int centerScreenX, int centerScreenY,
                                        double mapCenterX, double mapCenterZ, float mapToGui) {
        if (!isVisible()) {
            return;
        }
        double cx = centerScreenX + (CrimeManager.getClientSearchX() - mapCenterX) * mapToGui;
        double cy = centerScreenY + (CrimeManager.getClientSearchZ() - mapCenterZ) * mapToGui;
        double r = CrimeManager.getClientSearchRadius() * (double) mapToGui;

        for (int i = 0; i < SEGMENTS; i++) {
            double a = 2.0 * Math.PI * i / SEGMENTS;
            int x = (int) Math.round(cx + Math.cos(a) * r);
            int y = (int) Math.round(cy + Math.sin(a) * r);
            graphics.fill(x - 1, y - 1, x + 1, y + 1, COLOR);
        }
        // Mittelpunkt (letzte bekannte Position)
        graphics.fill((int) cx - 2, (int) cy - 2, (int) cx + 2, (int) cy + 2, COLOR);
    }
}
