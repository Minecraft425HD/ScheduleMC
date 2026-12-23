package de.rolandsw.schedulemc.client.screen.apps;

import de.rolandsw.schedulemc.production.items.PackagedDrugItem;
import de.rolandsw.schedulemc.util.MoneyText;
import net.minecraft.world.item.ItemStack;
import de.rolandsw.schedulemc.client.gui.theme.UiTheme;
import de.rolandsw.schedulemc.client.screen.phone.PhoneScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/** Products app: the packaged goods the player carries, with their base value. */
@OnlyIn(Dist.CLIENT)
public class ProductsAppScreen extends PhoneScreen {

    public ProductsAppScreen(Screen parent) {
        super(Component.translatable("gui.app.products.title"), parent);
    }

    @Override
    protected int renderContent(GuiGraphics g, int y, int mouseX, int mouseY) {
        if (minecraft == null || minecraft.player == null) {
            return 0;
        }
        int lineY = y + 4;
        double total = 0;
        for (ItemStack stack : minecraft.player.getInventory().items) {
            if (!(stack.getItem() instanceof PackagedDrugItem)) {
                continue;
            }
            double value = PackagedDrugItem.calculatePrice(stack) * stack.getCount();
            total += value;
            g.fill(leftPos + 4, lineY, leftPos + WIDTH - 4, lineY + 26, UiTheme.SURFACE);
            g.renderItem(stack, leftPos + 9, lineY + 5);
            g.drawString(font, UiTheme.fit(font, stack.getHoverName().getString(), WIDTH - 46),
                leftPos + 31, lineY + 4, UiTheme.TEXT, false);
            g.drawString(font, Component.literal(stack.getCount() + " × · ").append(MoneyText.number(value, 2)).append("€"),
                leftPos + 31, lineY + 15, UiTheme.GREEN, false);
            lineY += 28;
        }
        if (lineY == y + 4) {
            return note(g, y, Component.translatable("gui.app.products.none"));
        }
        g.drawString(font, Component.translatable("gui.app.products.total", MoneyText.number(total, 2)),
            leftPos + 10, lineY + 4, UiTheme.MUTED, false);
        return lineY + 18 - y;
    }
}
