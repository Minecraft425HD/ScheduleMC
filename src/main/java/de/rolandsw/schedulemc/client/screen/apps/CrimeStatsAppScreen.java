package de.rolandsw.schedulemc.client.screen.apps;

import de.rolandsw.schedulemc.npc.crime.CrimeManager;
import de.rolandsw.schedulemc.npc.network.WantedListSyncPacket;
import de.rolandsw.schedulemc.npc.network.WantedListSyncPacket.WantedPlayerInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Crime-Stats-App - Fahndungs- und Verbrechensinformationen
 *
 * Features:
 * - Aktuelles Wanted-Level anzeigen
 * - Kautions-Kosten berechnen
 * - Escape-Timer Status
 * - Crime-Statistiken
 */
@OnlyIn(Dist.CLIENT)
public class CrimeStatsAppScreen extends Screen {

    private final Screen parentScreen;
    private static final int WIDTH = 200;
    private static final int HEIGHT = 240;
    private static final int MARGIN_TOP = 5;

    // Tab-System
    private int currentTab = 0;
    private static final int TAB_HEIGHT = 22;
    private static final int TAB_WIDTH = 46;

    // Scrolling
    private int scrollOffset = 0;
    private int maxScroll = 0;
    private static final int SCROLL_SPEED = 15;
    private static final int CONTENT_HEIGHT = 140;

    private int leftPos;
    private int topPos;

    // Cached Data
    private int wantedLevel = 0;
    private long recordRequestedMillis = 0;
    private boolean isBeingChased = false;

    // PERFORMANCE: Tab-Namen einmal cachen statt Component.translatable().getString() pro Aufruf
    private String[] cachedTabNames;

    private String[] getTabNames() {
        return cachedTabNames;
    }

    // PERFORMANCE: Gecachte Render-Strings - eliminiert per-frame GC pressure
    // Header
    private String cachedHeaderStr;
    // Status tab
    private String cachedWantedLevelTitle;
    private String cachedLevelNumeric;
    private String cachedBeingChased;
    private String cachedPoliceSearching;
    private String cachedNoWanted;
    private String cachedTipsTitle;
    private String cachedTipHide;
    private String cachedTipWait;
    private String cachedTipStayClean;
    private String cachedTipAvoidCrime;
    // Record tab
    private String cachedRecordTitle;
    private String cachedRecordEmpty;
    private String cachedPreviewTitle;
    private String cachedRecordLoading;
    private String cachedBailNote;
    // Info tab
    private String cachedWantedSystemTitle;
    private String cachedStarMeaning;
    private String[] cachedStarInfo;
    private String cachedPoliceBehavior;
    private String[] cachedPoliceInfo;
    private String cachedEscapeTitle;
    private String cachedEscapeHide;
    private String cachedEscapeDistance;
    // Wanted posters tab
    private String cachedWantedEmpty;
    private String cachedWantedListTitle;
    private List<WantedPlayerInfo> wantedPosters = List.of();
    // Pre-computed wanted level display (updated in refreshData when wantedLevel changes)
    private String cachedStarDisplay;
    private String cachedLevelText;

    public CrimeStatsAppScreen(Screen parent) {
        super(Component.translatable("gui.app.crime.title"));
        this.parentScreen = parent;
    }

    @Override
    protected void init() {
        super.init();

        this.leftPos = (this.width - WIDTH) / 2;

        // Positioniere oben mit Margin
        this.topPos = MARGIN_TOP;

        // PERFORMANCE: Cache all translatable strings once in init()
        this.cachedTabNames = new String[]{
            Component.translatable("app.crime_stats.tab_status").getString(),
            Component.translatable("app.crime_stats.tab_record").getString(),
            Component.translatable("app.crime_stats.tab_info").getString(),
            Component.translatable("app.crime_stats.tab_wanted").getString()
        };
        this.cachedWantedEmpty = Component.translatable("app.crime_stats.wanted_list_empty").getString();
        this.cachedWantedListTitle = Component.translatable("app.crime_stats.wanted_list_title").getString();
        this.cachedHeaderStr = Component.translatable("app.crime_stats.header").getString();
        // Status tab strings
        this.cachedWantedLevelTitle = Component.translatable("app.crime_stats.wanted_level_title").getString();
        this.cachedBeingChased = Component.translatable("app.crime_stats.being_chased").getString();
        this.cachedPoliceSearching = Component.translatable("app.crime_stats.police_searching").getString();
        this.cachedNoWanted = Component.translatable("app.crime_stats.no_wanted").getString();
        this.cachedTipsTitle = Component.translatable("app.crime_stats.tips_title").getString();
        this.cachedTipHide = Component.translatable("app.crime_stats.tip_hide").getString();
        this.cachedTipWait = Component.translatable("app.crime_stats.tip_wait").getString();
        this.cachedTipStayClean = Component.translatable("app.crime_stats.tip_stay_clean").getString();
        this.cachedTipAvoidCrime = Component.translatable("app.crime_stats.tip_avoid_crime").getString();
        // Record tab strings
        this.cachedRecordTitle = Component.translatable("app.crime_stats.record_title").getString();
        this.cachedRecordEmpty = Component.translatable("app.crime_stats.record_empty").getString();
        this.cachedPreviewTitle = Component.translatable("app.crime_stats.record_preview_title").getString();
        this.cachedRecordLoading = Component.translatable("app.crime_stats.record_loading").getString();
        this.cachedBailNote = Component.translatable("app.crime_stats.record_bail_note").getString();
        // Info tab strings
        this.cachedWantedSystemTitle = Component.translatable("app.crime_stats.wanted_system_title").getString();
        this.cachedStarMeaning = Component.translatable("app.crime_stats.star_meaning").getString();
        this.cachedStarInfo = new String[]{
            Component.translatable("app.crime_stats.star_1").getString(),
            Component.translatable("app.crime_stats.star_2").getString(),
            Component.translatable("app.crime_stats.star_3").getString(),
            Component.translatable("app.crime_stats.star_4").getString(),
            Component.translatable("app.crime_stats.star_5").getString()
        };
        this.cachedPoliceBehavior = Component.translatable("app.crime_stats.police_behavior").getString();
        this.cachedPoliceInfo = new String[]{
            Component.translatable("app.crime_stats.police_1_2").getString(),
            Component.translatable("app.crime_stats.police_3_4").getString(),
            Component.translatable("app.crime_stats.police_5").getString()
        };
        this.cachedEscapeTitle = Component.translatable("app.crime_stats.escape_title").getString();
        this.cachedEscapeHide = Component.translatable("app.crime_stats.escape_hide").getString();
        this.cachedEscapeDistance = Component.translatable("app.crime_stats.escape_distance").getString();

        // Cache data
        refreshData();

        // Tab-Buttons
        String[] tabNames = getTabNames();
        for (int i = 0; i < tabNames.length; i++) {
            final int tabIndex = i;
            addRenderableWidget(Button.builder(
                Component.literal(tabNames[i]),
                button -> {
                    currentTab = tabIndex;
                    scrollOffset = 0;
                    refreshData();
                    if (tabIndex == 1) requestRecord();
                }
            ).bounds(leftPos + 5 + (i * TAB_WIDTH), topPos + 30, TAB_WIDTH - 2, TAB_HEIGHT).build());
        }

        // Zurück-Button
        addRenderableWidget(Button.builder(Component.translatable("gui.achievement_app.back"), button -> {
            if (minecraft != null) {
                minecraft.setScreen(parentScreen);
            }
        }).bounds(leftPos + 10, topPos + HEIGHT - 30, 80, 20).build());

        // Refresh-Button
        addRenderableWidget(Button.builder(Component.translatable("app.crime_stats.refresh"), button -> {
            refreshData();
            if (currentTab == 1) requestRecord();
        }).bounds(leftPos + WIDTH - 30, topPos + HEIGHT - 30, 20, 20).build());
    }

    /**
     * Aktualisiert gecachte Daten
     */
    private void refreshData() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        UUID playerUUID = mc.player.getUUID();

        // Wanted Level
        wantedLevel = CrimeManager.getClientWantedLevel();

        // Being chased is determined by wanted level: any wanted level means police are actively tracking
        isBeingChased = wantedLevel > 0;

        // PERFORMANCE: Pre-compute wanted level display strings (only changes when wantedLevel changes)
        cachedStarDisplay = getStarDisplay(wantedLevel);
        cachedLevelText = getLevelText(wantedLevel);
        cachedLevelNumeric = Component.translatable("app.crime_stats.level_text", wantedLevel).getString();

        // Wanted posters: most wanted first, then highest bounty
        wantedPosters = WantedListSyncPacket.WantedListClientCache.getCache().values().stream()
            .sorted(Comparator.comparingInt(WantedPlayerInfo::wantedLevel).reversed()
                .thenComparing(Comparator.comparingDouble(WantedPlayerInfo::bountyAmount).reversed()))
            .toList();
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(guiGraphics);

        // Smartphone-Hintergrund
        guiGraphics.fill(leftPos - 5, topPos - 5, leftPos + WIDTH + 5, topPos + HEIGHT + 5, 0xFF1C1C1C);
        guiGraphics.fill(leftPos, topPos, leftPos + WIDTH, topPos + HEIGHT, 0xFF2A2A2A);

        // Header
        guiGraphics.fill(leftPos, topPos, leftPos + WIDTH, topPos + 28, 0xFF1A1A1A);
        guiGraphics.drawCenteredString(this.font, cachedHeaderStr, leftPos + WIDTH / 2, topPos + 10, 0xFFFFFF);

        // Tab-Hintergrund (aktiver Tab hervorheben)
        for (int i = 0; i < getTabNames().length; i++) {
            int tabX = leftPos + 5 + (i * TAB_WIDTH);
            int tabY = topPos + 30;
            if (i == currentTab) {
                guiGraphics.fill(tabX - 1, tabY - 1, tabX + TAB_WIDTH - 1, tabY + TAB_HEIGHT + 1, 0xFF4A90E2);
            }
        }

        // Content-Bereich
        int contentY = topPos + 55;
        int contentEndY = topPos + HEIGHT - 40;

        // Render Tab-Content
        switch (currentTab) {
            case 0 -> renderStatusTab(guiGraphics, contentY, contentEndY);
            case 1 -> renderRecordTab(guiGraphics, contentY, contentEndY);
            case 2 -> renderInfoTab(guiGraphics, contentY, contentEndY);
            case 3 -> renderWantedTab(guiGraphics, contentY, contentEndY);
            default -> {}
        }

        // Scroll-Indikator
        if (maxScroll > 0) {
            int scrollBarHeight = Math.max(20, CONTENT_HEIGHT * CONTENT_HEIGHT / (CONTENT_HEIGHT + maxScroll));
            int scrollBarY = contentY + (scrollOffset * (CONTENT_HEIGHT - scrollBarHeight) / maxScroll);
            guiGraphics.fill(leftPos + WIDTH - 8, contentY, leftPos + WIDTH - 5, contentEndY, 0x44FFFFFF);
            guiGraphics.fill(leftPos + WIDTH - 8, scrollBarY, leftPos + WIDTH - 5, scrollBarY + scrollBarHeight, 0xAAFFFFFF);
        }

        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    // ═══════════════════════════════════════════════════════════
    // TAB 1: STATUS
    // ═══════════════════════════════════════════════════════════

    private void renderStatusTab(GuiGraphics guiGraphics, int startY, int endY) {
        int y = startY - scrollOffset;
        int contentHeight = 0;

        // Wanted-Level Box
        if (y >= startY - 80 && y < endY) {
            int boxColor = wantedLevel > 0 ? 0x44AA0000 : 0x44228B22;
            guiGraphics.fill(leftPos + 10, y, leftPos + WIDTH - 10, y + 75, boxColor);

            guiGraphics.drawCenteredString(this.font, cachedWantedLevelTitle, leftPos + WIDTH / 2, y + 5, 0xFFFFFF);

            // Sterne visualisieren (pre-computed in refreshData)
            guiGraphics.drawCenteredString(this.font, cachedStarDisplay, leftPos + WIDTH / 2, y + 22, 0xFFFFFF);

            // Level-Text (pre-computed in refreshData)
            String levelColor = wantedLevel > 0 ? "§c" : "§a";
            guiGraphics.drawCenteredString(this.font, levelColor + "§l" + cachedLevelText, leftPos + WIDTH / 2, y + 40, 0xFFFFFF);

            // Numerischer Level (pre-computed in refreshData)
            guiGraphics.drawCenteredString(this.font, cachedLevelNumeric, leftPos + WIDTH / 2, y + 55, 0xAAAAAA);
        }
        y += 80;
        contentHeight += 80;

        // Verfolgungsstatus
        if (y >= startY - 10 && y < endY) {
            guiGraphics.fill(leftPos + 10, y, leftPos + WIDTH - 10, y + 1, 0x44FFFFFF);
        }
        y += 8;
        contentHeight += 8;

        if (wantedLevel > 0) {
            if (y >= startY - 35 && y < endY) {
                guiGraphics.fill(leftPos + 10, y, leftPos + WIDTH - 10, y + 30, 0x66AA0000);
                guiGraphics.drawString(this.font, cachedBeingChased, leftPos + 15, y + 3, 0xFF5555);
                guiGraphics.drawString(this.font, cachedPoliceSearching, leftPos + 15, y + 14, 0xFFFFFF);
            }
            y += 35;
            contentHeight += 35;
        } else {
            if (y >= startY - 25 && y < endY) {
                guiGraphics.fill(leftPos + 10, y, leftPos + WIDTH - 10, y + 20, 0x44228B22);
                guiGraphics.drawString(this.font, cachedNoWanted, leftPos + 15, y + 5, 0x55FF55);
            }
            y += 25;
            contentHeight += 25;
        }

        // Tipps
        if (y >= startY - 10 && y < endY) {
            guiGraphics.fill(leftPos + 10, y, leftPos + WIDTH - 10, y + 1, 0x44FFFFFF);
        }
        y += 8;
        contentHeight += 8;

        if (y >= startY - 10 && y < endY) {
            guiGraphics.drawString(this.font, cachedTipsTitle, leftPos + 15, y, 0xFFAA00);
        }
        y += 12;
        contentHeight += 12;

        if (wantedLevel > 0) {
            if (y >= startY - 10 && y < endY) {
                guiGraphics.drawString(this.font, cachedTipHide, leftPos + 15, y, 0xAAAAAA);
            }
            y += 11;
            contentHeight += 11;

            if (y >= startY - 10 && y < endY) {
                guiGraphics.drawString(this.font, cachedTipWait, leftPos + 15, y, 0xAAAAAA);
            }
            y += 11;  // NOPMD
            contentHeight += 11;
        } else {
            if (y >= startY - 10 && y < endY) {
                guiGraphics.drawString(this.font, cachedTipStayClean, leftPos + 15, y, 0xAAAAAA);
            }
            y += 11;
            contentHeight += 11;

            if (y >= startY - 10 && y < endY) {
                guiGraphics.drawString(this.font, cachedTipAvoidCrime, leftPos + 15, y, 0xAAAAAA);
            }
            y += 11;  // NOPMD
            contentHeight += 11;
        }

        maxScroll = Math.max(0, contentHeight - CONTENT_HEIGHT);
    }

    // ═══════════════════════════════════════════════════════════
    // TAB 2: AKTE
    // ═══════════════════════════════════════════════════════════

    private void requestRecord() {
        recordRequestedMillis = System.currentTimeMillis();
        de.rolandsw.schedulemc.npc.network.NPCNetworkHandler.sendToServer(
            new de.rolandsw.schedulemc.npc.network.RequestCriminalRecordPacket());
    }

    private static String formatJail(int seconds) {
        return (seconds / 60) + ":" + String.format("%02d", seconds % 60);
    }

    private void renderRecordTab(GuiGraphics guiGraphics, int startY, int endY) {
        var record = de.rolandsw.schedulemc.npc.network.CriminalRecordPacket.latest();
        int y = startY - scrollOffset;
        int contentHeight = 0;

        if (y >= startY - 10 && y < endY) {
            guiGraphics.drawString(this.font, cachedRecordTitle, leftPos + 15, y, 0xFFAA00);
        }
        y += 15;
        contentHeight += 15;

        if (record.entries().isEmpty()) {
            if (y >= startY - 10 && y < endY) {
                guiGraphics.drawCenteredString(this.font,
                    System.currentTimeMillis() - recordRequestedMillis < 1000 ? cachedRecordLoading : cachedRecordEmpty,
                    leftPos + WIDTH / 2, y + 6, 0x55FF55);
            }
            y += 24;
            contentHeight += 24;
        }
        for (var e : record.entries()) {
            if (y >= startY - 22 && y < endY) {
                String name;
                try {
                    name = Component.translatable(
                        de.rolandsw.schedulemc.npc.life.witness.CrimeType.valueOf(e.typeName()).getTranslationKey()).getString();
                } catch (IllegalArgumentException ex) {
                    name = e.typeName();
                }
                guiGraphics.fill(leftPos + 10, y, leftPos + WIDTH - 10, y + 20, 0x44AA0000);
                guiGraphics.drawString(this.font, "§f" + this.font.plainSubstrByWidth(name, WIDTH - 40), leftPos + 15, y + 2, 0xFFFFFF);
                guiGraphics.drawString(this.font, Component.translatable("app.crime_stats.record_entry",
                    de.rolandsw.schedulemc.util.MoneyFormat.formatNoDecimal(e.fine()), e.prisonDays()), leftPos + 15, y + 11, 0xAAAAAA);
            }
            y += 22;
            contentHeight += 22;
        }

        if (record.hasPreview()) {
            if (y >= startY - 10 && y < endY) {
                guiGraphics.fill(leftPos + 10, y, leftPos + WIDTH - 10, y + 1, 0x44FFFFFF);
            }
            y += 6;
            contentHeight += 6;
            if (y >= startY - 10 && y < endY) {
                guiGraphics.drawString(this.font, cachedPreviewTitle, leftPos + 15, y, 0xFFAA00);
            }
            y += 12;
            contentHeight += 12;
            String[] lines = {
                Component.translatable("app.crime_stats.record_fine",
                    de.rolandsw.schedulemc.util.MoneyFormat.formatNoDecimal(record.fine())).getString(),
                Component.translatable("app.crime_stats.record_jail", formatJail(record.jailSeconds())).getString(),
                Component.translatable("app.crime_stats.record_surrender",
                    de.rolandsw.schedulemc.util.MoneyFormat.formatNoDecimal(
                        de.rolandsw.schedulemc.npc.events.ArrestRules.fineAfterSurrender(record.fine(), true)),
                    formatJail(de.rolandsw.schedulemc.npc.events.ArrestRules.jailAfterSurrender(record.jailSeconds(), true))).getString(),
                Component.translatable("app.crime_stats.record_bail",
                    de.rolandsw.schedulemc.util.MoneyFormat.formatNoDecimal(record.bail())).getString(),
                cachedBailNote
            };
            for (int i = 0; i < lines.length; i++) {
                if (y >= startY - 10 && y < endY) {
                    guiGraphics.drawString(this.font, lines[i], leftPos + 15, y, i == lines.length - 1 ? 0x888888 : 0xFFFFFF);
                }
                y += 11;
                contentHeight += 11;
            }
        }

        maxScroll = Math.max(0, contentHeight - CONTENT_HEIGHT);
    }

    // ═══════════════════════════════════════════════════════════
    // TAB 3: INFO
    // ═══════════════════════════════════════════════════════════

    private void renderInfoTab(GuiGraphics guiGraphics, int startY, int endY) {
        int y = startY - scrollOffset;
        int contentHeight = 0;

        // Überschrift
        if (y >= startY - 10 && y < endY) {
            guiGraphics.drawString(this.font, cachedWantedSystemTitle, leftPos + 15, y, 0xFFAA00);
        }
        y += 15;
        contentHeight += 15;

        // Erklärung
        if (y >= startY - 10 && y < endY) {
            guiGraphics.drawString(this.font, cachedStarMeaning, leftPos + 15, y, 0xFFFFFF);
        }
        y += 12;
        contentHeight += 12;

        for (String starInfo : cachedStarInfo) {
            if (y >= startY - 10 && y < endY) {
                guiGraphics.drawString(this.font, starInfo, leftPos + 15, y, 0xFFFFFF);
            }
            y += 11;
            contentHeight += 11;
        }

        y += 5;
        contentHeight += 5;

        // Polizei-Verhalten
        if (y >= startY - 10 && y < endY) {
            guiGraphics.fill(leftPos + 10, y, leftPos + WIDTH - 10, y + 1, 0x44FFFFFF);
        }
        y += 8;
        contentHeight += 8;

        if (y >= startY - 10 && y < endY) {
            guiGraphics.drawString(this.font, cachedPoliceBehavior, leftPos + 15, y, 0xFFFFFF);
        }
        y += 12;
        contentHeight += 12;

        for (String policeInfo : cachedPoliceInfo) {
            if (y >= startY - 10 && y < endY) {
                guiGraphics.drawString(this.font, policeInfo, leftPos + 15, y, 0xAAAAAA);
            }
            y += 11;
            contentHeight += 11;
        }

        y += 5;
        contentHeight += 5;

        // Escape-Mechanik
        if (y >= startY - 10 && y < endY) {
            guiGraphics.fill(leftPos + 10, y, leftPos + WIDTH - 10, y + 1, 0x44FFFFFF);
        }
        y += 8;
        contentHeight += 8;

        if (y >= startY - 10 && y < endY) {
            guiGraphics.drawString(this.font, cachedEscapeTitle, leftPos + 15, y, 0xFFFFFF);
        }
        y += 12;
        contentHeight += 12;

        if (y >= startY - 10 && y < endY) {
            guiGraphics.drawString(this.font, cachedEscapeHide, leftPos + 15, y, 0xAAAAAA);
        }
        y += 11;
        contentHeight += 11;

        if (y >= startY - 10 && y < endY) {
            guiGraphics.drawString(this.font, cachedEscapeDistance, leftPos + 15, y, 0xAAAAAA);
        }
        y += 11;  // NOPMD
        contentHeight += 11;

        maxScroll = Math.max(0, contentHeight - CONTENT_HEIGHT);
    }

    // ═══════════════════════════════════════════════════════════
    // TAB 4: WANTED POSTERS
    // ═══════════════════════════════════════════════════════════

    private static final int POSTER_HEIGHT = 34;

    private void renderWantedTab(GuiGraphics guiGraphics, int startY, int endY) {
        int y = startY - scrollOffset;
        int contentHeight = 0;

        if (y >= startY - 20 && y < endY) {
            guiGraphics.drawCenteredString(this.font, cachedWantedListTitle, leftPos + WIDTH / 2, y, 0xFFAA00);
        }
        y += 16;
        contentHeight += 16;

        if (wantedPosters.isEmpty()) {
            if (y >= startY - 20 && y < endY) {
                guiGraphics.drawCenteredString(this.font, cachedWantedEmpty, leftPos + WIDTH / 2, y + 6, 0x55FF55);
            }
            contentHeight += 24;
        }

        for (WantedPlayerInfo info : wantedPosters) {
            if (y >= startY - POSTER_HEIGHT && y < endY) {
                guiGraphics.fill(leftPos + 10, y, leftPos + WIDTH - 10, y + POSTER_HEIGHT - 4, 0x66AA0000);
                guiGraphics.drawString(this.font, "§f§l" + info.playerName(), leftPos + 15, y + 3, 0xFFFFFF);
                guiGraphics.drawString(this.font, getStarDisplay(info.wantedLevel()), leftPos + 15, y + 15, 0xFFFFFF);
                if (info.bountyAmount() > 0) {
                    String bounty = Component.translatable("app.crime_stats.wanted_bounty",
                        de.rolandsw.schedulemc.util.MoneyFormat.formatNoDecimal(info.bountyAmount())).getString();
                    guiGraphics.drawString(this.font, bounty, leftPos + WIDTH - 15 - this.font.width(bounty), y + 3, 0xFFAA00);
                }
            }
            y += POSTER_HEIGHT;
            contentHeight += POSTER_HEIGHT;
        }

        maxScroll = Math.max(0, contentHeight - CONTENT_HEIGHT);
    }

    // ═══════════════════════════════════════════════════════════
    // HELPER METHODS
    // ═══════════════════════════════════════════════════════════

    private String getStarDisplay(int level) {
        if (level == 0) return "§7☆☆☆☆☆";

        StringBuilder stars = new StringBuilder();
        for (int i = 0; i < 5; i++) {
            if (i < level) {
                stars.append("§c★");
            } else {
                stars.append("§7☆");
            }
        }
        return stars.toString();
    }

    private String getLevelText(int level) {
        return switch (level) {
            case 0 -> Component.translatable("gui.app.crime.clean").getString();
            case 1 -> Component.translatable("gui.app.crime.suspicious").getString();
            case 2 -> Component.translatable("gui.app.crime.wanted").getString();
            case 3 -> Component.translatable("gui.app.crime.dangerous").getString();
            case 4 -> Component.translatable("gui.app.crime.very_dangerous").getString();
            case 5 -> Component.translatable("gui.app.crime.hardcore_criminal").getString();
            default -> Component.translatable("gui.app.crime.unknown").getString();
        };
    }

    // ═══════════════════════════════════════════════════════════
    // SCROLL HANDLING
    // ═══════════════════════════════════════════════════════════

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (maxScroll > 0) {
            scrollOffset = (int) Math.max(0, Math.min(maxScroll, scrollOffset - delta * SCROLL_SPEED));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 264 || keyCode == 265) { // NOPMD
            return true;
        }

        // Block E key (inventory key - 69) from closing the screen
        return keyCode == 69 || super.keyPressed(keyCode, scanCode, modifiers); // Block E key (GLFW_KEY_E)
    }



    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
