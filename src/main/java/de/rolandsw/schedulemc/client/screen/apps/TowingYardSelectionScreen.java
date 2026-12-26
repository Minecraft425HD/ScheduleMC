package de.rolandsw.schedulemc.client.screen.apps;

import de.rolandsw.schedulemc.client.screen.phone.PhoneScreen;
import de.rolandsw.schedulemc.client.gui.theme.UiButton;
import de.rolandsw.schedulemc.client.gui.theme.UiTheme;
import de.rolandsw.schedulemc.region.PlotManager;
import de.rolandsw.schedulemc.region.PlotRegion;
import de.rolandsw.schedulemc.towing.TowingYardManager;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.ArrayList;
import java.util.List;

/**
 * Screen for selecting which towing yard to tow the vehicle to
 */
@OnlyIn(Dist.CLIENT)
public class TowingYardSelectionScreen extends Screen {

    private final Screen parentScreen;
    private final TowingServiceAppScreen.VehicleInfo vehicleInfo;

    private static final int WIDTH = 240;
    private static final int HEIGHT = 232;
    private static final int MARGIN_TOP = 5;
    private static final int YARD_ITEM_HEIGHT = 55;

    private int leftPos;
    private int topPos;
    private int scrollOffset = 0;

    final private List<TowingYardInfo> towingYards = new ArrayList<>();

    // PERFORMANCE: Cache static translatable strings
    private String cachedSelectYardHeader;
    private String cachedNoYards;

    public TowingYardSelectionScreen(Screen parent, TowingServiceAppScreen.VehicleInfo vehicleInfo) {
        super(Component.translatable("gui.app.towing.select_yard"));
        this.parentScreen = parent;
        this.vehicleInfo = vehicleInfo;
    }

    @Override
    protected void init() {
        super.init();

        this.leftPos = (this.width - WIDTH) / 2;
        this.topPos = PhoneScreen.top(this.height);

        loadTowingYards();

        // PERFORMANCE: Cache translatable strings once in init()
        cachedSelectYardHeader = Component.translatable("gui.app.towing.select_yard").getString();
        cachedNoYards = Component.translatable("gui.app.towing.no_yards").getString();

        // Zurück-Button
        addRenderableWidget(new UiButton(leftPos + 8, topPos + HEIGHT - 23, 70, 18, Component.translatable("gui.common.back"), button -> {
            if (minecraft != null) {
                minecraft.setScreen(parentScreen);
            }
        }, UiButton.Style.NORMAL));
    }

    private void loadTowingYards() {
        towingYards.clear();

        List<String> yardPlotIds = TowingYardManager.getAllTowingYards();

        for (String plotId : yardPlotIds) {
            PlotRegion plot = PlotManager.getPlot(plotId);
            if (plot != null && plot.getType().isTowingYard()) {
                int freeSpots = TowingYardManager.countFreeSpots(plotId);
                if (freeSpots > 0) {
                    towingYards.add(new TowingYardInfo(plotId, plot, freeSpots));
                }
            }
        }
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(guiGraphics);

        PhoneScreen.chrome(guiGraphics, this.font, leftPos, topPos, cachedSelectYardHeader);

        // Towing yard list
        int listY = topPos + 45;
        int listHeight = HEIGHT - 74; // bis zur Fusszeile

        if (towingYards.isEmpty()) {
            guiGraphics.drawCenteredString(this.font, cachedNoYards, leftPos + WIDTH / 2, listY + 20, 0xFF999999);
        } else {
            guiGraphics.enableScissor(leftPos, listY, leftPos + WIDTH, listY + listHeight);
            renderYardList(guiGraphics, listY, listHeight, mouseX, mouseY);
            guiGraphics.disableScissor();
        }

        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    private void renderYardList(GuiGraphics guiGraphics, int listY, int listHeight, int mouseX, int mouseY) {
        for (int i = 0; i < towingYards.size(); i++) {
            int itemY = listY + (i * YARD_ITEM_HEIGHT) - scrollOffset;

            // Skip if not visible
            if (itemY + YARD_ITEM_HEIGHT < listY || itemY > listY + listHeight) {
                continue;
            }

            renderYardItem(guiGraphics, towingYards.get(i), leftPos, itemY, mouseX, mouseY);
        }
    }

    private void renderYardItem(GuiGraphics guiGraphics, TowingYardInfo yardInfo, int x, int y, int mouseX, int mouseY) {
        int itemWidth = WIDTH - 20;
        int itemX = x + 10;

        boolean isHovering = mouseX >= itemX && mouseX <= itemX + itemWidth &&
                            mouseY >= y && mouseY <= y + YARD_ITEM_HEIGHT - 5;

        // Background
        int bgColor = isHovering ? UiTheme.SURFACE_HOVER : UiTheme.SURFACE;
        guiGraphics.fill(itemX, y, itemX + itemWidth, y + YARD_ITEM_HEIGHT - 5, bgColor);

        // Border
        guiGraphics.fill(itemX, y + YARD_ITEM_HEIGHT - 6, itemX + itemWidth, y + YARD_ITEM_HEIGHT - 5, UiTheme.LINE);

        // Yard name/plot name
        String yardName = yardInfo.getDisplayName();
        guiGraphics.drawString(this.font, de.rolandsw.schedulemc.client.gui.theme.UiTheme.fit(this.font, "§l" + yardName, itemWidth - 25), itemX + 5, y + 5, UiTheme.TEXT, false);

        // Distance
        double distance = calculateDistance(yardInfo);
        String distanceText = Component.translatable("gui.app.towing.distance",
            de.rolandsw.schedulemc.util.MoneyText.number(distance, 0)).getString();
        guiGraphics.drawString(this.font, "" + distanceText, itemX + 5, y + 18, UiTheme.MUTED, false);

        // Free spots
        String spotsText = Component.translatable("gui.app.towing.free_spots", yardInfo.freeSpots).getString();
        guiGraphics.drawString(this.font, "" + spotsText, itemX + 5, y + 30, UiTheme.MUTED, false);

        // Cost estimate
        double cost = TowingYardManager.calculateTowingCost(distance);
        var membership = minecraft == null || minecraft.player == null ? null
            : de.rolandsw.schedulemc.towing.MembershipManager.getMembership(minecraft.player.getUUID());
        if (membership != null && membership.isActive()) {
            cost = membership.getTier().calculatePlayerCost(cost);
        }
        String costText = de.rolandsw.schedulemc.util.MoneyFormat.formatNoDecimal(cost);
        int costX = itemX + itemWidth - font.width(costText) - 5;
        guiGraphics.drawString(this.font, "§l" + costText, costX, y + 18, UiTheme.TEXT, false);

        // Arrow indicator
        guiGraphics.drawString(this.font, "›", itemX + itemWidth - 15, y + 5, 0xFFC7C7CC, false);
    }

    private double calculateDistance(TowingYardInfo yardInfo) {
        // Abgerechnet wird die Strecke des Fahrzeugs, nicht die des Spielers
        BlockPos vehiclePos = BlockPos.containing(vehicleInfo.x, vehicleInfo.y, vehicleInfo.z);
        return Math.sqrt(vehiclePos.distSqr(yardInfo.plot.getCenter()));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && mouseY >= topPos + 45 && mouseY < topPos + HEIGHT - 29) { // Left click
            int listY = topPos + 45;
            int itemX = leftPos + 10;
            int itemWidth = WIDTH - 20;

            for (int i = 0; i < towingYards.size(); i++) {
                int itemY = listY + (i * YARD_ITEM_HEIGHT) - scrollOffset;

                if (mouseX >= itemX && mouseX <= itemX + itemWidth &&
                    mouseY >= itemY && mouseY <= itemY + YARD_ITEM_HEIGHT - 5) {

                    // Request towing to this yard
                    requestTowing(towingYards.get(i));
                    return true;
                }
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void requestTowing(TowingYardInfo yardInfo) {
        // Send network packet to server to request towing
        de.rolandsw.schedulemc.towing.network.TowingNetworkHandler.sendToServer(
            new de.rolandsw.schedulemc.towing.network.RequestTowingPacket(
                vehicleInfo.getEntityId(),
                yardInfo.plotId
            )
        );

        // Go back to main towing app
        if (minecraft != null) {
            minecraft.setScreen(parentScreen);
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (!towingYards.isEmpty() && towingYards.size() * YARD_ITEM_HEIGHT > HEIGHT - 74) {
            scrollOffset -= (int)(delta * 10);
            scrollOffset = Math.max(0, Math.min(scrollOffset, towingYards.size() * YARD_ITEM_HEIGHT - (HEIGHT - 74)));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 264 || keyCode == 265) { // NOPMD
            return true;
        }

        // Block E key from closing the screen
        return keyCode == 69 || super.keyPressed(keyCode, scanCode, modifiers); // Block E key (GLFW_KEY_E)
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /**
     * Helper class to store towing yard information
     */
    private static class TowingYardInfo {
        final String plotId;
        final PlotRegion plot;
        final int freeSpots;

        public TowingYardInfo(String plotId, PlotRegion plot, int freeSpots) {
            this.plotId = plotId;
            this.plot = plot;
            this.freeSpots = freeSpots;
        }

        public String getDisplayName() {
            String name = plot.getPlotName();
            if (name != null && !name.isEmpty()) {
                return name;
            }
            return Component.translatable("gui.app.towing.yard.unnamed").getString();
        }
    }
}
