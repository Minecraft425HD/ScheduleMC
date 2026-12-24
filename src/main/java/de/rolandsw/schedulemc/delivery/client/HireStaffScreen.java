package de.rolandsw.schedulemc.delivery.client;

import de.rolandsw.schedulemc.client.gui.theme.UiTheme;
import de.rolandsw.schedulemc.client.screen.phone.ActionScreen;
import de.rolandsw.schedulemc.delivery.network.DeliveryNetworkHandler;
import de.rolandsw.schedulemc.util.Tx;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/** Beim Arbeitsvermittler: Verkaeufer fuer den eigenen Laden einstellen. */
@OnlyIn(Dist.CLIENT)
public class HireStaffScreen extends ActionScreen {

    private final int npcId;
    private CompoundTag data;
    private EditBox nameBox;
    private String name = "";

    public HireStaffScreen(int npcId, Screen parent) {
        super(Tx.c("Hire staff"), parent);
        this.npcId = npcId;
    }

    @Override
    protected void init() {
        super.init();
        nameBox = new EditBox(font, leftPos + 9, topPos + HEADER + 18, WIDTH - 18, 14, Tx.c("Name of the seller"));
        nameBox.setMaxLength(16);
        nameBox.setValue(name);
        nameBox.setResponder(value -> name = value);
        addRenderableWidget(nameBox);
        CompoundTag request = new CompoundTag();
        request.putInt("Npc", npcId);
        DeliveryNetworkHandler.sendRequest("hireData", request);
    }

    public void update(CompoundTag update) {
        data = update;
    }

    private void hire(String plotId) {
        CompoundTag request = new CompoundTag();
        request.putInt("Npc", npcId);
        request.putString("Plot", plotId);
        request.putString("Name", name);
        DeliveryNetworkHandler.sendRequest("hire", request);
    }

    @Override
    protected int renderContent(GuiGraphics g, int y, int mouseX, int mouseY) {
        int start = y;
        int x = leftPos + 8;
        g.drawString(font, Tx.s("Name of the seller"), x, y + 5, UiTheme.MUTED, false);
        y += 38;
        // Das Namensfeld scrollt nicht mit
        nameBox.setY(topPos + HEADER + 18);
        if (data == null) return note(g, y, Tx.c("Loading...")) + y - start;
        for (var line : font.split(Tx.c("Placement fee %s, then %s wage a day.", de.rolandsw.schedulemc.util.MoneyText.of(data.getInt("Fee"), 0),
                de.rolandsw.schedulemc.util.MoneyText.of(data.getInt("Wage"), 0)), WIDTH - 20)) {
            g.drawString(font, line, x, y, UiTheme.TEXT, false);
            y += 10;
        }
        ListTag plots = data.getList("Plots", 10);
        if (plots.isEmpty()) {
            return y - start + note(g, y, Tx.c("You need a warehouse block on your own plot first."));
        }
        y = section(g, y + 4, Tx.s("For which shop?"));
        for (int i = 0; i < plots.size(); i++) {
            CompoundTag plot = plots.getCompound(i);
            String id = plot.getString("Id");
            text(g, plot.getString("Name"), x, y + 3, 150, UiTheme.TEXT);
            chip(g, leftPos + WIDTH - 72, y, 64, Tx.s("Hire"), true, mouseX, mouseY,
                    name.trim().length() < 3 ? null : () -> hire(id));
            y += 18;
        }
        return y - start;
    }
}
