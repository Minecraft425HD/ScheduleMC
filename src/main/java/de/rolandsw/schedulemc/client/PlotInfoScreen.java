package de.rolandsw.schedulemc.client;

import de.rolandsw.schedulemc.client.gui.theme.UiButton;
import de.rolandsw.schedulemc.client.gui.theme.UiTheme;
import de.rolandsw.schedulemc.region.PlotArea;
import de.rolandsw.schedulemc.region.PlotRegion;
import de.rolandsw.schedulemc.region.network.PlotNetworkHandler;
import de.rolandsw.schedulemc.region.network.PlotPurchasePacket;
import de.rolandsw.schedulemc.region.network.PlotRatingPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.List;

/**
 * GUI-Screen für detaillierte Plot-Informationen
 * Wird beim Rechtsklick auf PlotInfoBlock geöffnet
 */
@OnlyIn(Dist.CLIENT)
public class PlotInfoScreen extends Screen {

    private final PlotRegion plot;
    private static final int backgroundWidth = 280;
    private int backgroundHeight = 250; // Erhöht von 200 auf 250 für Rating-Sektion
    private int leftPos;
    private int topPos;

    // Rating Button Positionen (werden in render() gesetzt)
    private int ratingButtonY = -1;
    private int ratingButtonX = -1;

    // PERFORMANCE: SubArea-Daten einmalig in init() cachen statt pro Frame in render()
    private int cachedSubAreaCount;
    private int cachedAvailableCount;
    private int cachedRentedCount;
    private List<PlotArea> cachedAvailableSubAreas;

    // PERFORMANCE: Alle render()-Strings einmalig in init() cachen
    private String cachedPlotName;
    private String cachedOwnerStr;
    private String cachedSizeStr;
    private String cachedIdStr;
    private String cachedRatingTitle;
    private String cachedRatingInfo;
    private String cachedNoRating;
    private String cachedClickToRate;

    public PlotInfoScreen(PlotRegion plot) {
        super(Component.translatable("gui.plotinfo.title"));
        this.plot = plot;
    }

    @Override
    protected void init() {
        super.init();

        // Berechne Position (zentriert)
        this.leftPos = (this.width - this.backgroundWidth) / 2;
        this.topPos = (this.height - this.backgroundHeight) / 2;

        // PERFORMANCE: SubArea-Daten einmal cachen statt bei jedem render() Aufruf
        this.cachedSubAreaCount = plot.getSubAreaCount();
        this.cachedAvailableCount = plot.getAvailableSubAreaCount();
        this.cachedRentedCount = plot.getRentedSubAreaCount();
        this.cachedAvailableSubAreas = plot.getAvailableSubAreas();

        // PERFORMANCE: Render-Strings einmalig cachen
        String plotName = plot.getPlotName();
        this.cachedPlotName = (plotName == null || plotName.isEmpty())
            ? Component.translatable("plot.unnamed").getString() : plotName;

        if (!plot.hasOwner()) {
            this.cachedOwnerStr = Component.translatable("gui.plotinfo.owner_none").getString();
        } else {
            String ownerName = plot.getOwnerName();
            this.cachedOwnerStr = Component.translatable("gui.plotinfo.owner",
                ownerName != null ? ownerName : Component.translatable("plot.no_owner").getString()).getString();
        }
        this.cachedSizeStr = Component.translatable("gui.plotinfo.size", String.format("%,d", plot.getVolume())).getString();
        this.cachedIdStr = Component.translatable("gui.plotinfo.id", plot.getPlotId()).getString();
        this.cachedRatingTitle = Component.translatable("gui.plotinfo.rating.title").getString();
        if (plot.getRatingCount() > 0) {
            String avgRating = String.format("%.1f", plot.getAverageRating());
            this.cachedRatingInfo = Component.translatable("gui.plotinfo.rating.average", avgRating, plot.getRatingCount()).getString();
        }
        this.cachedNoRating = Component.translatable("gui.plotinfo.rating.none").getString();
        this.cachedClickToRate = Component.translatable("gui.plotinfo.rating.click_to_rate").getString();

        // Dynamische Höhe basierend auf Apartments
        int apartmentCount = cachedAvailableCount;
        if (apartmentCount > 0) {
            // Erhöhe Höhe für Apartment-Liste
            this.backgroundHeight = 250 + (apartmentCount * 25);
            this.topPos = (this.height - this.backgroundHeight) / 2;
        }

        // === BUTTONS ===

        int buttonY = topPos + backgroundHeight - 30;

        // Schließen Button
        addRenderableWidget(new UiButton(leftPos + backgroundWidth - 80, buttonY, 70, 20, Component.translatable("gui.common.close"), button -> {
            this.onClose();
        }, UiButton.Style.NORMAL));

        // Kaufen Button (nur wenn zum Verkauf)
        if ((!plot.hasOwner() && plot.isPurchasable()) || plot.isForSale()) {
            addRenderableWidget(new UiButton(leftPos + 10, buttonY, 70, 20, 
                Component.translatable("gui.plotinfo.button.buy"), button -> {
                    // Sende Purchase-Packet direkt
                    PlotNetworkHandler.sendToServer(
                        new PlotPurchasePacket(plot.getPlotId(), PlotPurchasePacket.PurchaseType.BUY)
                    );
                    this.onClose();
                }, UiButton.Style.NORMAL));
        }

        // Mieten Button (nur wenn Plot zu vermieten)
        if (plot.isForRent() && !plot.isRented()) {
            addRenderableWidget(new UiButton(leftPos + 90, buttonY, 70, 20, 
                Component.translatable("gui.plotinfo.button.rent"), button -> {
                    // Sende Purchase-Packet mit RENT type
                    PlotNetworkHandler.sendToServer(
                        new PlotPurchasePacket(plot.getPlotId(), PlotPurchasePacket.PurchaseType.RENT)
                    );
                    this.onClose();
                }, UiButton.Style.NORMAL));
        }

        // Apartment-Buttons - PERFORMANCE: Gecachte Liste nutzen
        if (apartmentCount > 0) {
            int aptButtonY = topPos + 130;
            int index = 0;

            for (PlotArea apt : cachedAvailableSubAreas) {
                final String aptId = apt.getId();
                addRenderableWidget(new UiButton(leftPos + backgroundWidth - 75, aptButtonY + (index * 25), 60, 18, 
                    Component.translatable("gui.plotinfo.button.rent_apartment"), button -> {
                        this.onClose();
                        if (minecraft != null && minecraft.player != null) {
                            minecraft.player.connection.sendCommand("plot apartment rent " + aptId);
                        }
                    }, UiButton.Style.NORMAL));

                index++;
            }
        }
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        // Dunkler Hintergrund (für bessere Lesbarkeit)
        renderBackground(guiGraphics);

        // Haupt-Hintergrund
        guiGraphics.fill(leftPos, topPos, leftPos + backgroundWidth, topPos + backgroundHeight, UiTheme.BG);

        // Rahmen
        guiGraphics.fill(leftPos, topPos, leftPos + backgroundWidth, topPos + 2, UiTheme.LINE); // Oben
        guiGraphics.fill(leftPos, topPos + backgroundHeight - 2, leftPos + backgroundWidth, topPos + backgroundHeight, UiTheme.LINE); // Unten
        guiGraphics.fill(leftPos, topPos, leftPos + 2, topPos + backgroundHeight, UiTheme.LINE); // Links
        guiGraphics.fill(leftPos + backgroundWidth - 2, topPos, leftPos + backgroundWidth, topPos + backgroundHeight, UiTheme.LINE); // Rechts

        int currentY = topPos + 15;

        // === PLOT-NAME (Titel) === PERFORMANCE: gecachter String
        guiGraphics.drawCenteredString(this.font, "§6§l" + cachedPlotName, leftPos + backgroundWidth / 2, currentY, 0xFFD700);
        currentY += 15;

        // === BESCHREIBUNG ===
        String description = plot.getDescription();
        if (description != null && !description.isEmpty()) {
            guiGraphics.drawCenteredString(this.font, "§7§o" + description, leftPos + backgroundWidth / 2, currentY, 0xAAAAAA);
            currentY += 15;
        } else {
            currentY += 5;
        }

        // Trennlinie
        guiGraphics.fill(leftPos + 10, currentY, leftPos + backgroundWidth - 10, currentY + 1, UiTheme.LINE);
        currentY += 8;

        // === BESITZER === PERFORMANCE: gecachter String
        guiGraphics.drawString(this.font, cachedOwnerStr, leftPos + 15, currentY, 0xFFFFFF);
        currentY += 12;

        // === GRÖSSE === PERFORMANCE: gecachter String
        guiGraphics.drawString(this.font, cachedSizeStr, leftPos + 15, currentY, 0xFFFFFF);
        currentY += 12;

        // === ID === PERFORMANCE: gecachter String
        guiGraphics.drawString(this.font, cachedIdStr, leftPos + 15, currentY, 0x888888);
        currentY += 15;

        // === RATING SECTION ===
        // Trennlinie
        guiGraphics.fill(leftPos + 10, currentY, leftPos + backgroundWidth - 10, currentY + 1, UiTheme.LINE);
        currentY += 8;

        // Rating Box
        guiGraphics.fill(leftPos + 10, currentY, leftPos + backgroundWidth - 10, currentY + 55, UiTheme.SURFACE);

        // Rating Titel - PERFORMANCE: gecachte Strings
        guiGraphics.drawString(this.font, cachedRatingTitle, leftPos + 15, currentY + 5, 0xFFD700);

        // Durchschnittliches Rating
        if (plot.getRatingCount() > 0) {
            guiGraphics.drawString(this.font, cachedRatingInfo, leftPos + 15, currentY + 18, 0xFFFFFF);

            // Stern-Anzeige
            guiGraphics.drawString(this.font, "§e" + plot.getRatingStars(), leftPos + 15, currentY + 30, 0xFFFFFF);
        } else {
            guiGraphics.drawString(this.font, cachedNoRating, leftPos + 15, currentY + 18, 0xAAAAAA);
        }

        // Spieler kann nicht eigene Plots bewerten
        if (minecraft != null && minecraft.player != null &&
            !plot.getOwnerUUID().equals(minecraft.player.getUUID().toString()) &&
            plot.hasOwner()) {

            // Zeige ob Spieler bereits bewertet hat
            if (plot.hasRated(minecraft.player.getUUID())) {
                int playerRating = plot.getPlayerRating(minecraft.player.getUUID());
                String stars = "★".repeat(playerRating) + "☆".repeat(5 - playerRating);
                guiGraphics.drawString(this.font, Component.translatable("gui.plotinfo.rating.your_rating", stars).getString(),
                    leftPos + 15, currentY + 42, 0xFFFFFF);
            } else {
                guiGraphics.drawString(this.font, cachedClickToRate,
                    leftPos + 15, currentY + 42, 0xAAAAAA);
            }

            // Zeichne klickbare Sterne (1-5)
            this.ratingButtonY = currentY + 30;
            this.ratingButtonX = leftPos + backgroundWidth - 95;

            int currentPlayerRating = plot.getPlayerRating(minecraft.player.getUUID());
            for (int i = 1; i <= 5; i++) {
                int starX = this.ratingButtonX + ((i - 1) * 16);
                boolean isHovered = mouseX >= starX && mouseX < starX + 14 &&
                                  mouseY >= this.ratingButtonY && mouseY < this.ratingButtonY + 14;

                // Zeichne Stern (gefüllt wenn bewertet oder gehovered)
                if (i <= currentPlayerRating || isHovered) {
                    guiGraphics.drawString(this.font, "§e★", starX, this.ratingButtonY, 0xFFFFFF);
                } else {
                    guiGraphics.drawString(this.font, "§7☆", starX, this.ratingButtonY, 0xFFFFFF);
                }
            }
        } else {
            this.ratingButtonY = -1; // Keine Buttons wenn Spieler nicht bewerten darf
        }

        currentY += 60;

        // === VERKAUF/MIETE STATUS ===
        if (!plot.hasOwner() && !plot.isPurchasable()) {
            guiGraphics.fill(leftPos + 10, currentY, leftPos + backgroundWidth - 10, currentY + 35, 0x44555555);
            guiGraphics.drawString(this.font, Component.translatable("gui.plotinfo.status.not_purchasable").getString(), leftPos + 15, currentY + 13, 0xAAAAAA);
            currentY += 40;
        } else if (!plot.hasOwner()) {
            // Plot ohne Besitzer = zum Verkauf
            guiGraphics.fill(leftPos + 10, currentY, leftPos + backgroundWidth - 10, currentY + 35, 0x44228B22);
            guiGraphics.drawString(this.font, Component.translatable("gui.plotinfo.status.for_sale").getString(), leftPos + 15, currentY + 5, 0x00FF00);
            guiGraphics.drawString(this.font, Component.translatable("gui.plotinfo.price", de.rolandsw.schedulemc.util.MoneyText.of(plot.getPrice(), 2)).getString(),
                leftPos + 15, currentY + 18, 0xFFFFFF);
            currentY += 40;
        } else {
            if (plot.isForSale()) {
                guiGraphics.fill(leftPos + 10, currentY, leftPos + backgroundWidth - 10, currentY + 35, 0x44228B22);
                guiGraphics.drawString(this.font, Component.translatable("gui.plotinfo.status.for_sale").getString(), leftPos + 15, currentY + 5, 0x00FF00);
                guiGraphics.drawString(this.font, Component.translatable("gui.plotinfo.price", de.rolandsw.schedulemc.util.MoneyText.of(plot.getSalePrice(), 2)).getString(),
                    leftPos + 15, currentY + 18, 0xFFFFFF);
                currentY += 40;
            } else if (plot.isForRent()) {
                if (plot.isRented()) {
                    guiGraphics.fill(leftPos + 10, currentY, leftPos + backgroundWidth - 10, currentY + 35, 0x44228B22);
                    guiGraphics.drawString(this.font, Component.translatable("gui.plotinfo.status.rented").getString(), leftPos + 15, currentY + 5, 0x00FF00);
                    guiGraphics.drawString(this.font, Component.translatable("gui.plotinfo.days_left", plot.getRentDaysLeft()).getString(),
                        leftPos + 15, currentY + 18, 0xFFFFFF);
                    currentY += 40;
                } else {
                    guiGraphics.fill(leftPos + 10, currentY, leftPos + backgroundWidth - 10, currentY + 35, 0x44C71585);
                    guiGraphics.drawString(this.font, Component.translatable("gui.plotinfo.status.for_rent").getString(), leftPos + 15, currentY + 5, 0xFF00FF);
                    guiGraphics.drawString(this.font, Component.translatable("gui.plotinfo.rent_per_day", de.rolandsw.schedulemc.util.MoneyText.of(plot.getRentPricePerDay(), 2)).getString(),
                        leftPos + 15, currentY + 18, 0xFFFFFF);
                    currentY += 40;
                }
            }
        }

        // === APARTMENTS === PERFORMANCE: Gecachte Werte nutzen statt wiederholter Aufrufe
        if (cachedSubAreaCount > 0) {
            // Trennlinie
            guiGraphics.fill(leftPos + 10, currentY, leftPos + backgroundWidth - 10, currentY + 1, UiTheme.LINE);
            currentY += 8;

            guiGraphics.drawString(this.font, Component.translatable("gui.plotinfo.apartments.title").getString(),
                leftPos + 15, currentY, 0xFFAA00);
            currentY += 12;

            guiGraphics.drawString(this.font, Component.translatable("gui.plotinfo.apartments.stats", cachedSubAreaCount, cachedAvailableCount, cachedRentedCount).getString(),
                leftPos + 15, currentY, 0xFFFFFF);
            currentY += 15;

            // Zeige verfügbare Apartments
            if (cachedAvailableCount > 0) {
                guiGraphics.drawString(this.font, Component.translatable("gui.plotinfo.apartments.available").getString(), leftPos + 15, currentY, 0xFF00FF);
                currentY += 12;

                for (PlotArea apt : cachedAvailableSubAreas) {
                    // Apartment-Zeile
                    guiGraphics.drawString(this.font, "§e" + apt.getName(),
                        leftPos + 20, currentY + 4, 0xFFFFFF);
                    guiGraphics.drawString(this.font, Component.translatable("gui.plotinfo.apartments.monthly_rent", de.rolandsw.schedulemc.util.MoneyText.of(apt.getMonthlyRent(), 0)).getString(),
                        leftPos + 120, currentY + 4, 0xFFFFFF);
                    // Button wird automatisch gerendert
                    currentY += 25;
                }
            }
        }

        // Rendere Buttons
        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        // Block E key (inventory key - 69) from closing the screen
        return keyCode == 69 || super.keyPressed(keyCode, scanCode, modifiers); // Block E key (GLFW_KEY_E)
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        // Prüfe ob auf Rating-Sterne geklickt wurde
        if (button == 0 && ratingButtonY != -1) { // Linksklick
            if (mouseY >= ratingButtonY && mouseY < ratingButtonY + 14) {
                // Prüfe welcher Stern geklickt wurde
                for (int i = 1; i <= 5; i++) {
                    int starX = ratingButtonX + ((i - 1) * 16);
                    if (mouseX >= starX && mouseX < starX + 14) {
                        // Sende Rating zum Server
                        PlotNetworkHandler.sendToServer(new PlotRatingPacket(plot.getPlotId(), i));
                        return true;
                    }
                }
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean isPauseScreen() {
        return false; // Pausiert das Spiel nicht (wichtig für Multiplayer)
    }
}
