package de.rolandsw.schedulemc.client.screen;

import de.rolandsw.schedulemc.ScheduleMC;
import de.rolandsw.schedulemc.client.gui.theme.UiTheme;
import de.rolandsw.schedulemc.client.network.SmartphoneNetworkHandler;
import de.rolandsw.schedulemc.client.network.SmartphoneStatePacket;
import de.rolandsw.schedulemc.client.screen.apps.*;
import de.rolandsw.schedulemc.client.screen.phone.PhoneScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/** Home screen of the smartphone: all apps as a grid. */
@OnlyIn(Dist.CLIENT)
public class SmartphoneScreen extends PhoneScreen {

    private static final int COLUMNS = 3;
    private static final int CELL_W = 70;
    private static final int CELL_H = 40;
    private static final int ICON = 26;

    private static final ResourceLocation APP_MAP = ResourceLocation.fromNamespaceAndPath(ScheduleMC.MOD_ID, "textures/gui/apps/app_map.png");
    private static final ResourceLocation APP_DEALER = ResourceLocation.fromNamespaceAndPath(ScheduleMC.MOD_ID, "textures/gui/apps/app_dealer.png");
    private static final ResourceLocation APP_PRODUCTS = ResourceLocation.fromNamespaceAndPath(ScheduleMC.MOD_ID, "textures/gui/apps/app_products.png");
    private static final ResourceLocation APP_ORDER = ResourceLocation.fromNamespaceAndPath(ScheduleMC.MOD_ID, "textures/gui/apps/app_order.png");
    private static final ResourceLocation APP_CONTACTS = ResourceLocation.fromNamespaceAndPath(ScheduleMC.MOD_ID, "textures/gui/apps/app_contacts.png");
    private static final ResourceLocation APP_MESSAGES = ResourceLocation.fromNamespaceAndPath(ScheduleMC.MOD_ID, "textures/gui/apps/app_messages.png");
    private static final ResourceLocation APP_PLOT = ResourceLocation.fromNamespaceAndPath(ScheduleMC.MOD_ID, "textures/gui/apps/app_plot.png");
    private static final ResourceLocation APP_SETTINGS = ResourceLocation.fromNamespaceAndPath(ScheduleMC.MOD_ID, "textures/gui/apps/app_settings.png");
    private static final ResourceLocation APP_BANK = ResourceLocation.fromNamespaceAndPath(ScheduleMC.MOD_ID, "textures/gui/apps/app_bank.png");
    private static final ResourceLocation APP_CRIME = ResourceLocation.fromNamespaceAndPath(ScheduleMC.MOD_ID, "textures/gui/apps/app_crime.png");
    private static final ResourceLocation APP_ACHIEVEMENT = ResourceLocation.fromNamespaceAndPath(ScheduleMC.MOD_ID, "textures/gui/apps/app_achievement.png");
    private static final ResourceLocation APP_TOWING = ResourceLocation.fromNamespaceAndPath(ScheduleMC.MOD_ID, "textures/gui/apps/app_towing.png");
    private static final ResourceLocation APP_LEVEL = ResourceLocation.fromNamespaceAndPath(ScheduleMC.MOD_ID, "textures/gui/apps/app_level.png");
    private static final ResourceLocation APP_GANG = ResourceLocation.fromNamespaceAndPath(ScheduleMC.MOD_ID, "textures/gui/apps/app_gang.png");
    private static final ResourceLocation APP_MISSIONS = ResourceLocation.fromNamespaceAndPath(ScheduleMC.MOD_ID, "textures/gui/apps/app_missions.png");

    private static final ResourceLocation[] APP_ICONS = {APP_MAP, APP_DEALER, APP_PRODUCTS, APP_ORDER, APP_CONTACTS, APP_MESSAGES, APP_PLOT, APP_SETTINGS, APP_BANK, APP_CRIME, APP_ACHIEVEMENT, APP_TOWING, APP_LEVEL, APP_GANG, APP_MISSIONS};

    private static final String[] APP_NAMES = {
        "gui.smartphone.app_map",
        "gui.smartphone.app_dealer",
        "gui.smartphone.app_products",
        "gui.smartphone.app_order",
        "gui.smartphone.app_contacts",
        "gui.smartphone.app_messages",
        "gui.smartphone.app_plot",
        "gui.smartphone.app_settings",
        "gui.smartphone.app_bank",
        "gui.smartphone.app_crime",
        "gui.smartphone.app_achievements",
        "gui.smartphone.app_towing",
        "gui.smartphone.app_level",
        "gui.smartphone.app_gang",
        "gui.smartphone.app_missions"
    };

    /** True while the server believes this player is using the phone (protects from attacks). */
    private static boolean reportedOpen;

    public SmartphoneScreen() {
        super(Component.translatable("gui.smartphone.title"), null);
    }

    @Override
    protected void init() {
        super.init();
        report(true);
    }

    private int cellX(int index) {
        return leftPos + (WIDTH - COLUMNS * CELL_W) / 2 + index % COLUMNS * CELL_W;
    }

    private int cellY(int index) {
        return contentTop() + 2 + index / COLUMNS * CELL_H;
    }

    private int appAt(double mouseX, double mouseY) {
        for (int i = 0; i < APP_ICONS.length; i++) {
            if (inContent(mouseX, mouseY) && mouseX >= cellX(i) && mouseX < cellX(i) + CELL_W
                && mouseY >= cellY(i) - scroll() && mouseY < cellY(i) - scroll() + CELL_H) {
                return i;
            }
        }
        return -1;
    }

    @Override
    protected int renderContent(GuiGraphics g, int y, int mouseX, int mouseY) {
        int hovered = appAt(mouseX, mouseY);
        for (int i = 0; i < APP_ICONS.length; i++) {
            int x = cellX(i);
            int cellTop = y + 2 + i / COLUMNS * CELL_H;
            if (i == hovered) {
                g.fill(x + 2, cellTop, x + CELL_W - 2, cellTop + CELL_H - 1, UiTheme.SURFACE_HOVER);
            }
            g.blit(APP_ICONS[i], x + (CELL_W - ICON) / 2, cellTop + 2, 0, 0, ICON, ICON, ICON, ICON);
            String label = UiTheme.fit(font, Component.translatable(APP_NAMES[i]).getString(), CELL_W - 2);
            g.drawString(font, label, x + (CELL_W - font.width(label)) / 2, cellTop + ICON + 4, UiTheme.TEXT, false);
        }
        return (APP_ICONS.length + COLUMNS - 1) / COLUMNS * CELL_H + 4;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int app = button == 0 ? appAt(mouseX, mouseY) : -1;
        if (app >= 0 && minecraft != null) {
            minecraft.setScreen(createApp(app));
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private Screen createApp(int index) {
        return switch (index) {
            case 0 -> new de.rolandsw.schedulemc.mapview.presentation.screen.WorldMapScreen(this);
            case 1 -> new DealerAppScreen(this);
            case 2 -> new ProductsAppScreen(this);
            case 3 -> new OrderAppScreen(this);
            case 4 -> new ContactsAppScreen(this);
            case 5 -> new MessagesAppScreen(this);
            case 6 -> new PlotAppScreen(this);
            case 7 -> new SettingsAppScreen(this);
            case 8 -> new BankAppScreen(this);
            case 9 -> new CrimeStatsAppScreen(this);
            case 10 -> new AchievementAppScreen(this);
            case 11 -> new TowingServiceAppScreen(this);
            case 12 -> new ProducerLevelAppScreen(this);
            case 13 -> new GangAppScreen(this);
            default -> new MissionsAppScreen(this);
        };
    }

    @Override
    public void onClose() {
        report(false);
        super.onClose();
    }

    private static void report(boolean open) {
        reportedOpen = open;
        SmartphoneNetworkHandler.sendToServer(new SmartphoneStatePacket(open));
    }

    /**
     * Apps may close the phone without passing the home screen; report that too,
     * otherwise the player would stay protected from attacks.
     */
    public static void checkStillOpen(net.minecraft.client.gui.screens.Screen current) {
        if (reportedOpen && (current == null
                || current instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>
                || current instanceof net.minecraft.client.gui.screens.ChatScreen
                || current instanceof net.minecraft.client.gui.screens.PauseScreen
                || current instanceof net.minecraft.client.gui.screens.DeathScreen)) {
            report(false);
        }
    }

    public static boolean isOpen() {
        return net.minecraft.client.Minecraft.getInstance().screen instanceof SmartphoneScreen;
    }
}
