package de.rolandsw.schedulemc.mapview.presentation.screen;

import de.rolandsw.schedulemc.client.gui.theme.UiButton;
import de.rolandsw.schedulemc.client.gui.theme.UiTheme;
import de.rolandsw.schedulemc.mapview.config.MapViewConfiguration;
import de.rolandsw.schedulemc.mapview.MapViewConstants;
import de.rolandsw.schedulemc.mapview.config.MapOption;
import de.rolandsw.schedulemc.mapview.presentation.component.OptionButton;
import de.rolandsw.schedulemc.mapview.presentation.screen.BaseMapScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class MapOptionsScreen extends BaseMapScreen {
    private final Screen parent;
    private final MapViewConfiguration options;
    protected String screenTitle = "Minimap Options";

    public MapOptionsScreen(Screen parent) {
        this.parent = parent;
        this.setParentScreen(this.parent);

        this.options = MapViewConstants.getLightMapInstance().getMapOptions();
    }

    @Override
    public void init() {
        MapOption[] relevantOptions = { MapOption.LOCATION, MapOption.SIZE, MapOption.SHOW_TERRITORIES };
        this.screenTitle = I18n.get("options.minimap.title");

        for (int i = 0; i < relevantOptions.length; i++) {
            MapOption option = relevantOptions[i];
            OptionButton optionButton = new OptionButton(getWidth() / 2 - 155 + i % 2 * 160, getHeight() / 6 + 24 * (i >> 1), option, Component.literal(options.getKeyText(option)), this::optionClicked);
            this.addRenderableWidget(optionButton);
        }

        this.addRenderableWidget(new UiButton(this.getWidth() / 2 - 100, this.getHeight() - 28, 200, 20, Component.translatable("gui.done"),
            button -> MapViewConstants.getMinecraft().setScreen(this.parent), UiButton.Style.NORMAL));
    }

    protected void optionClicked(Button par1GuiButton) {
        MapOption option = ((OptionButton) par1GuiButton).returnEnumOptions();
        this.options.setOptionValue(option);
        par1GuiButton.setMessage(Component.literal(this.options.getKeyText(option)));
    }

    @Override
    public void render(GuiGraphics drawContext, int mouseX, int mouseY, float delta) {
        int left = this.getWidth() / 2 - 165;
        int top = this.getHeight() / 6 - 28;
        drawContext.fill(0, 0, this.getWidth(), this.getHeight(), 0x90000000);
        UiTheme.frame(drawContext, left, top, 330, 84);
        drawContext.fill(left, top, left + 330, top + 22, UiTheme.SURFACE);
        drawContext.drawString(this.font, this.screenTitle, left + 10, top + 7, 0xFFFFFFFF, false);
        super.render(drawContext, mouseX, mouseY, delta);
    }
}
