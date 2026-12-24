package de.rolandsw.schedulemc.client.screen.apps;

import de.rolandsw.schedulemc.client.screen.phone.PhoneScreen;
import de.rolandsw.schedulemc.client.gui.theme.UiButton;
import de.rolandsw.schedulemc.client.gui.theme.UiTheme;
import de.rolandsw.schedulemc.gang.GangLevelRequirements;
import de.rolandsw.schedulemc.gang.GangPerk;
import de.rolandsw.schedulemc.gang.GangRank;
import de.rolandsw.schedulemc.gang.GangReputation;
import de.rolandsw.schedulemc.gang.client.ClientGangCache;
import de.rolandsw.schedulemc.gang.mission.MissionType;
import de.rolandsw.schedulemc.gang.network.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Gang-App im GTA-Handy-Style.
 *
 * Hauptansicht: Nachrichten-Inbox (wie WhatsApp-Chats).
 * Jede Kategorie fuehrt zu einer scrollbaren Unterseite.
 *
 * SubPages: INBOX, HEADQUARTERS, MISSIONS, RIVALS, MEMBERS, PERKS, REPORT
 */
@OnlyIn(Dist.CLIENT)
public class GangAppScreen extends Screen {
    private static final Pattern DIGITS_ONLY = Pattern.compile("\\d*");

    private final Screen parentScreen;
    private static final int WIDTH = 240;
    private static final int HEIGHT = 256;
    private static final int SCROLL_SPEED = 15;

    private static final int HEADER_HEIGHT = 28;
    private static final int FOOTER_HEIGHT = 26;

    // ═══════════════════════════════════════════════════════════
    // NAVIGATION
    // ═══════════════════════════════════════════════════════════

    private enum SubPage {
        INBOX("gui.app.gang.page.inbox"),
        HEADQUARTERS("gui.app.gang.page.headquarters"),
        MISSIONS("gui.app.gang.page.missions"),
        RIVALS("gui.app.gang.page.rivals"),
        MEMBERS("gui.app.gang.page.members"),
        PERKS("gui.app.gang.page.perks"),
        REPORT("gui.app.gang.page.report");

        final String titleKey;
        SubPage(String titleKey) { this.titleKey = titleKey; }

        String localizedTitle() {
            return Component.translatable(titleKey).getString();
        }
    }

    private SubPage currentPage = SubPage.INBOX;
    private boolean hasGang = false;
    private int scrollOffset = 0;
    private int maxScroll = 0;

    private int leftPos, topPos;
    private int contentTop, contentBottom;

    // Packet-Erstellungszeit (fuer Timer-Berechnung)
    private long dataReceivedAt = 0;

    // Widgets (werden pro Page neu erstellt)
    private EditBox createNameInput;
    private EditBox createTagInput;
    private EditBox inviteInput;
    private EditBox feeInput;

    // Inbox-Zeilen-Positionen fuer Klick-Erkennung
    private static final int INBOX_ROW_HEIGHT = 30;
    private static final int MEMBER_ROW_HEIGHT = 22;
    private static final int PERK_ROW_HEIGHT = 24;
    private static final int MISSION_CARD_HEIGHT = 32;

    public GangAppScreen(Screen parent) {
        super(Component.translatable("gui.app.gang.title"));
        this.parentScreen = parent;
    }

    private void navigateTo(SubPage page) {
        currentPage = page;
        scrollOffset = 0;
        rebuildWidgets();
    }

    // ═══════════════════════════════════════════════════════════
    // LIFECYCLE
    // ═══════════════════════════════════════════════════════════

    @Override
    protected void init() {
        super.init();
        this.leftPos = (this.width - WIDTH) / 2;
        this.topPos = PhoneScreen.top(this.height);
        this.contentTop = topPos + PhoneScreen.HEADER + 1;
        this.contentBottom = topPos + HEIGHT - PhoneScreen.FOOTER;

        ClientGangCache.setUpdateListener(this::onCacheUpdated);
        GangNetworkHandler.sendToServer(new RequestGangDataPacket());
        GangNetworkHandler.sendToServer(new RequestGangListPacket());
        updateState();
        rebuildWidgets();
    }

    @Override
    public void removed() {
        super.removed();
        ClientGangCache.removeUpdateListener();
    }

    private void onCacheUpdated() {
        boolean wasInGang = hasGang;
        updateState();
        if (wasInGang != hasGang) {
            currentPage = SubPage.INBOX;
            scrollOffset = 0;
        }
        dataReceivedAt = System.currentTimeMillis();
        rebuildWidgets();
    }

    private void updateState() {
        hasGang = ClientGangCache.hasGang();
    }

    private void sendActionAndRefresh(GangActionPacket packet) {
        GangNetworkHandler.sendToServer(packet);
        GangNetworkHandler.sendToServer(new RequestGangDataPacket());
        GangNetworkHandler.sendToServer(new RequestGangListPacket());
    }

    // ═══════════════════════════════════════════════════════════
    // WIDGET SETUP (per Page)
    // ═══════════════════════════════════════════════════════════

    @Override
    protected void rebuildWidgets() {
        // neue Serverdaten bauen die Seite neu auf: schon Getipptes behalten
        EditBox[] old = {createNameInput, createTagInput, inviteInput, feeInput};
        String[] typed = new String[old.length];
        for (int i = 0; i < old.length; i++) typed[i] = old[i] == null ? "" : old[i].getValue();
        clearWidgets();
        createNameInput = null;
        createTagInput = null;
        inviteInput = null;
        feeInput = null;

        buildWidgets();

        EditBox[] built = {createNameInput, createTagInput, inviteInput, feeInput};
        for (int i = 0; i < built.length; i++) {
            if (built[i] != null) built[i].setValue(typed[i]);
        }
    }

    private void buildWidgets() {

        if (!hasGang) {
            buildNoGangWidgets();
            return;
        }

        int footerY = contentBottom + 5;

        // Zurueck-Button (alle Seiten)
        if (currentPage == SubPage.INBOX) {
            addRenderableWidget(new UiButton(leftPos + 8, topPos + HEIGHT - 23, 50, 18, Component.translatable("gui.common.back"), b -> {
                if (minecraft != null) minecraft.setScreen(parentScreen);
            }, UiButton.Style.NORMAL));
        } else {
            addRenderableWidget(new UiButton(leftPos + 5, footerY, 20, 18, Component.literal("\u25C0"), b -> {
                navigateTo(SubPage.INBOX);
            }, UiButton.Style.NORMAL));
        }

        // Refresh-Button (alle Seiten)
        addRenderableWidget(new UiButton(leftPos + 179, footerY, 57, 18, Component.translatable("gui.app.gang.reload"), b -> {
            GangNetworkHandler.sendToServer(new RequestGangDataPacket());
            GangNetworkHandler.sendToServer(new RequestGangListPacket());
        }, UiButton.Style.NORMAL));

        // Page-spezifische Widgets
        switch (currentPage) {
            case MEMBERS -> buildMembersWidgets(footerY);
            case HEADQUARTERS -> buildHeadquartersWidgets(footerY);
            default -> {}
        }
    }

    private void buildNoGangWidgets() {
        int cx = leftPos + 15;
        int cy = contentTop + 3;

        // Card 1: Gang gruenden - Inputs
        createNameInput = new EditBox(this.font, cx + 3, cy + 40, 140, 14, de.rolandsw.schedulemc.util.Tx.c("Name"));
        createNameInput.setMaxLength(20);
        createNameInput.setHint(de.rolandsw.schedulemc.util.Tx.c("Gang name..."));
        addRenderableWidget(createNameInput);

        createTagInput = new EditBox(this.font, cx + 3, cy + 70, 55, 14, de.rolandsw.schedulemc.util.Tx.c("Tag"));
        createTagInput.setMaxLength(5);
        createTagInput.setHint(de.rolandsw.schedulemc.util.Tx.c("TAG"));
        addRenderableWidget(createTagInput);

        addRenderableWidget(new UiButton(cx + 62, cy + 70, 80, 14, de.rolandsw.schedulemc.util.Tx.c("§a✓ Create"), b -> {
            String name = createNameInput.getValue().trim();
            String tag = createTagInput.getValue().trim().toUpperCase();
            if (!name.isEmpty() && !tag.isEmpty() && tag.length() >= 2) {
                sendActionAndRefresh(GangActionPacket.create(name, tag, "RED"));
            }
        }, UiButton.Style.NORMAL));

        // Card 2: Gang beitreten (cy + 98)
        addRenderableWidget(new UiButton(cx + 3, cy + 96 + 40, 160, 14, de.rolandsw.schedulemc.util.Tx.c("§e✓ Accept invite"), b -> {
            sendActionAndRefresh(GangActionPacket.acceptInvite(UUID.randomUUID()));
        }, UiButton.Style.NORMAL));

        // Zurueck-Button (Footer)
        addRenderableWidget(new UiButton(leftPos + 8, topPos + HEIGHT - 23, 50, 18, Component.translatable("gui.common.back"), b -> {
            if (minecraft != null) minecraft.setScreen(parentScreen);
        }, UiButton.Style.NORMAL));
    }

    private void buildMembersWidgets(int footerY) {
        SyncGangDataPacket data = ClientGangCache.getMyGangData();
        if (data == null) return;

        if (data.canInvite()) {
            inviteInput = new EditBox(this.font, leftPos + 29, footerY, 66, 18, de.rolandsw.schedulemc.util.Tx.c("Invite"));
            inviteInput.setMaxLength(16);
            inviteInput.setHint(de.rolandsw.schedulemc.util.Tx.c("Invite..."));
            addRenderableWidget(inviteInput);

            addRenderableWidget(new UiButton(leftPos + 98, footerY, 18, 18, Component.literal("\u00A7a+"), b -> {
                if (inviteInput != null && !inviteInput.getValue().trim().isEmpty()) {
                    sendActionAndRefresh(GangActionPacket.inviteByName(inviteInput.getValue().trim()));
                    inviteInput.setValue("");
                }
            }, UiButton.Style.NORMAL));
        }

        addRenderableWidget(new UiButton(leftPos + 119, footerY, 57, 18, de.rolandsw.schedulemc.util.Tx.c("§cLeave"), b -> {
            sendActionAndRefresh(GangActionPacket.leave());
        }, UiButton.Style.NORMAL));
    }

    private void buildHeadquartersWidgets(int footerY) {
        SyncGangDataPacket data = ClientGangCache.getMyGangData();
        if (data == null || !data.canDisband()) return;

        feeInput = new EditBox(this.font, leftPos + 29, footerY, 45, 18, de.rolandsw.schedulemc.util.Tx.c("Fee"));
        feeInput.setMaxLength(5);
        feeInput.setHint(Component.literal(String.valueOf(data.getWeeklyFee())));
        feeInput.setFilter(s -> DIGITS_ONLY.matcher(s).matches());
        addRenderableWidget(feeInput);

        addRenderableWidget(new UiButton(leftPos + 77, footerY, 18, 18, Component.literal("\u00A7a" + de.rolandsw.schedulemc.util.MoneyFormat.formatNoDecimal(0).replaceAll("[0-9.,\\s]", "")), b -> {
            if (feeInput != null && !feeInput.getValue().trim().isEmpty()) {
                sendActionAndRefresh(GangActionPacket.setFee(Integer.parseInt(feeInput.getValue().trim())));
                feeInput.setValue("");
            }
        }, UiButton.Style.NORMAL));

        addRenderableWidget(new UiButton(leftPos + 98, footerY, 62, 18, de.rolandsw.schedulemc.util.Tx.c("§4Disband"), b -> {
            sendActionAndRefresh(GangActionPacket.disband());
        }, UiButton.Style.NORMAL));
    }

    // ═══════════════════════════════════════════════════════════
    // RENDER
    // ═══════════════════════════════════════════════════════════

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);

        String header = Component.translatable("gui.app.gang.page.inbox").getString();
        if (!hasGang) {
            header = de.rolandsw.schedulemc.util.Tx.s("§f§lGang app");
        } else if (currentPage != SubPage.INBOX) {
            header = currentPage.localizedTitle();
        } else if (ClientGangCache.getMyGangData() != null) {
            header = ClientGangCache.getMyGangData().getGangName();
        }
        PhoneScreen.chrome(g, this.font, leftPos, topPos, header);

        if (!hasGang) {
            renderNoGangView(g);
        } else {
            renderCurrentPage(g, mouseX, mouseY);
        }

        super.render(g, mouseX, mouseY, partialTick);
    }

    private int getGangHeaderColor(int colorOrdinal) {
        return switch (colorOrdinal) {
            case 1 -> 0xFF993300; // GOLD/Orange
            case 2 -> 0xFF336633; // Dark Green
            case 3 -> 0xFF336666; // Teal
            case 4 -> 0xFF663333; // Dark Red
            case 5 -> 0xFF553366; // Purple
            case 6 -> 0xFF664400; // Brown/Gold
            case 9 -> 0xFF003366; // Blue
            case 10 -> 0xFF006633; // Green
            case 11 -> 0xFF006666; // Cyan
            case 12 -> 0xFF660033; // Red
            case 13 -> 0xFF660066; // Magenta
            case 14 -> 0xFF663300; // Dark Orange
            default -> 0xFF333333; // Gray
        };
    }

    private void renderCurrentPage(GuiGraphics g, int _mouseX, int _mouseY) {
        // Scrollbarer Content
        g.enableScissor(leftPos, contentTop, leftPos + WIDTH, contentBottom);

        int totalHeight = switch (currentPage) {
            case INBOX -> renderInbox(g);
            case HEADQUARTERS -> renderHeadquarters(g);
            case MISSIONS -> renderMissions(g);
            case RIVALS -> renderRivals(g);
            case MEMBERS -> renderMembers(g);
            case PERKS -> renderPerks(g);
            case REPORT -> renderBericht(g);
        };

        g.disableScissor();

        // Scroll
        int visibleH = contentBottom - contentTop;
        maxScroll = Math.max(0, totalHeight - visibleH);
        scrollOffset = Math.max(0, Math.min(maxScroll, scrollOffset));

        if (maxScroll > 0) {
            int barH = Math.max(15, visibleH * visibleH / (visibleH + maxScroll));
            int barY = contentTop + (scrollOffset * (visibleH - barH) / maxScroll);
            g.fill(leftPos + WIDTH - 5, contentTop, leftPos + WIDTH - 2, contentBottom, 0x33FFFFFF);
            g.fill(leftPos + WIDTH - 5, barY, leftPos + WIDTH - 2, barY + barH, 0xAAFFFFFF);
        }
    }

    // ═══════════════════════════════════════════════════════════
    // NO GANG VIEW
    // ═══════════════════════════════════════════════════════════

    private void renderNoGangView(GuiGraphics g) {
        int cx = leftPos + 12;
        int cy = contentTop + 2;

        // ═══ CARD 1: Gang gruenden ═══
        g.fill(leftPos + 5, cy, leftPos + WIDTH - 5, cy + 90, 0xFF141A00);
        g.fill(leftPos + 5, cy, leftPos + WIDTH - 5, cy + 1, 0x33FFAA00);
        g.drawString(this.font,de.rolandsw.schedulemc.util.Tx.s("§6⌂ §l§6Create gang"), cx, cy + 4, 0xFFAA00);
        g.drawString(this.font,de.rolandsw.schedulemc.util.Tx.s("§8└─ Requirement: §eLv.15 §8+ §a%s", de.rolandsw.schedulemc.util.MoneyFormat.formatNoDecimal(25000)), cx + 3, cy + 16, 0x888888);
        g.drawString(this.font,de.rolandsw.schedulemc.util.Tx.s("§7Name:"), cx + 3, cy + 32, 0xAAAAAA);
        g.drawString(this.font,de.rolandsw.schedulemc.util.Tx.s("§7Tag (2-5):"), cx + 3, cy + 62, 0xAAAAAA);

        cy += 96;

        // ═══ CARD 2: Gang beitreten ═══
        g.fill(leftPos + 5, cy, leftPos + WIDTH - 5, cy + 55, 0xFF001020);
        g.fill(leftPos + 5, cy, leftPos + WIDTH - 5, cy + 1, 0x3355AAFF);
        g.drawString(this.font,de.rolandsw.schedulemc.util.Tx.s("§b☺ §l§bJoin gang"), cx, cy + 4, 0x55AAFF);
        g.drawString(this.font,de.rolandsw.schedulemc.util.Tx.s("§8└─ Requirement: §eLv.5 §8+ §a%s", de.rolandsw.schedulemc.util.MoneyFormat.formatNoDecimal(2500)), cx + 3, cy + 16, 0x888888);
        g.drawString(this.font, UiTheme.fit(this.font, de.rolandsw.schedulemc.util.Tx.s("§8└─ A member has to invite you!"), WIDTH - 22), cx + 3, cy + 28, 0x888888);

        cy += 58;

        int listTop = cy;
        g.enableScissor(leftPos, listTop, leftPos + WIDTH, contentBottom);
        cy -= scrollOffset;

        // ═══ CARD 3: Membership fee system ═══
        g.fill(leftPos + 5, cy, leftPos + WIDTH - 5, cy + 55, 0xFF140014);
        g.fill(leftPos + 5, cy, leftPos + WIDTH - 5, cy + 1, 0x33FF55FF);
        g.drawString(this.font,de.rolandsw.schedulemc.util.Tx.s("§d✦ §l§dWeekly fee tiers"), cx, cy + 4, 0xFF55FF);
        g.drawString(this.font,de.rolandsw.schedulemc.util.Tx.s("§8Boss sets fee (0-%s/week)", de.rolandsw.schedulemc.util.MoneyFormat.formatNoDecimal(10000)), cx + 3, cy + 16, 0x888888);
        g.drawString(this.font,de.rolandsw.schedulemc.util.Tx.s("§cRecruit: §f100%% §8| §eMember: §f50%%"), cx + 3, cy + 28, 0xFFFFFF);
        g.drawString(this.font,de.rolandsw.schedulemc.util.Tx.s("§bUnderboss: §f10%% §8| §6Boss: §aexempt"), cx + 3, cy + 40, 0xFFFFFF);

        cy += 58;

        // ═══ CARD 4: Server-Gangs ═══
        int listHeight = renderGangListStandalone(g, cy);
        g.disableScissor();
        maxScroll = Math.max(0, cy + listHeight + scrollOffset - contentBottom);
        scrollOffset = Math.min(scrollOffset, maxScroll);
    }

    private int renderGangListStandalone(GuiGraphics g, int startY) {
        List<SyncGangListPacket.GangListEntry> gangs = ClientGangCache.getGangList();
        if (gangs.isEmpty()) return 0;

        int cardH = 15 + Math.min(gangs.size(), 5) * 13 + (gangs.size() > 5 ? 12 : 0);
        g.fill(leftPos + 5, startY, leftPos + WIDTH - 5, startY + cardH, 0xFF0D1117);
        g.fill(leftPos + 5, startY, leftPos + WIDTH - 5, startY + 1, 0x33FF5555);
        g.drawString(this.font,de.rolandsw.schedulemc.util.Tx.s("§c⚔ §l§cGangs on the server"), leftPos + 12, startY + 4, 0xFF5555);

        int y = startY + 16;
        int shown = Math.min(gangs.size(), 5);
        for (int i = 0; i < shown; i++) {
            SyncGangListPacket.GangListEntry gang = gangs.get(i);
            String tc = getColorForOrdinal(gang.colorOrdinal());
            g.drawString(this.font, "\u00A78#" + gang.rank() + " " + tc + "[" + gang.tag() + "] \u00A7f" + gang.name() +
                    " \u00A77Lv." + gang.level() + " \u00A78(" + gang.memberCount() + ")",
                    leftPos + 12, y, 0xFFFFFF);
            y += 13;
        }
        if (gangs.size() > shown) {
            g.drawString(this.font,de.rolandsw.schedulemc.util.Tx.s("§8...and %s more", (gangs.size() - shown)), leftPos + 12, y, 0x888888);
        }
        return cardH;
    }

    // ═══════════════════════════════════════════════════════════
    // PAGE: INBOX
    // ═══════════════════════════════════════════════════════════

    private int renderInbox(GuiGraphics g) {
        SyncGangDataPacket data = ClientGangCache.getMyGangData();
        if (data == null || !data.hasGang()) return 0;

        int y = contentTop - scrollOffset + 2;
        int startY = y;
        int rowLeft = leftPos + 3;
        int rowRight = leftPos + WIDTH - 3;

        // ═══ QUICK-STATS BAR ═══
        if (y > contentTop - 20 && y < contentBottom + 20) {
            g.fill(rowLeft, y, rowRight, y + 18, 0xFF0D1117);
            g.fill(rowLeft, y + 18, rowRight, y + 19, 0x33FFFFFF);
            g.drawString(this.font, "\u00A76Lv." + data.getGangLevel(), rowLeft + 4, y + 5, 0xFFAA00);
            g.drawString(this.font, "\u00A7a" + de.rolandsw.schedulemc.util.MoneyFormat.formatNoDecimal(data.getGangBalance()), rowLeft + 45, y + 5, 0x55FF55);
            int online = (int) data.getMembers().stream().filter(SyncGangDataPacket.GangMemberInfo::online).count();
            g.drawString(this.font,de.rolandsw.schedulemc.util.Tx.s("§f%s/%s §aonline", online, data.getMemberCount()), rowLeft + 110, y + 5, 0xFFFFFF);
            String reputation = "\u00A76\u2605 " + GangReputation.getForLevel(data.getGangLevel()).getFormattedName();
            g.drawString(this.font, reputation, rowRight - this.font.width(reputation) - 4, y + 5, 0xFFFFFF);
        }
        y += 22;

        // ═══ INBOX ROWS ═══
        // Zeile 1: Gang HQ
        int done = data.getCompletedMissionCount();
        int total = data.getMissions().size();
        List<SyncGangListPacket.GangListEntry> gangs = ClientGangCache.getGangList();
        int ownRank = 0;
        for (SyncGangListPacket.GangListEntry ge : gangs) {
            if (ge.name().equals(data.getGangName())) { ownRank = ge.rank(); break; }
        }
        int onlineCount = (int) data.getMembers().stream().filter(SyncGangDataPacket.GangMemberInfo::online).count();

        y = renderInboxRow(g, y, rowLeft, rowRight, "\u2302", 0xFFFF8800,
                de.rolandsw.schedulemc.util.Tx.s("Gang HQ"), de.rolandsw.schedulemc.util.Tx.s("§a%s §8bank | Lv.%s", de.rolandsw.schedulemc.util.MoneyFormat.formatNoDecimal(data.getGangBalance()), data.getGangLevel()),
                0xFF1A1400);

        // Zeile 2: Missions
        String missionPreview = done >= total && total > 0 ? "\u00A7a" + de.rolandsw.schedulemc.util.Tx.s("Claim rewards!") :
                "\u00A7a" + done + "/" + total + " \u00A78" + de.rolandsw.schedulemc.util.Tx.s("done") + " | " + getShortTimerString(data);
        y = renderInboxRow(g, y, rowLeft, rowRight, "\u2606", 0xFFFFFF55,
                de.rolandsw.schedulemc.util.Tx.s("Missions"), missionPreview,
                0xFF141A00);

        // Zeile 3: Rivalen
        String rivalInfo = ownRank > 0 ? "\u00A7e" + de.rolandsw.schedulemc.util.Tx.s("Rank #%s", ownRank) + " \u00A78| " + de.rolandsw.schedulemc.util.Tx.s("%s gangs", gangs.size())
                : de.rolandsw.schedulemc.util.Tx.s("§8%s gangs on the server", gangs.size());
        y = renderInboxRow(g, y, rowLeft, rowRight, "\u2694", 0xFFFF5555,
                de.rolandsw.schedulemc.util.Tx.s("Rivals"), rivalInfo,
                0xFF1A0000);

        // Zeile 4: Members
        y = renderInboxRow(g, y, rowLeft, rowRight, "\u263A", 0xFF55AAFF,
                de.rolandsw.schedulemc.util.Tx.s("Members"), "\u00A7a" + de.rolandsw.schedulemc.util.Tx.s("%s online", onlineCount) + " \u00A78| " + data.getMemberCount() + "/" + data.getMaxMembers(),
                0xFF001020);

        // Zeile 5: Perks
        int freePerks = data.getAvailablePerkPoints();
        String perkInfo = freePerks > 0 ? de.rolandsw.schedulemc.util.Tx.s("§a%s points available!", freePerks) :
                de.rolandsw.schedulemc.util.Tx.s("§8%s/%s unlocked", data.getUnlockedPerks().size(), GangLevelRequirements.getAvailablePerkPoints(data.getGangLevel()));
        y = renderInboxRow(g, y, rowLeft, rowRight, "\u2726", 0xFFFF55FF,
                de.rolandsw.schedulemc.util.Tx.s("Perks & Upgrades"), perkInfo,
                freePerks > 0 ? 0xFF1A0A1A : 0xFF140014);

        // Zeile 6: Weekly report
        y = renderInboxRow(g, y, rowLeft, rowRight, "\u2261", 0xFF55FF55,
                de.rolandsw.schedulemc.util.Tx.s("Weekly report"), "\u00A7a+" + data.getWeekXPGained() + " XP \u00A78| \u00A7a+" + de.rolandsw.schedulemc.util.MoneyFormat.formatNoDecimal(data.getWeekMoneyEarned()),
                0xFF001A00);

        return y - startY + scrollOffset;
    }

    private int renderInboxRow(GuiGraphics g, int y, int rowLeft, int rowRight,
                                String icon, int iconColor, String title, String subtitle, int bgColor) {
        if (y > contentTop - INBOX_ROW_HEIGHT && y < contentBottom + INBOX_ROW_HEIGHT) {
            // Hintergrund
            g.fill(rowLeft, y + 1, rowRight, y + INBOX_ROW_HEIGHT - 1, bgColor);
            // Trennlinie unten
            g.fill(rowLeft, y + INBOX_ROW_HEIGHT - 1, rowRight, y + INBOX_ROW_HEIGHT, 0x22FFFFFF);

            // Icon-Box (links, farbiges Quadrat)
            int iconBoxSize = INBOX_ROW_HEIGHT - 8;
            g.fill(rowLeft + 4, y + 4, rowLeft + 4 + iconBoxSize, y + 4 + iconBoxSize, iconColor & 0x44FFFFFF);
            g.fill(rowLeft + 5, y + 5, rowLeft + 3 + iconBoxSize, y + 3 + iconBoxSize, iconColor & 0x22FFFFFF);
            g.drawCenteredString(this.font, icon, rowLeft + 4 + iconBoxSize / 2, y + 7, iconColor);

            // Titel + Subtitle
            int textX = rowLeft + iconBoxSize + 10;
            g.drawString(this.font, "\u00A7f\u00A7l" + title, textX, y + 5, 0xFFFFFF);
            g.drawString(this.font, UiTheme.fit(this.font, subtitle, rowRight - textX - 12), textX, y + 17, 0xAAAAAA);

            // Pfeil rechts (>)
            g.drawString(this.font, "\u00A77\u25B6", rowRight - 12, y + 10, 0xAAAAAA);
        }
        return y + INBOX_ROW_HEIGHT;
    }

    // ═══════════════════════════════════════════════════════════
    // PAGE: HEADQUARTERS
    // ═══════════════════════════════════════════════════════════

    private int renderHeadquarters(GuiGraphics g) {
        SyncGangDataPacket data = ClientGangCache.getMyGangData();
        if (data == null || !data.hasGang()) return 0;

        int y = contentTop - scrollOffset + 5;
        int startY = y;
        int cx = leftPos + WIDTH / 2;

        // Gang-Name + Tag
        g.drawCenteredString(this.font, formatGangTag(data) + " \u00A7f\u00A7l" + data.getGangName(), cx, y, 0xFFFFFF);
        y += 13;

        // Level + Reputation
        GangReputation rep = GangReputation.getForLevel(data.getGangLevel());
        g.drawCenteredString(this.font, "\u00A76Lv." + data.getGangLevel() + " \u00A77| " + rep.getFormattedName(), cx, y, 0xFFFFFF);
        y += 13;

        // XP-Bar
        int barX = leftPos + 15;
        int barW = WIDTH - 30;
        int filled = (int) (barW * data.getGangProgress());
        g.fill(barX, y, barX + barW, y + 7, 0xFF333333);
        if (filled > 0) {
            int barCol = data.getGangLevel() >= 25 ? 0xFFFFAA00 : (data.getGangLevel() >= 15 ? 0xFF00AAFF : 0xFF00AA00);
            g.fill(barX, y, barX + filled, y + 7, barCol);
        }
        g.drawCenteredString(this.font, String.format("%.0f%%", data.getGangProgress() * 100), cx, y - 1, 0xFFFFFF);
        y += 14;

        // Stats
        int halfW = WIDTH / 2;
        g.drawString(this.font,de.rolandsw.schedulemc.util.Tx.s("§8Bank: §a%s", de.rolandsw.schedulemc.util.MoneyFormat.formatNoDecimal(data.getGangBalance())), leftPos + 15, y, 0xFFFFFF);
        g.drawString(this.font,de.rolandsw.schedulemc.util.Tx.s("§8Members: §f%s/%s", data.getMemberCount(), data.getMaxMembers()), leftPos + halfW, y, 0xFFFFFF);
        y += 11;
        g.drawString(this.font,de.rolandsw.schedulemc.util.Tx.s("§8Territory: §f%s/%s", data.getTerritoryCount(), data.getMaxTerritory()), leftPos + 15, y, 0xFFFFFF);
        g.drawString(this.font,de.rolandsw.schedulemc.util.Tx.s("§8Perks: §f%s/%s", data.getUnlockedPerks().size(), GangLevelRequirements.getAvailablePerkPoints(data.getGangLevel())), leftPos + halfW, y, 0xFFFFFF);
        y += 14;

        // Fee
        int fee = data.getWeeklyFee();
        if (fee > 0) {
            int myRank = data.getMyRankPriority();
            double mult = switch (myRank) { case 4 -> 0.0; case 3 -> 0.10; case 2 -> 0.50; default -> 1.0; };
            int myFee = (int) Math.ceil(fee * mult);
            String feeText = myFee > 0
                    ? de.rolandsw.schedulemc.util.Tx.s("§8Fee: §e%s/week §7(yours: §a%s§7)", de.rolandsw.schedulemc.util.MoneyFormat.formatNoDecimal(fee), de.rolandsw.schedulemc.util.MoneyFormat.formatNoDecimal(myFee))
                    : de.rolandsw.schedulemc.util.Tx.s("§8Fee: §e%s/week §7(you: §aexempt§7)", de.rolandsw.schedulemc.util.MoneyFormat.formatNoDecimal(fee));
            g.drawString(this.font, feeText, leftPos + 15, y, 0xFFFFFF);
        } else {
            g.drawString(this.font,de.rolandsw.schedulemc.util.Tx.s("§8Fee: §ano fee"), leftPos + 15, y, 0xFFFFFF);
        }
        y += 14;

        // Trennlinie
        g.fill(leftPos + 10, y, leftPos + WIDTH - 10, y + 1, 0x44FFFFFF);
        y += 8;

        // Level discount-Info
        g.drawString(this.font,de.rolandsw.schedulemc.util.Tx.s("§6§lLevel discount"), leftPos + 15, y, 0xFFAA00);
        y += 12;
        g.drawString(this.font,de.rolandsw.schedulemc.util.Tx.s("§cRecruit: §f100%% §8| §eMember: §f50%%"), leftPos + 15, y, 0xFFFFFF);
        y += 11;
        g.drawString(this.font,de.rolandsw.schedulemc.util.Tx.s("§bUnderboss: §f10%% §8| §6Boss: §aexempt"), leftPos + 15, y, 0xFFFFFF);
        y += 18;

        return y - startY + scrollOffset;
    }

    // ═══════════════════════════════════════════════════════════
    // PAGE: MISSIONS
    // ═══════════════════════════════════════════════════════════

    private int renderMissions(GuiGraphics g) {
        SyncGangDataPacket data = ClientGangCache.getMyGangData();
        if (data == null || !data.hasGang()) return 0;

        int y = contentTop - scrollOffset + 3;
        int startY = y;

        // Timer-Leiste
        g.fill(leftPos + 5, y, leftPos + WIDTH - 5, y + 12, 0x33FFFFFF);
        long elapsed = System.currentTimeMillis() - dataReceivedAt;
        String h = "\u00A7e\u23F1" + MissionType.formatTimer(Math.max(0, data.getHourlyResetMs() - elapsed));
        String d = "\u00A7a\u2600" + MissionType.formatTimer(Math.max(0, data.getDailyResetMs() - elapsed));
        String w = "\u00A76\u2605" + MissionType.formatTimer(Math.max(0, data.getWeeklyResetMs() - elapsed));
        g.drawString(this.font, h + " \u00A78| " + d + " \u00A78| " + w, leftPos + 10, y + 2, 0xFFFFFF);
        y += 16;

        // Hourly Missions
        y = renderMissionCategory(g, data, y, 0, "\u00A7e\u00A7l\u23F1 " + de.rolandsw.schedulemc.util.Tx.s("Hourly"), 0x33FFAA00);
        // Daily Missions
        y = renderMissionCategory(g, data, y, 1, "\u00A7a\u00A7l\u2600 " + de.rolandsw.schedulemc.util.Tx.s("Daily"), 0x3300AA00);
        // Weekly Missions
        y = renderMissionCategory(g, data, y, 2, "\u00A76\u00A7l\u2605 " + de.rolandsw.schedulemc.util.Tx.s("Weekly"), 0x33FF8800);

        return y - startY + scrollOffset;
    }

    private int renderMissionCategory(GuiGraphics g, SyncGangDataPacket data, int y, int typeOrd, String header, int headerBg) {
        List<SyncGangDataPacket.MissionInfo> missions = data.getMissionsByType(typeOrd);
        int yPos = y;

        if (yPos > contentTop - 16 && yPos < contentBottom + 16) {
            g.fill(leftPos + 5, yPos, leftPos + WIDTH - 5, yPos + 14, headerBg);
            g.drawString(this.font, header, leftPos + 10, yPos + 3, 0xFFFFFF);
        }
        yPos += 16;

        if (missions.isEmpty()) {
            if (yPos > contentTop - 12 && yPos < contentBottom + 12) {
                g.drawString(this.font,de.rolandsw.schedulemc.util.Tx.s("§8No missions."), leftPos + 15, yPos, 0x888888);
            }
            yPos += 14;
        } else {
            for (SyncGangDataPacket.MissionInfo mi : missions) {
                if (yPos > contentTop - MISSION_CARD_HEIGHT && yPos < contentBottom + MISSION_CARD_HEIGHT) {
                    int bg = mi.claimable() ? 0x4400AA00 : (mi.completed() ? 0x3300AA00 : 0x22333333);
                    g.fill(leftPos + 8, yPos, leftPos + WIDTH - 8, yPos + MISSION_CARD_HEIGHT - 2, bg);

                    String icon = mi.claimable() ? "\u00A7a\u2713 " : (mi.completed() ? "\u00A72\u2713 " : "\u00A7e\u25B6 ");
                    g.drawString(this.font, UiTheme.fit(this.font, icon + "\u00A7f" + mi.description(), WIDTH - 26), leftPos + 12, yPos + 2, 0xFFFFFF);

                    // Fortschrittsbalken
                    int barX = leftPos + 12;
                    int barW = WIDTH - 75;
                    double prog = mi.getProgressPercent();
                    int filledW = (int) (barW * Math.min(1.0, prog));
                    g.fill(barX, yPos + 13, barX + barW, yPos + 18, 0xFF333333);
                    if (filledW > 0) {
                        g.fill(barX, yPos + 13, barX + filledW, yPos + 18, mi.completed() ? 0xFF00AA00 : 0xFFFFAA00);
                    }
                    g.drawString(this.font, "\u00A77" + mi.currentProgress() + "/" + mi.targetAmount(),
                            barX + barW + 3, yPos + 12, 0xAAAAAA);

                    // Belohnung
                    StringBuilder rewardSb = new StringBuilder("\u00A7e+").append(mi.xpReward()).append("XP");
                    if (mi.moneyReward() > 0) rewardSb.append(" \u00A7a+").append(de.rolandsw.schedulemc.util.MoneyFormat.formatNoDecimal(mi.moneyReward()));
                    String reward = rewardSb.toString();
                    g.drawString(this.font, reward, leftPos + 12, yPos + 21, 0xFFFFFF);

                    if (mi.claimable()) {
                        g.drawString(this.font,de.rolandsw.schedulemc.util.Tx.s("§e[Collect!]"), leftPos + WIDTH - 60, yPos + 21, 0xFFFF55);
                    } else if (mi.startable() || mi.running()) {
                        String label = mi.running() ? de.rolandsw.schedulemc.util.Tx.s("§a[Running]")
                                : de.rolandsw.schedulemc.util.Tx.s("§b[Start]");
                        g.drawString(this.font, label, leftPos + WIDTH - 12 - this.font.width(label), yPos + 21, 0xFFFFFF);
                    }
                }
                yPos += MISSION_CARD_HEIGHT;
            }

            // Bonus-Check
            long completedCount = missions.stream().filter(SyncGangDataPacket.MissionInfo::completed).count();
            MissionType mt = MissionType.values()[typeOrd];
            if (yPos > contentTop - 14 && yPos < contentBottom + 14) {
                if (completedCount >= mt.getMissionCount()) {
                    g.drawString(this.font,de.rolandsw.schedulemc.util.Tx.s("§a§l✓ BONUS: +%sXP +%s", mt.getBonusXP(), de.rolandsw.schedulemc.util.MoneyFormat.formatNoDecimal(mt.getBonusMoney())),
                            leftPos + 15, yPos, 0x55FF55);
                } else {
                    g.drawString(this.font,de.rolandsw.schedulemc.util.Tx.s("§8All %s = bonus +%sXP (%s/%s)", mt.getMissionCount(), mt.getBonusXP(), completedCount, mt.getMissionCount()), leftPos + 15, yPos, 0x888888);
                }
            }
            yPos += 16;
        }
        return yPos;
    }

    // ═══════════════════════════════════════════════════════════
    // PAGE: RIVALS
    // ═══════════════════════════════════════════════════════════

    private int renderRivals(GuiGraphics g) {
        SyncGangDataPacket data = ClientGangCache.getMyGangData();
        if (data == null || !data.hasGang()) return 0;

        List<SyncGangListPacket.GangListEntry> gangs = ClientGangCache.getGangList();

        int y = contentTop - scrollOffset + 3;
        int startY = y;

        // Eigener Rang finden
        int ownRank = 0;
        for (SyncGangListPacket.GangListEntry ge : gangs) {
            if (ge.name().equals(data.getGangName())) { ownRank = ge.rank(); break; }
        }
        if (y > contentTop - 14 && y < contentBottom + 14) {
            g.drawString(this.font,de.rolandsw.schedulemc.util.Tx.s("§7Your rank: §e§l#%s", ownRank), leftPos + 10, y, 0xFFFFFF);
        }
        y += 16;

        // Nach Bedrohungslevel gruppieren
        int lastThreat = -1;
        for (SyncGangListPacket.GangListEntry ge : gangs) {
            boolean isOwn = ge.name().equals(data.getGangName());

            // Bedrohungs-Header
            if (!isOwn && ge.threatLevel() != lastThreat) {
                lastThreat = ge.threatLevel();
                if (y > contentTop - 14 && y < contentBottom + 14) {
                    String tHeader = switch (ge.threatLevel()) {
                        case 2 -> "\u00A7c\u00A7l\u26A0 " + de.rolandsw.schedulemc.util.Tx.s("HIGH THREAT");
                        case 1 -> "\u00A7e\u00A7l\u25CF " + de.rolandsw.schedulemc.util.Tx.s("MEDIUM");
                        default -> "\u00A7a\u00A7l\u25CB " + de.rolandsw.schedulemc.util.Tx.s("LOW");
                    };
                    g.fill(leftPos + 5, y, leftPos + WIDTH - 5, y + 1, 0x44FFFFFF);
                    y += 4;
                    g.drawString(this.font, tHeader, leftPos + 10, y, 0xFFFFFF);
                    y += 13;
                } else {
                    y += 17;
                }
            }

            if (y > contentTop - 40 && y < contentBottom + 40) {
                if (isOwn) {
                    // Eigene Gang hervorgehoben
                    g.fill(leftPos + 8, y, leftPos + WIDTH - 8, y + 14, 0x4400AAFF);
                    g.drawString(this.font,de.rolandsw.schedulemc.util.Tx.s("§e#%s §b▶ %s[%s] §f%s §8(YOUR GANG)", ge.rank(), getColorForOrdinal(ge.colorOrdinal()), ge.tag(), ge.name()), leftPos + 12, y + 3, 0xFFFFFF);
                    y += 18;
                } else {
                    // Rival-Eintrag
                    int rowBg = switch (ge.threatLevel()) { case 2 -> 0x22CC3333; case 1 -> 0x22CCAA33; default -> 0x22333333; };
                    g.fill(leftPos + 8, y, leftPos + WIDTH - 8, y + 28, rowBg);

                    String arrow = switch (ge.rankChange()) { case 1 -> "\u00A7a\u2191"; case -1 -> "\u00A7c\u2193"; default -> "\u00A7e\u2192"; };
                    String tc = getColorForOrdinal(ge.colorOrdinal());
                    g.drawString(this.font, "\u00A7e#" + ge.rank() + " " + arrow + " " +
                            tc + "[" + ge.tag() + "] \u00A7f" + ge.name(),
                            leftPos + 12, y + 2, 0xFFFFFF);

                    // Stats-Zeile
                    g.drawString(this.font,de.rolandsw.schedulemc.util.Tx.s("§8Lv.§f%s §8| %s §8| §f%s mem. §8| §f%s terr.", ge.level(), ge.reputationName(), ge.memberCount(), ge.territoryCount()),
                            leftPos + 12, y + 14, 0x888888);

                    y += 32;
                }
            } else {
                y += isOwn ? 18 : 32;
            }
        }

        if (gangs.isEmpty()) {
            g.drawString(this.font,de.rolandsw.schedulemc.util.Tx.s("§8No other gangs on this server."), leftPos + 15, y, 0x888888);
            y += 14;
        }

        return y - startY + scrollOffset;
    }

    // ═══════════════════════════════════════════════════════════
    // PAGE: MEMBERS
    // ═══════════════════════════════════════════════════════════

    private int renderMembers(GuiGraphics g) {
        SyncGangDataPacket data = ClientGangCache.getMyGangData();
        if (data == null || !data.hasGang()) return 0;

        int y = contentTop - scrollOffset + 3;
        int startY = y;

        int online = (int) data.getMembers().stream().filter(SyncGangDataPacket.GangMemberInfo::online).count();
        g.drawString(this.font,de.rolandsw.schedulemc.util.Tx.s("§8%s/%s members §7| §a%s online", data.getMemberCount(), data.getMaxMembers(), online), leftPos + 10, y, 0xFFFFFF);
        y += 14;

        int myRank = data.getMyRankPriority();
        int fee = data.getWeeklyFee();

        for (SyncGangDataPacket.GangMemberInfo m : data.getMembers()) {
            if (y > contentTop - MEMBER_ROW_HEIGHT && y < contentBottom + MEMBER_ROW_HEIGHT) {
                int bg = m.online() ? 0x2200AA00 : 0x11333333;
                g.fill(leftPos + 8, y, leftPos + WIDTH - 8, y + MEMBER_ROW_HEIGHT - 2, bg);

                // Online-Dot + Rang + Name
                String dot = m.online() ? "\u00A7a\u25CF " : "\u00A78\u25CB ";
                g.drawString(this.font, dot + m.rankColor() + m.rank() + " \u00A7f" + m.name(),
                        leftPos + 12, y + 2, 0xFFFFFF);

                // Rechte Seite: Beitrag + XP + Buttons
                int rightX = leftPos + WIDTH - 12;
                boolean canAct = myRank > m.rankPriority() && m.rankPriority() < 4;

                if (canAct && myRank >= 3) {
                    g.fill(rightX - 11, y + 2, rightX, y + MEMBER_ROW_HEIGHT - 4, 0x55CC3333);
                    g.drawCenteredString(this.font, "\u00A7cX", rightX - 5, y + 3, 0xFF5555);
                    rightX -= 14;
                    if (myRank >= 4) {
                        g.fill(rightX - 11, y + 2, rightX, y + MEMBER_ROW_HEIGHT - 4, 0x5533AA33);
                        g.drawCenteredString(this.font, "\u00A7a\u2191", rightX - 5, y + 3, 0x55FF55);
                        rightX -= 14;
                    }
                }

                // XP + Beitrag
                double mult = switch (m.rankPriority()) { case 4 -> 0.0; case 3 -> 0.10; case 2 -> 0.50; default -> 1.0; };
                int memberFee = (int) Math.ceil(fee * mult);
                StringBuilder infoSb = new StringBuilder("\u00A78+").append(m.contributedXP()).append("XP");
                if (fee > 0) infoSb.append(" \u00A77").append(de.rolandsw.schedulemc.util.MoneyFormat.formatNoDecimal(memberFee));
                String info = infoSb.toString();
                int infoW = this.font.width(info);
                g.drawString(this.font, info, rightX - infoW - 2, y + 2, 0x888888);

                // Row 2 for fee status
                if (fee > 0 && m.rankPriority() < 4) {
                    g.drawString(this.font,de.rolandsw.schedulemc.util.Tx.s("§8Fee/week: §f%s", de.rolandsw.schedulemc.util.MoneyFormat.formatNoDecimal(memberFee)),
                            leftPos + 24, y + 12, 0x888888);
                }
            }
            y += MEMBER_ROW_HEIGHT;
        }

        return y - startY + scrollOffset;
    }

    // ═══════════════════════════════════════════════════════════
    // PAGE: PERKS
    // ═══════════════════════════════════════════════════════════

    private int renderPerks(GuiGraphics g) {
        SyncGangDataPacket data = ClientGangCache.getMyGangData();
        if (data == null || !data.hasGang()) return 0;

        int y = contentTop - scrollOffset + 3;
        int startY = y;

        int available = data.getAvailablePerkPoints();
        int used = data.getUnlockedPerks().size();
        int total = GangLevelRequirements.getAvailablePerkPoints(data.getGangLevel());
        g.drawString(this.font,de.rolandsw.schedulemc.util.Tx.s("§7Points: §a%s free §7(%s/%s)", available, used, total),
                leftPos + 10, y, 0xFFFFFF);
        y += 12;

        if (data.canManagePerks() && available > 0) {
            g.drawString(this.font,de.rolandsw.schedulemc.util.Tx.s("§e§oClick to unlock"), leftPos + 15, y, 0xFFFF55);
            y += 10;
        }

        GangPerk[] perks = GangPerk.values();
        GangPerk.PerkBranch lastBranch = null;

        for (GangPerk perk : perks) {
            if (perk.getBranch() != lastBranch) {
                lastBranch = perk.getBranch();
                if (y > contentTop - 14 && y < contentBottom + 14) {
                    g.drawString(this.font, perk.getBranch().getColorCode() + "\u00A7l" +
                            perk.getBranch().getDisplayName(), leftPos + 12, y + 1, 0xFFFFFF);
                }
                y += 12;
            }

            if (y > contentTop - PERK_ROW_HEIGHT && y < contentBottom + PERK_ROW_HEIGHT) {
                boolean unlocked = data.hasPerk(perk);
                boolean canUnlock = !unlocked && perk.canUnlock(data.getGangLevel()) && available > 0 && data.canManagePerks();

                int bg = unlocked ? 0x3300AA00 : (canUnlock ? 0x33FFAA00 : 0x22222222);
                g.fill(leftPos + 10, y, leftPos + WIDTH - 10, y + PERK_ROW_HEIGHT - 3, bg);

                String icon = unlocked ? "\u00A7a\u2713" : (canUnlock ? "\u00A7e\u25CB" : "\u00A78\u2718");
                String nameCol = unlocked ? "\u00A7a" : (canUnlock ? "\u00A7f" : "\u00A78");
                g.drawString(this.font, icon + " " + nameCol + perk.getDisplayName(), leftPos + 13, y + 2, 0xFFFFFF);

                String lvl = "\u00A77Lv." + perk.getRequiredGangLevel();
                g.drawString(this.font, lvl, leftPos + WIDTH - 15 - this.font.width(lvl), y + 2, 0xFFFFFF);

                String desc = (unlocked ? "\u00A72" : "\u00A78") + perk.getDescription();
                g.drawString(this.font, UiTheme.fit(this.font, desc, WIDTH - 28), leftPos + 13, y + 12, 0x888888);
            }
            y += PERK_ROW_HEIGHT;
        }

        return y - startY + scrollOffset;
    }

    // ═══════════════════════════════════════════════════════════
    // PAGE: WOCHENREPORT
    // ═══════════════════════════════════════════════════════════

    private int renderBericht(GuiGraphics g) {
        SyncGangDataPacket data = ClientGangCache.getMyGangData();
        if (data == null || !data.hasGang()) return 0;

        int y = contentTop - scrollOffset + 3;
        int startY = y;

        // Timer
        long elapsed = System.currentTimeMillis() - dataReceivedAt;
        g.drawString(this.font,de.rolandsw.schedulemc.util.Tx.s("§8Reset in: §f%s", MissionType.formatTimer(
                Math.max(0, data.getWeeklyResetMs() - elapsed))), leftPos + 10, y, 0xFFFFFF);
        y += 16;

        // Zusammenfassung
        g.fill(leftPos + 5, y, leftPos + WIDTH - 5, y + 1, 0x44FFFFFF);
        y += 4;
        g.drawString(this.font,de.rolandsw.schedulemc.util.Tx.s("§e§lSummary"), leftPos + 10, y, 0xFFFF55);
        y += 14;

        g.drawString(this.font,de.rolandsw.schedulemc.util.Tx.s("§8Gang XP gained:   §a+%s", data.getWeekXPGained()), leftPos + 15, y, 0xFFFFFF);
        y += 11;
        g.drawString(this.font,de.rolandsw.schedulemc.util.Tx.s("§8Income:          §a+%s", de.rolandsw.schedulemc.util.MoneyFormat.formatNoDecimal(data.getWeekMoneyEarned())), leftPos + 15, y, 0xFFFFFF);
        y += 11;
        g.drawString(this.font,de.rolandsw.schedulemc.util.Tx.s("§8Fees collected: §a+%s", de.rolandsw.schedulemc.util.MoneyFormat.formatNoDecimal(data.getWeekFeesCollected())), leftPos + 15, y, 0xFFFFFF);
        y += 16;

        // Auftrags-Statistik
        g.fill(leftPos + 5, y, leftPos + WIDTH - 5, y + 1, 0x44FFFFFF);
        y += 4;
        g.drawString(this.font,de.rolandsw.schedulemc.util.Tx.s("§e§lMission statistics"), leftPos + 10, y, 0xFFFF55);
        y += 14;

        g.drawString(this.font,de.rolandsw.schedulemc.util.Tx.s("§8Hourly:   §a%s", data.getWeekHourlyDone()), leftPos + 15, y, 0xFFFFFF);
        y += 11;
        g.drawString(this.font,de.rolandsw.schedulemc.util.Tx.s("§8Daily:     §a%s", data.getWeekDailyDone()), leftPos + 15, y, 0xFFFFFF);
        y += 11;
        g.drawString(this.font,de.rolandsw.schedulemc.util.Tx.s("§8Weekly: §a%s", data.getWeekWeeklyDone()), leftPos + 15, y, 0xFFFFFF);
        y += 11;
        int totalDone = data.getWeekHourlyDone() + data.getWeekDailyDone() + data.getWeekWeeklyDone();
        g.drawString(this.font,de.rolandsw.schedulemc.util.Tx.s("§8Total:       §f%s missions", totalDone), leftPos + 15, y, 0xFFFFFF);
        y += 16;

        // Top-Members
        g.fill(leftPos + 5, y, leftPos + WIDTH - 5, y + 1, 0x44FFFFFF);
        y += 4;
        g.drawString(this.font,de.rolandsw.schedulemc.util.Tx.s("§e§lTop members (XP)"), leftPos + 10, y, 0xFFFF55);
        y += 14;

        List<SyncGangDataPacket.GangMemberInfo> sorted = data.getMembers().stream()
                .sorted((a, b) -> Integer.compare(b.contributedXP(), a.contributedXP()))
                .limit(3).toList();

        String[] medals = {"\u00A7e\u2655 ", "\u00A77\u2655 ", "\u00A76\u2655 "};
        for (int i = 0; i < sorted.size(); i++) {
            SyncGangDataPacket.GangMemberInfo m = sorted.get(i);
            String medal = i < medals.length ? medals[i] : "\u00A78  ";
            g.drawString(this.font, medal + "\u00A7f" + m.name() + " \u00A78+" + m.contributedXP() + "XP",
                    leftPos + 15, y, 0xFFFFFF);
            y += 11;
        }

        y += 10;
        return y - startY + scrollOffset;
    }

    // ═══════════════════════════════════════════════════════════
    // HILFSFUNKTIONEN
    // ═══════════════════════════════════════════════════════════

    private String formatGangTag(SyncGangDataPacket data) {
        int colorOrd = data.getGangColorOrdinal();
        String cc = getColorForOrdinal(colorOrd);
        String stars = GangReputation.getLevelStars(data.getGangLevel());
        if (stars.isEmpty()) return cc + "[" + data.getGangTag() + "]";
        return cc + "[" + data.getGangTag() + " " + stars + cc + "]";
    }

    private static String getColorForOrdinal(int ordinal) {
        net.minecraft.ChatFormatting cf = net.minecraft.ChatFormatting.getById(ordinal);
        return cf != null ? "\u00A7" + cf.getChar() : "\u00A7f";
    }

    private String getShortTimerString(SyncGangDataPacket data) {
        long elapsed = System.currentTimeMillis() - dataReceivedAt;
        return "\u00A7e\u23F1" + MissionType.formatTimer(Math.max(0, data.getHourlyResetMs() - elapsed)) +
                " \u00A78| \u00A7a\u2600" + MissionType.formatTimer(Math.max(0, data.getDailyResetMs() - elapsed)) +
                " \u00A78| \u00A76\u2605" + MissionType.formatTimer(Math.max(0, data.getWeeklyResetMs() - elapsed));
    }

    // ═══════════════════════════════════════════════════════════
    // INPUT HANDLING
    // ═══════════════════════════════════════════════════════════

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (maxScroll > 0) {
            scrollOffset = (int) Math.max(0, Math.min(maxScroll, scrollOffset - delta * SCROLL_SPEED));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && hasGang && mouseY >= contentTop && mouseY < contentBottom) {
            double relY = mouseY - contentTop + scrollOffset;

            switch (currentPage) {
                case INBOX -> { if (handleInboxClick(relY)) return true; }
                case MISSIONS -> { if (handleMissionClick(relY, mouseX)) return true; }
                case MEMBERS -> { if (handleMemberClick(relY, mouseX)) return true; }
                case PERKS -> { if (handlePerkClick(relY, mouseX)) return true; }
                default -> {}
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean handleInboxClick(double relY) {
        // Quick-Stats Bar oben (22px), dann 6 Inbox-Rows
        double afterStats = relY - 22;
        if (afterStats < 0) return false;
        int rowIndex = (int) (afterStats / INBOX_ROW_HEIGHT);
        SubPage[] targets = {SubPage.HEADQUARTERS, SubPage.MISSIONS, SubPage.RIVALS,
                SubPage.MEMBERS, SubPage.PERKS, SubPage.REPORT};
        if (rowIndex >= 0 && rowIndex < targets.length) {
            navigateTo(targets[rowIndex]);
            return true;
        }
        return false;
    }

    private boolean handleMissionClick(double relY, double _mouseX) {
        SyncGangDataPacket data = ClientGangCache.getMyGangData();
        if (data == null) return false;

        // Einfache Klick-Erkennung: Klick auf eine claimable Mission
        double y = 19; // Timer-Leiste
        for (int typeOrd = 0; typeOrd < 3; typeOrd++) {
            y += 16; // Kategorie-Header
            List<SyncGangDataPacket.MissionInfo> missions = data.getMissionsByType(typeOrd);
            if (missions.isEmpty()) {
                y += 14;
            } else {
                for (SyncGangDataPacket.MissionInfo mi : missions) {
                    if (relY >= y && relY < y + MISSION_CARD_HEIGHT && (mi.claimable() || mi.startable())) {
                        sendActionAndRefresh(mi.claimable() ? GangActionPacket.claimMission(mi.missionId())
                                : GangActionPacket.startJob(mi.missionId()));
                        return true;
                    }
                    y += MISSION_CARD_HEIGHT;
                }
                y += 16; // Bonus-Zeile
            }
        }
        return false;
    }

    private boolean handleMemberClick(double relY, double mouseX) {
        SyncGangDataPacket data = ClientGangCache.getMyGangData();
        if (data == null) return false;

        int myRank = data.getMyRankPriority();
        if (myRank < 3) return false;

        double memberStart = 17; // Abstand oben + Kopfzeile, wie in renderMembers
        if (relY < memberStart) return false;
        int memberIndex = (int) ((relY - memberStart) / MEMBER_ROW_HEIGHT);
        List<SyncGangDataPacket.GangMemberInfo> members = data.getMembers();
        if (memberIndex < 0 || memberIndex >= members.size()) return false;

        SyncGangDataPacket.GangMemberInfo member = members.get(memberIndex);
        if (myRank <= member.rankPriority() || member.rankPriority() >= 4) return false;

        int rightX = leftPos + WIDTH - 12;

        if (mouseX >= rightX - 11 && mouseX <= rightX) {
            sendActionAndRefresh(GangActionPacket.kick(member.uuid()));
            return true;
        }
        if (myRank >= 4 && mouseX >= rightX - 25 && mouseX <= rightX - 14) {
            GangRank nextRank = switch (member.rankPriority()) {
                case 1 -> GangRank.MEMBER;
                case 2 -> GangRank.UNDERBOSS;
                default -> null;
            };
            if (nextRank != null) {
                sendActionAndRefresh(GangActionPacket.promote(member.uuid(), nextRank));
                return true;
            }
        }
        return false;
    }

    private boolean handlePerkClick(double relY, double mouseX) {
        SyncGangDataPacket data = ClientGangCache.getMyGangData();
        if (data == null || !data.canManagePerks() || data.getAvailablePerkPoints() <= 0) return false;
        if (mouseX < leftPos + 10 || mouseX > leftPos + WIDTH - 10) return false;

        double perkStart = 15 + (data.canManagePerks() && data.getAvailablePerkPoints() > 0 ? 10 : 0);
        double localY = relY - perkStart;
        if (localY < 0) return false;

        GangPerk[] perks = GangPerk.values();
        GangPerk.PerkBranch lastBranch = null;
        int yOffset = 0;

        for (GangPerk perk : perks) {
            if (perk.getBranch() != lastBranch) {
                lastBranch = perk.getBranch();
                yOffset += 12;
            }
            if (localY >= yOffset && localY < yOffset + PERK_ROW_HEIGHT) {
                if (!data.hasPerk(perk) && perk.canUnlock(data.getGangLevel())) {
                    sendActionAndRefresh(GangActionPacket.unlockPerk(perk.name()));
                    return true;
                }
            }
            yOffset += PERK_ROW_HEIGHT;
        }
        return false;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 264 || keyCode == 265) { // NOPMD
            return true;
        }

        if (getFocused() instanceof EditBox) {
            return super.keyPressed(keyCode, scanCode, modifiers);
        }
        if (keyCode == 69) return true; // Block E-key  // NOPMD
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (getFocused() instanceof EditBox) {
            return super.charTyped(codePoint, modifiers);
        }
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
