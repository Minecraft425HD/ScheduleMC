package de.rolandsw.schedulemc.client.screen.apps;

import de.rolandsw.schedulemc.client.screen.phone.PhoneScreen;
import de.rolandsw.schedulemc.client.gui.theme.UiButton;
import de.rolandsw.schedulemc.client.gui.theme.UiTheme;
import de.rolandsw.schedulemc.towing.MembershipData;
import de.rolandsw.schedulemc.towing.MembershipTier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * Membership selection/management screen for towing service
 * Allows players to choose or change their membership tier
 */
@OnlyIn(Dist.CLIENT)
public class MembershipSelectionScreen extends Screen {

    private final Screen parentScreen;
    private final MembershipData currentMembership;

    private static final int WIDTH = 240;
    private static final int HEIGHT = 256;
    private static final int MARGIN_TOP = 5;
    private static final int TIER_ITEM_HEIGHT = 50;

    private int leftPos;
    private int topPos;

    // PERFORMANCE: Cache translatable strings
    private String cachedMembershipHeader;
    private String cachedActiveText;
    private String[] cachedTierNames;
    private String[] cachedCoverageTexts;
    private String[] cachedFeeTexts;

    public MembershipSelectionScreen(Screen parent, MembershipData currentMembership) {
        super(Component.translatable("gui.app.towing.membership"));
        this.parentScreen = parent;
        this.currentMembership = currentMembership;
    }

    @Override
    protected void init() {
        super.init();

        this.leftPos = (this.width - WIDTH) / 2;
        this.topPos = PhoneScreen.top(this.height);

        // PERFORMANCE: Cache all tier translatable strings once in init()
        cachedMembershipHeader = Component.translatable("gui.app.towing.membership").getString();
        cachedActiveText = Component.translatable("gui.app.towing.active").getString();
        MembershipTier[] tiers = {MembershipTier.BRONZE, MembershipTier.SILVER, MembershipTier.GOLD};
        cachedTierNames = new String[tiers.length];
        cachedCoverageTexts = new String[tiers.length];
        cachedFeeTexts = new String[tiers.length];
        for (int i = 0; i < tiers.length; i++) {
            cachedTierNames[i] = Component.translatable(tiers[i].getTranslationKey()).getString();
            cachedCoverageTexts[i] = Component.translatable("gui.app.towing.coverage", tiers[i].getCoveragePercent()).getString();
            cachedFeeTexts[i] = Component.translatable("gui.app.towing.monthly_fee", de.rolandsw.schedulemc.util.MoneyText.number(tiers[i].getMonthlyFee(), 0)).getString();
        }

        // Zurück-Button
        addRenderableWidget(new UiButton(leftPos + 8, topPos + HEIGHT - 23, 70, 18, Component.translatable("gui.common.back"), button -> {
            if (minecraft != null) {
                minecraft.setScreen(parentScreen);
            }
        }, UiButton.Style.NORMAL));
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(guiGraphics);

        PhoneScreen.chrome(guiGraphics, this.font, leftPos, topPos, cachedMembershipHeader);

        // Render tier options
        int contentY = topPos + 45;
        MembershipTier currentTier = currentMembership != null && currentMembership.isActive() ?
            currentMembership.getTier() : MembershipTier.NONE;

        renderTierOption(guiGraphics, MembershipTier.BRONZE, 0, contentY, currentTier, mouseX, mouseY);
        renderTierOption(guiGraphics, MembershipTier.SILVER, 1, contentY + TIER_ITEM_HEIGHT + 5, currentTier, mouseX, mouseY);
        renderTierOption(guiGraphics, MembershipTier.GOLD, 2, contentY + (TIER_ITEM_HEIGHT + 5) * 2, currentTier, mouseX, mouseY);

        if (currentTier != MembershipTier.NONE) {
            int cancelY = contentY + (TIER_ITEM_HEIGHT + 5) * 3;
            boolean hover = isOverCancel(mouseX, mouseY);
            guiGraphics.fill(leftPos + 10, cancelY, leftPos + WIDTH - 10, cancelY + 16,
                hover ? UiTheme.SURFACE_HOVER : UiTheme.SURFACE);
            guiGraphics.drawCenteredString(this.font, Component.translatable("towing.membership.cancel_button"),
                leftPos + WIDTH / 2, cancelY + 4, 0xFFFF6666);
        }

        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    private void renderTierOption(GuiGraphics guiGraphics, MembershipTier tier, int tierIndex, int y, MembershipTier currentTier, int mouseX, int mouseY) {
        int x = leftPos + 10;
        int itemWidth = WIDTH - 20;

        boolean isCurrentTier = tier == currentTier;
        boolean isHovering = mouseX >= x && mouseX <= x + itemWidth &&
                            mouseY >= y && mouseY <= y + TIER_ITEM_HEIGHT;

        // Background color
        int bgColor;
        if (isCurrentTier) {
            bgColor = 0xFF2B3A4E;
        } else if (isHovering) {
            bgColor = UiTheme.SURFACE_HOVER;
        } else {
            bgColor = UiTheme.SURFACE;
        }

        guiGraphics.fill(x, y, x + itemWidth, y + TIER_ITEM_HEIGHT, bgColor);

        // Border
        int borderColor = isCurrentTier ? 0xFF4FAE6E : UiTheme.LINE;
        guiGraphics.fill(x, y, x + itemWidth, y + 1, borderColor);
        guiGraphics.fill(x, y + TIER_ITEM_HEIGHT - 1, x + itemWidth, y + TIER_ITEM_HEIGHT, borderColor);

        // PERFORMANCE: Use cached strings instead of per-frame translations
        guiGraphics.drawString(this.font, "§l" + cachedTierNames[tierIndex], x + 5, y + 5, UiTheme.TEXT, false);
        guiGraphics.drawString(this.font, "" + cachedCoverageTexts[tierIndex], x + 5, y + 18, UiTheme.MUTED, false);
        guiGraphics.drawString(this.font, "" + cachedFeeTexts[tierIndex], x + 5, y + 30, UiTheme.MUTED, false);

        // Status badge
        if (isCurrentTier) {
            int badgeWidth = font.width(cachedActiveText) + 10;
            int badgeX = x + itemWidth - badgeWidth - 5;
            int badgeY = y + 5;

            guiGraphics.fill(badgeX, badgeY, badgeX + badgeWidth, badgeY + 12, 0xFF00AA00);
            guiGraphics.drawString(this.font, cachedActiveText, badgeX + 5, badgeY + 2, 0xFFFFFFFF, false);
        }
    }

    private boolean isOverCancel(double mouseX, double mouseY) {
        int cancelY = topPos + 45 + (TIER_ITEM_HEIGHT + 5) * 3;
        return mouseX >= leftPos + 10 && mouseX <= leftPos + WIDTH - 10 && mouseY >= cancelY && mouseY <= cancelY + 16;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) { // Left click
            int contentY = topPos + 45;
            int x = leftPos + 10;
            int itemWidth = WIDTH - 20;

            MembershipTier currentTier = currentMembership != null && currentMembership.isActive() ?
                currentMembership.getTier() : MembershipTier.NONE;

            if (currentTier != MembershipTier.NONE && isOverCancel(mouseX, mouseY)) {
                requestMembershipChange(MembershipTier.NONE);
                return true;
            }

            // Check click on each tier
            MembershipTier[] tiers = {MembershipTier.BRONZE, MembershipTier.SILVER, MembershipTier.GOLD};
            for (int i = 0; i < tiers.length; i++) {
                int tierY = contentY + i * (TIER_ITEM_HEIGHT + 5);

                if (mouseX >= x && mouseX <= x + itemWidth &&
                    mouseY >= tierY && mouseY <= tierY + TIER_ITEM_HEIGHT) {

                    if (tiers[i] != currentTier) {
                        // Request membership change via network packet
                        requestMembershipChange(tiers[i]);
                    }
                    return true;
                }
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void requestMembershipChange(MembershipTier newTier) {
        // Send network packet to server to change membership
        de.rolandsw.schedulemc.towing.network.TowingNetworkHandler.sendToServer(
            new de.rolandsw.schedulemc.towing.network.ChangeMembershipPacket(newTier)
        );

        // Go back to parent screen
        if (minecraft != null) {
            minecraft.setScreen(parentScreen);
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        // Block E key from closing the screen
        return keyCode == 69 || super.keyPressed(keyCode, scanCode, modifiers); // Block E key (GLFW_KEY_E)
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
