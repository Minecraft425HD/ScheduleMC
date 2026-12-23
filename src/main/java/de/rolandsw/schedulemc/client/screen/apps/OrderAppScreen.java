package de.rolandsw.schedulemc.client.screen.apps;

import de.rolandsw.schedulemc.client.gui.theme.UiTheme;
import de.rolandsw.schedulemc.client.screen.phone.PhoneScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/** Order app. */
@OnlyIn(Dist.CLIENT)
public class OrderAppScreen extends PhoneScreen {

    public OrderAppScreen(Screen parent) {
        super(Component.translatable("gui.app.order.title"), parent);
    }

    @Override
    protected int renderContent(GuiGraphics g, int y, int mouseX, int mouseY) {
        return note(g, y, Component.translatable("gui.app.order.no_orders"));
    }
}
