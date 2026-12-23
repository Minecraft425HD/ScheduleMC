package de.rolandsw.schedulemc.client.screen.phone;

import de.rolandsw.schedulemc.client.gui.theme.UiButton;
import de.rolandsw.schedulemc.client.gui.theme.UiTheme;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/** Frame shared by all smartphone apps: title bar, content area and a back button at the bottom. */
@OnlyIn(Dist.CLIENT)
public abstract class PhoneScreen extends Screen {

    public static final int WIDTH = 240;
    public static final int HEIGHT = 256;
    public static final int HEADER = 24;
    public static final int FOOTER = 28;

    private final Screen parent;
    protected int leftPos;
    protected int topPos;
    private int scroll;
    private int maxScroll;

    public static int top(int screenHeight) {
        return Math.max(4, (screenHeight - HEIGHT) / 2);
    }

    /** Frame, title bar and footer line, identical for every app. */
    public static void chrome(GuiGraphics g, Font font, int x, int y, String title) {
        UiTheme.frame(g, x, y, WIDTH, HEIGHT);
        g.fill(x, y, x + WIDTH, y + HEADER, UiTheme.SURFACE);
        g.fill(x, y + HEADER, x + WIDTH, y + HEADER + 1, UiTheme.LINE);
        String plain = ChatFormatting.stripFormatting(title).replaceFirst("^[^\\p{L}\\p{N}\\[]+", "");
        g.drawString(font, UiTheme.fit(font, plain, WIDTH - 20), x + 10, y + 8, 0xFFFFFFFF, false);
        g.fill(x, y + HEIGHT - FOOTER, x + WIDTH, y + HEIGHT - FOOTER + 1, UiTheme.LINE);
    }

    protected PhoneScreen(Component title, Screen parent) {
        super(title);
        this.parent = parent;
    }

    @Override
    protected void init() {
        leftPos = (width - WIDTH) / 2;
        topPos = top(height);
        addRenderableWidget(new UiButton(leftPos + 8, topPos + HEIGHT - 23, 70, 18,
            Component.translatable(parent == null ? "gui.common.close" : "gui.common.back"),
            button -> onClose(), UiButton.Style.NORMAL));
    }

    protected final int contentTop() {
        return topPos + HEADER + 1;
    }

    protected final int contentBottom() {
        return topPos + HEIGHT - FOOTER;
    }

    protected final int scroll() {
        return scroll;
    }

    protected final boolean inContent(double mouseX, double mouseY) {
        return mouseX >= leftPos && mouseX < leftPos + WIDTH && mouseY >= contentTop() && mouseY < contentBottom();
    }

    /** A list entry with title, second line and optional right-hand text; returns true while hovered. */
    protected final boolean row(GuiGraphics g, int y, int height, int textX, String title, String detail, String right,
                                int mouseX, int mouseY) {
        boolean hover = inContent(mouseX, mouseY) && mouseY >= y && mouseY < y + height;
        g.fill(leftPos + 4, y, leftPos + WIDTH - 4, y + height - 2, hover ? UiTheme.SURFACE_HOVER : UiTheme.SURFACE);
        int textWidth = leftPos + WIDTH - 10 - textX - (right.isEmpty() ? 0 : font.width(right) + 6);
        g.drawString(font, UiTheme.fit(font, title, textWidth), textX, y + (height - 2) / 2 - 9, UiTheme.TEXT, false);
        g.drawString(font, UiTheme.fit(font, detail, leftPos + WIDTH - 10 - textX), textX, y + (height - 2) / 2 + 2,
            UiTheme.MUTED, false);
        g.drawString(font, right, leftPos + WIDTH - 10 - font.width(right), y + (height - 2) / 2 - 9, UiTheme.MUTED, false);
        return hover;
    }

    /** Centered grey note, used for empty lists. */
    protected final int note(GuiGraphics g, int y, Component text) {
        int lineY = y + 16;
        for (var line : font.split(text, WIDTH - 30)) {
            g.drawString(font, line, leftPos + (WIDTH - font.width(line)) / 2, lineY, UiTheme.MUTED, false);
            lineY += 11;
        }
        return lineY - y;
    }

    /** Draws the scrollable content from y downwards and returns its height. */
    protected abstract int renderContent(GuiGraphics g, int y, int mouseX, int mouseY);

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        chrome(g, font, leftPos, topPos, title.getString());

        g.enableScissor(leftPos, contentTop(), leftPos + WIDTH, contentBottom());
        int contentHeight = renderContent(g, contentTop() - scroll, mouseX, mouseY);
        g.disableScissor();

        int visible = contentBottom() - contentTop();
        maxScroll = Math.max(0, contentHeight - visible);
        scroll = Math.min(scroll, maxScroll);
        if (maxScroll > 0) {
            int thumb = Math.max(16, visible * visible / contentHeight);
            int y = contentTop() + (visible - thumb) * scroll / maxScroll;
            g.fill(leftPos + WIDTH - 3, y, leftPos + WIDTH - 1, y + thumb, UiTheme.DISABLED);
        }
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        scroll = Math.max(0, Math.min(maxScroll, scroll - (int) (delta * 14)));
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        // E (inventory key) must not close the phone
        return keyCode == 69 || super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void onClose() {
        if (minecraft != null) {
            minecraft.setScreen(parent);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
