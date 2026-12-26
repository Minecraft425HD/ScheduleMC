package de.rolandsw.schedulemc.client.screen.phone;

import de.rolandsw.schedulemc.client.gui.theme.UiButton;
import de.rolandsw.schedulemc.client.gui.theme.UiTheme;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.ArrayList;
import java.util.List;

/**
 * Handy-Fenster mit scrollenden Listen, deren Zeilen eigene kleine Knoepfe haben. Die Knoepfe
 * werden beim Zeichnen angemeldet und sind nur innerhalb des sichtbaren Bereichs anklickbar.
 */
@OnlyIn(Dist.CLIENT)
public abstract class ActionScreen extends PhoneScreen {

    private record Hit(int x, int y, int width, int height, Runnable action) {
    }

    private final List<Hit> hits = new ArrayList<>();

    protected ActionScreen(Component title, Screen parent) {
        super(title, parent);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        hits.clear();
        super.render(g, mouseX, mouseY, partialTick);
    }

    /** Zeichnet einen kleinen Knopf und meldet ihn an. */
    protected final void chip(GuiGraphics g, int x, int y, int width, String label, boolean primary,
                              int mouseX, int mouseY, Runnable action) {
        boolean hover = inContent(mouseX, mouseY) && mouseX >= x && mouseX < x + width && mouseY >= y
                && mouseY < y + 14;
        UiButton.draw(g, x, y, width, 14, label, hover, action != null, primary);
        if (action != null) hits.add(new Hit(x, y, width, 14, action));
    }

    /** Macht eine Flaeche anklickbar. */
    protected final void clickArea(int x, int y, int width, int height, Runnable action) {
        hits.add(new Hit(x, y, width, height, action));
    }

    /** Abschnittsueberschrift; gibt die neue y-Position zurueck. */
    protected final int section(GuiGraphics g, int y, String title) {
        g.drawString(font, title, leftPos + 8, y + 4, UiTheme.AMBER, false);
        return y + 16;
    }

    protected final void icon(GuiGraphics g, ItemStack stack, int x, int y) {
        g.renderItem(stack, x, y);
    }

    protected final void text(GuiGraphics g, String text, int x, int y, int maxWidth, int color) {
        g.drawString(font, UiTheme.fit(font, text, maxWidth), x, y, color, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && inContent(mouseX, mouseY)) {
            // Zuletzt angemeldete liegen oben
            for (int i = hits.size() - 1; i >= 0; i--) {
                Hit hit = hits.get(i);
                if (mouseX >= hit.x && mouseX < hit.x + hit.width && mouseY >= hit.y && mouseY < hit.y + hit.height) {
                    if (minecraft != null) {
                        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                    }
                    hit.action.run();
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
