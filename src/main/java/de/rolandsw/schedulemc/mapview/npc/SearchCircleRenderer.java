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
     * @param centerScreenX Bildschirm-X der Kartenmitte
     * @param centerScreenY Bildschirm-Y der Kartenmitte
     * @param mapCenterX    Welt-X der Kartenmitte
     * @param mapCenterZ    Welt-Z der Kartenmitte
     * @param mapToGui      GUI-Pixel pro Block
     */
    public static void renderOnWorldmap(GuiGraphics graphics, int centerScreenX, int centerScreenY,
                                        double mapCenterX, double mapCenterZ, float mapToGui) {
        if (!CrimeManager.isClientSearching() || CrimeManager.getClientSearchRadius() <= 0) {
            return;
        }
        if ((System.currentTimeMillis() / 250) % 2 != 0) {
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
