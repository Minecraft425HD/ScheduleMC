package de.rolandsw.schedulemc.npc.crime.prison.client;

import de.rolandsw.schedulemc.client.gui.theme.UiButton;
import de.rolandsw.schedulemc.client.gui.theme.UiTheme;
import de.rolandsw.schedulemc.npc.crime.prison.network.PayBailPacket;
import de.rolandsw.schedulemc.npc.crime.prison.network.PrisonNetworkHandler;
import de.rolandsw.schedulemc.util.MoneyFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * Gefängnis-GUI - KANN NICHT GESCHLOSSEN WERDEN
 */
@OnlyIn(Dist.CLIENT)
public class PrisonScreen extends Screen {

    private static final int BACKGROUND_WIDTH = 300;
    private static final int BACKGROUND_HEIGHT = 236;

    private static final int COLOR_BACKGROUND = UiTheme.BG;
    private static final int COLOR_HEADER = UiTheme.SURFACE;
    private static final int COLOR_PROGRESS_BG = UiTheme.SLOT;
    private static final int COLOR_PROGRESS_FILL = 0xFF4CAF50;
    private static final int COLOR_TEXT = 0xFFFFFFFF;
    private static final int COLOR_TEXT_GRAY = 0xFFAAAAAA;
    private static final int COLOR_TEXT_RED = 0xFFFF5555;
    private static final int COLOR_TEXT_GREEN = 0xFF55FF55;
    private static final int COLOR_TEXT_GOLD = 0xFFFFAA00;

    private final int cellNumber;
    private final long totalSentenceTicks;
    private final long releaseTime;
    private final double bailAmount;
    private double playerBalance;
    private boolean bailAvailable;
    private final long bailAvailableAtTick;

    private int leftPos;
    private int topPos;
    private Button bailButton;

    private boolean canClose = false;

    public PrisonScreen(int cellNumber, long totalSentenceTicks, long releaseTime,
                        double bailAmount, double playerBalance, long bailAvailableAtTick) {
        super(Component.translatable("gui.common.prison"));

        this.cellNumber = cellNumber;
        this.totalSentenceTicks = totalSentenceTicks;
        this.releaseTime = releaseTime;
        this.bailAmount = bailAmount;
        this.playerBalance = playerBalance;
        this.bailAvailableAtTick = bailAvailableAtTick;
        this.bailAvailable = false;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public void onClose() {
        if (canClose) {
            super.onClose();
        } else {
            if (minecraft != null && minecraft.player != null) {
                minecraft.player.displayClientMessage(
                    Component.translatable("message.prison.cannot_escape"),
                    true
                );
            }
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 256) { // ESC
            if (minecraft != null && minecraft.player != null) {
                minecraft.player.displayClientMessage(
                    Component.translatable("message.prison.esc_locked"),
                    true
                );
            }
            return true;
        }

        if (keyCode == 69) { // E
            return true;
        }

        if (keyCode == 84) { // T für Chat
            return super.keyPressed(keyCode, scanCode, modifiers);
        }

        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (mouseX >= leftPos && mouseX <= leftPos + BACKGROUND_WIDTH &&
            mouseY >= topPos && mouseY <= topPos + BACKGROUND_HEIGHT) {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void init() {
        super.init();

        this.leftPos = (this.width - BACKGROUND_WIDTH) / 2;
        this.topPos = (this.height - BACKGROUND_HEIGHT) / 2;

        this.bailButton = addRenderableWidget(new UiButton(
            leftPos + 50,
            topPos + BACKGROUND_HEIGHT - 52,
            BACKGROUND_WIDTH - 100,
            20,
            Component.translatable("screen.prison.pay_bail_button"),
            this::onBailButtonClick,
            UiButton.Style.PRIMARY));

        updateBailButton();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        renderWindow(graphics);
        renderHeader(graphics);
        renderCellInfo(graphics);
        renderBailSection(graphics);
        renderHintText(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void renderWindow(GuiGraphics graphics) {
        graphics.fill(leftPos, topPos, leftPos + BACKGROUND_WIDTH, topPos + BACKGROUND_HEIGHT, COLOR_BACKGROUND);
        graphics.fill(leftPos, topPos, leftPos + BACKGROUND_WIDTH, topPos + 2, COLOR_HEADER);
        graphics.fill(leftPos, topPos + BACKGROUND_HEIGHT - 2, leftPos + BACKGROUND_WIDTH, topPos + BACKGROUND_HEIGHT, COLOR_HEADER);
        graphics.fill(leftPos, topPos, leftPos + 2, topPos + BACKGROUND_HEIGHT, COLOR_HEADER);
        graphics.fill(leftPos + BACKGROUND_WIDTH - 2, topPos, leftPos + BACKGROUND_WIDTH, topPos + BACKGROUND_HEIGHT, COLOR_HEADER);
    }

    private void renderHeader(GuiGraphics graphics) {
        graphics.fill(leftPos + 2, topPos + 2, leftPos + BACKGROUND_WIDTH - 2, topPos + 35, COLOR_HEADER);
        String title = Component.translatable("screen.prison.title").getString();
        int titleWidth = font.width(title);
        graphics.drawString(font, title, leftPos + (BACKGROUND_WIDTH - titleWidth) / 2, topPos + 12, COLOR_TEXT, true);
    }

    private void renderCellInfo(GuiGraphics graphics) {
        int y = topPos + 40;

        graphics.fill(leftPos + 20, y, leftPos + BACKGROUND_WIDTH - 20, y + 70, UiTheme.SURFACE);

        String cellText = Component.translatable("screen.prison.cell", cellNumber).getString();
        int cellWidth = font.width(cellText);
        graphics.drawString(font, cellText, leftPos + (BACKGROUND_WIDTH - cellWidth) / 2, y + 8, COLOR_TEXT_GOLD, true);

        int barX = leftPos + 40;
        int barY = y + 28;
        int barWidth = BACKGROUND_WIDTH - 80;
        int barHeight = 12;

        graphics.fill(barX, barY, barX + barWidth, barY + barHeight, COLOR_PROGRESS_BG);

        long currentTick = getCurrentGameTime();
        long remainingTicks = Math.max(0, releaseTime - currentTick);
        float progress = 1.0f - ((float) remainingTicks / (float) totalSentenceTicks);
        progress = Math.max(0, Math.min(1, progress));

        int progressWidth = (int) (barWidth * progress);
        graphics.fill(barX, barY, barX + progressWidth, barY + barHeight, COLOR_PROGRESS_FILL);

        int remainingSeconds = (int) (remainingTicks / 20);
        int minutes = remainingSeconds / 60;
        int seconds = remainingSeconds % 60;
        String timeText = Component.translatable("screen.prison.time_remaining", minutes, seconds).getString();
        int timeWidth = font.width(timeText);
        graphics.drawString(font, timeText, leftPos + (BACKGROUND_WIDTH - timeWidth) / 2, y + 48, COLOR_TEXT, true);
    }

    private void renderBailSection(GuiGraphics graphics) {
        int y = topPos + 116;

        graphics.fill(leftPos + 20, y, leftPos + BACKGROUND_WIDTH - 20, y + 1, UiTheme.LINE);

        y += 10;
        graphics.drawString(font, Component.translatable("screen.prison.bail_header").getString(), leftPos + 25, y, COLOR_TEXT_GOLD, true);

        y += 18;
        graphics.drawString(font, Component.translatable("screen.prison.bail_amount_label").getString(), leftPos + 25, y, COLOR_TEXT_GRAY, false);
        graphics.drawString(font, MoneyFormat.formatNoDecimal(bailAmount), leftPos + 120, y, COLOR_TEXT, false);

        y += 14;
        graphics.drawString(font, Component.translatable("screen.prison.your_account_label").getString(), leftPos + 25, y, COLOR_TEXT_GRAY, false);
        int balanceColor = playerBalance >= bailAmount ? COLOR_TEXT_GREEN : COLOR_TEXT_RED;
        graphics.drawString(font, MoneyFormat.formatNoDecimal(playerBalance), leftPos + 120, y, balanceColor, false);

        y += 14;
        long currentTick = getCurrentGameTime();

        if (bailAmount <= 0) {
            graphics.drawString(font, Component.translatable("screen.prison.status_no_bail").getString(),
                leftPos + 25, y, COLOR_TEXT_GRAY, false);
        } else if (bailAvailable || currentTick >= bailAvailableAtTick) {
            bailAvailable = true;
            graphics.drawString(font, Component.translatable("screen.prison.status_label").getString(), leftPos + 25, y, COLOR_TEXT_GRAY, false);
            graphics.drawString(font, Component.translatable("screen.prison.status_available").getString(), leftPos + 120, y, COLOR_TEXT_GREEN, false);
        } else {
            long waitTicks = bailAvailableAtTick - currentTick;
            int waitSeconds = (int) (waitTicks / 20);
            int waitMin = waitSeconds / 60;
            int waitSec = waitSeconds % 60;

            graphics.drawString(font, Component.translatable("screen.prison.status_label").getString(), leftPos + 25, y, COLOR_TEXT_GRAY, false);
            graphics.drawString(font, Component.translatable("screen.prison.status_wait", waitMin, String.format("%02d", waitSec)).getString(),
                leftPos + 120, y, COLOR_TEXT_GRAY, false);
        }
    }

    private void renderHintText(GuiGraphics graphics) {
        int y = topPos + BACKGROUND_HEIGHT - 28;

        String hint1 = Component.translatable("screen.prison.hint_line1").getString();
        String hint2 = Component.translatable("screen.prison.hint_line2").getString();

        int hint1Width = font.width(hint1);
        int hint2Width = font.width(hint2);

        graphics.drawString(font, hint1, leftPos + (BACKGROUND_WIDTH - hint1Width) / 2, y, COLOR_TEXT_GRAY, false);
        graphics.drawString(font, hint2, leftPos + (BACKGROUND_WIDTH - hint2Width) / 2, y + 12, COLOR_TEXT_GRAY, false);
    }

    @Override
    public void tick() {
        super.tick();

        long currentTick = getCurrentGameTime();
        if (currentTick >= releaseTime) {
            allowClose();
        }

        if (!bailAvailable && currentTick >= bailAvailableAtTick) {
            bailAvailable = true;
        }
        updateBailButton();
    }

    private void updateBailButton() {
        if (bailButton != null) {
            if (bailAmount <= 0) { // Schuldhaft
                bailButton.visible = false;
                return;
            }
            boolean canAfford = playerBalance >= bailAmount;
            bailButton.active = bailAvailable && canAfford;

            if (!bailAvailable) {
                bailButton.setMessage(Component.translatable("gui.common.not_yet_available"));
            } else if (!canAfford) {
                bailButton.setMessage(Component.translatable("message.prison.not_enough_money"));
            } else {
                bailButton.setMessage(Component.translatable("gui.prison.pay_bail"));
            }
        }
    }

    private void onBailButtonClick(Button button) {
        if (!bailAvailable || playerBalance < bailAmount) {
            return;
        }

        PrisonNetworkHandler.sendToServer(new PayBailPacket());

        button.active = false;
        button.setMessage(Component.translatable("screen.prison.processing"));
    }

    /** Live update of the bank balance (sent periodically by the server while jailed). */
    public void updateBalance(double newBalance) {
        this.playerBalance = newBalance;
        updateBailButton();
    }

    public void allowClose() {
        this.canClose = true;
        if (minecraft != null) {
            minecraft.setScreen(null);
        }
    }

    private long getCurrentGameTime() {
        if (minecraft != null && minecraft.level != null) {
            return minecraft.level.getGameTime();
        }
        return 0;
    }

    public static void open(int cellNumber, long totalSentenceTicks, long releaseTime,
                           double bailAmount, double playerBalance, long bailAvailableAtTick) {
        Minecraft mc = Minecraft.getInstance();
        mc.setScreen(new PrisonScreen(
            cellNumber, totalSentenceTicks, releaseTime,
            bailAmount, playerBalance, bailAvailableAtTick
        ));
    }
}
