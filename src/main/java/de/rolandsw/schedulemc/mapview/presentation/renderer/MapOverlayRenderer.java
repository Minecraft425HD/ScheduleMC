package de.rolandsw.schedulemc.mapview.presentation.renderer;

import de.rolandsw.schedulemc.mapview.MapViewConstants;
import de.rolandsw.schedulemc.mapview.config.MapViewConfiguration;
import de.rolandsw.schedulemc.mapview.navigation.graph.NavigationOverlay;
import de.rolandsw.schedulemc.mapview.npc.NPCMapRenderer;
import de.rolandsw.schedulemc.mapview.npc.SearchCircleRenderer;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Renders overlays (NPC markers and navigation path) on minimap and fullscreen map.
 * Extracted from {@link MapViewRenderer} to separate overlay rendering concerns.
 */
public class MapOverlayRenderer {

    private final MapViewConfiguration options;
    private final NPCMapRenderer npcMapRenderer = new NPCMapRenderer();

    public MapOverlayRenderer(MapViewConfiguration options) {
        this.options = options;
    }

    /**
     * Renders the navigation path overlay.
     *
     * @param direction   current player yaw (degrees)
     * @param scWidth     scaled screen width (used for fullscreen center)
     * @param scHeight    scaled screen height (used for fullscreen center)
     * @param lastX       last known player X
     * @param lastZ       last known player Z
     */
    public void renderNavigationOverlay(GuiGraphics graphics, int mapX, int mapY,
                                        int mapSize, float zoom, boolean fullscreen, float scaleProj,
                                        float direction, int scWidth, int scHeight, int lastX, int lastZ) {
        NavigationOverlay overlay = NavigationOverlay.getInstance();

        if (!overlay.isInitialized()) {
            var mapData = MapViewConstants.getLightMapInstance().getWorldMapData();
            if (mapData != null) {
                overlay.initialize(mapData);
            }
        }

        // Tick für Updates (Position, Pfad-Neuberechnung) - IMMER aufrufen, auch wenn nicht navigiert wird
        // damit der Pfad gelöscht werden kann wenn Navigation beendet wurde
        if (overlay.isInitialized()) {
            overlay.tick();
        }

        if (!overlay.isInitialized() || !overlay.isNavigating()) {
            return;
        }

        float rotation = 0;
        if (this.options.rotates && !fullscreen) {
            rotation = -direction; // path/markers use a clockwise matrix; the map turns counter-clockwise
        }

        graphics.pose().pushPose();
        graphics.pose().scale(scaleProj, scaleProj, 1.0f);

        if (fullscreen) {
            int screenCenterX = scWidth / 2;
            int screenCenterY = scHeight / 2;
            overlay.renderFullscreenAccurate(graphics, lastX, lastZ, screenCenterX, screenCenterY, 1.0f);
        } else {
            int halfSize = mapSize / 2;
            int scissorX1 = (int) ((mapX - halfSize) * scaleProj);
            int scissorY1 = (int) ((mapY - halfSize) * scaleProj);
            int scissorX2 = (int) ((mapX + halfSize) * scaleProj);
            int scissorY2 = (int) ((mapY + halfSize) * scaleProj);

            graphics.enableScissor(scissorX1, scissorY1, scissorX2, scissorY2);
            float scale = 1.0f / zoom; // Pixel je Block
            overlay.renderMinimapAccurate(graphics, lastX, lastZ, mapX, mapY, mapSize, scale, rotation, this.options.mapCorner >= 2);
            graphics.disableScissor();
        }

        graphics.pose().popPose();
    }

    /**
     * Renders NPC markers on the map.
     *
     * @param scaleProj scale of the map's own coordinate space (mapX/mapY/scWidth/scHeight are given in it,
     *                  same as for the map texture and the navigation overlay)
     * @param direction current player yaw (degrees)
     * @param scWidth   scaled screen width
     * @param scHeight  scaled screen height
     * @param lastX     last known player X
     * @param lastZ     last known player Z
     */
    public void renderNPCMarkers(GuiGraphics graphics, int mapX, int mapY,
                                  int mapSize, float zoom, boolean fullscreen, float scaleProj,
                                  float direction, int scWidth, int scHeight, int lastX, int lastZ) {
        float rotation = 0;
        if (this.options.rotates && !fullscreen) {
            rotation = direction;
        }

        graphics.pose().pushPose();
        graphics.pose().scale(scaleProj, scaleProj, 1.0f);
        if (fullscreen) {
            npcMapRenderer.renderOnWorldmap(graphics, lastX, lastZ, scWidth / 2, scHeight / 2, 1.0f, scWidth / 2, scHeight / 2);
            // Suchkreis der Polizei: Kartenmitte = Spielerposition, 1/zoom Pixel pro Block
            SearchCircleRenderer.renderOnWorldmap(graphics, scWidth / 2, scHeight / 2, lastX, lastZ, 1.0f);
        } else {
            npcMapRenderer.renderOnMinimap(graphics, lastX, lastZ, mapSize, zoom, mapX, mapY, rotation);
            SearchCircleRenderer.renderOnMinimap(graphics, lastX, lastZ, mapSize, zoom, mapX, mapY, rotation);
        }
        graphics.pose().popPose();
    }
}
