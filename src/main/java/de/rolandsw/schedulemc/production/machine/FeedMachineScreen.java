package de.rolandsw.schedulemc.production.machine;

import de.rolandsw.schedulemc.client.gui.theme.UiButton;
import de.rolandsw.schedulemc.client.gui.theme.UiTheme;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/** Screen of every {@link FedMachine}: ingredient slots, progress, status text and actions. */
public class FeedMachineScreen extends AbstractContainerScreen<FeedMachineMenu> {

    private static final int BUTTON_Y = 90;
    private static final int[] BUTTON_X = {8, 112};
    private static final int[] BUTTON_WIDTH = {100, 56};

    private final List<UiButton> actions = new ArrayList<>();

    public FeedMachineScreen(FeedMachineMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 194;
    }

    @Override
    protected void init() {
        super.init();
        actions.clear();
        for (int i = 0; i < 2; i++) {
            int id = i;
            UiButton button = new UiButton(leftPos + BUTTON_X[i], topPos + BUTTON_Y,
                BUTTON_WIDTH[i], 16, Component.empty(), b -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id),
                UiButton.Style.NORMAL);
            actions.add(addRenderableWidget(button));
        }
        updateActions();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateActions();
    }

    private void updateActions() {
        List<FedMachine.Action> available = menu.machine().actions(menu.values());
        for (int i = 0; i < actions.size(); i++) {
            UiButton button = actions.get(i);
            button.visible = i < available.size();
            if (button.visible) {
                button.setMessage(available.get(i).label());
                button.active = available.get(i).enabled();
            }
        }
    }

    @Override
    public void render(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
    }

    @Override
    protected void renderBg(@NotNull GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        g.fill(x, y, x + imageWidth, y + imageHeight, UiTheme.LINE);
        g.fill(x + 2, y + 2, x + imageWidth - 2, y + imageHeight - 2, UiTheme.BG);
        g.fill(x + 2, y + 2, x + imageWidth - 2, y + 17, UiTheme.SURFACE);

        for (Slot slot : menu.slots) {
            g.fill(x + slot.x - 1, y + slot.y - 1, x + slot.x + 17, y + slot.y + 17, UiTheme.SLOT_EDGE);
            g.fill(x + slot.x, y + slot.y, x + slot.x + 16, y + slot.y + 16, UiTheme.SLOT);
        }

        if (menu.machine().hasOutputSlot() && menu.inputs().size() < 3) {
            int from = FeedMachineMenu.inputX(menu.inputs().size() - 1) + 22;
            int to = FeedMachineMenu.OUTPUT_X - 6;
            int barY = y + FeedMachineMenu.SLOT_Y + 5;
            g.fill(x + from, barY, x + to, barY + 6, UiTheme.SLOT);
            g.fill(x + from, barY, x + from + (to - from) * menu.values()[0] / 1000, barY + 6, UiTheme.GREEN);
        }
        g.fill(x + 8, y + FeedMachineMenu.INVENTORY_Y - 3, x + imageWidth - 8, y + FeedMachineMenu.INVENTORY_Y - 2,
            UiTheme.LINE);
    }

    @Override
    protected void renderLabels(@NotNull GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, UiTheme.fit(font, title.getString(), imageWidth - 16), 8, 6, UiTheme.TEXT, false);

        for (int i = 0; i < menu.inputs().size(); i++) {
            label(g, Component.translatable(menu.inputs().get(i).labelKey()), FeedMachineMenu.inputX(i) + 8);
        }
        if (menu.machine().hasOutputSlot() && menu.inputs().size() < 3) {
            label(g, Component.translatable("gui.machine.output"), FeedMachineMenu.OUTPUT_X + 8);
        }

        int y = 54;
        for (Component line : menu.machine().lines(menu.values())) {
            g.drawString(font, UiTheme.fit(font, line.getString(), imageWidth - 16), 8, y, UiTheme.MUTED, false);
            y += 11;
        }
    }

    private void label(GuiGraphics g, Component text, int centerX) {
        String fitted = UiTheme.fit(font, text.getString(), menu.inputs().size() == 1 ? 80 : 49);
        g.drawString(font, fitted, Math.max(4, centerX - font.width(fitted) / 2), 21, UiTheme.MUTED, false);
    }
}
