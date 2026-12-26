package de.rolandsw.schedulemc.vehicle.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import de.rolandsw.schedulemc.client.gui.theme.UiButton;
import de.rolandsw.schedulemc.client.gui.theme.UiTheme;
import de.rolandsw.schedulemc.config.ModConfigHandler;
import de.rolandsw.schedulemc.vehicle.TireType;
import de.rolandsw.schedulemc.vehicle.VehicleType;
import de.rolandsw.schedulemc.vehicle.VehicleUpgrades;
import de.rolandsw.schedulemc.vehicle.entity.VehicleEntity;
import de.rolandsw.schedulemc.vehicle.items.ModItems;
import de.rolandsw.schedulemc.vehicle.menu.WorkshopMenu;
import de.rolandsw.schedulemc.vehicle.network.VehicleNetwork;
import de.rolandsw.schedulemc.vehicle.network.WorkshopCartItem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Werkstatt: Übersicht, Wartung, Ausbauten, Reifen und Lack mit Warenkorb. */
public class WorkshopScreen extends AbstractContainerScreen<WorkshopMenu> {

    private static final int COL_BLACK = 0xFF000000;
    private static final int COL_WHITE = UiTheme.LINE;
    private static final int COL_SHADOW = 0xFF101114;
    private static final int COL_BG = UiTheme.BG;
    private static final int COL_CARD_BG = UiTheme.SURFACE;
    private static final int COL_CART_BG = UiTheme.SURFACE;
    private static final int COL_TEXT = 0xE8E6E1;
    private static final int COL_TEXT_LIGHT = 0x9A9EA6;
    private static final int COL_GREEN = 0x5FBF7F;
    private static final int COL_RED = 0xE5635B;
    private static final int COL_PRICE = 0x7FD093;
    private static final int COL_BAR_GOOD = 0xFF00CC00;
    private static final int COL_BAR_MED = 0xFFCCCC00;
    private static final int COL_BAR_BAD = 0xFFCC0000;
    private static final int COL_BAR_BG = UiTheme.SLOT;

    private static final int CART_VISIBLE_ITEMS = 6;
    private static final String[] COLOR_KEYS = {
            "workshop.gui.color.white", "workshop.gui.color.black",
            "workshop.gui.color.red", "workshop.gui.color.blue",
            "workshop.gui.color.yellow"
    };
    private static final int[] COLOR_HEX = {0xF2F2F2, 0x222327, 0xC01A22, 0x1F4E9C, 0xF2C401};

    private enum Tab { OVERVIEW, SERVICE, UPGRADE, TIRES, PAINT }

    /** Zeilen im Reiter Reifen. */
    private static final int TIRE_ROW_TOP = 39, TIRE_ROW_HEIGHT = 33;

    private final VehicleEntity vehicle;
    private Tab currentTab = Tab.OVERVIEW;
    private final List<WorkshopCartItem> cart = new ArrayList<>();
    private Button tabPaint;
    private Button btnAddRepair, btnAddBattery, btnAddOil;
    private Button btnAddMotor, btnAddTank;
    private final List<Button> tireButtons = new ArrayList<>();
    private final List<Button> paintButtons = new ArrayList<>();
    private int selectedPaintColor = -1;
    private Button btnAddPaint;
    private final List<Button> cartRemoveButtons = new ArrayList<>();
    private Button btnCheckout;
    private int cartScrollOffset = 0;
    private boolean checkoutSent = false;
    private float previewTurn;

    public WorkshopScreen(WorkshopMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.vehicle = menu.getVehicle();
        imageWidth = 370;
        imageHeight = 236;
    }

    /** Beträge rechtsbündig, damit auch große Kontostände im Warenkorb bleiben. */
    private void drawValue(GuiGraphics g, String value, int cartX, int y, int color) {
        g.drawString(font, value, cartX + 148 - font.width(value), y, color, false);
    }

    private String tr(String key, Object... args) {
        // Minecraft macht aus %.2f in Sprachdateien %s: Zahlen deshalb hier selbst formatieren
        int decimals = key.endsWith("_short") || key.contains("status") || key.contains("percent") ? 0 : 2;
        Object[] text = args.clone();
        for (int i = 0; i < text.length; i++) {
            if (text[i] instanceof Double || text[i] instanceof Float) {
                text[i] = String.format(Locale.GERMANY, "%." + decimals + "f", ((Number) text[i]).doubleValue());
            }
        }
        return Component.translatable(key, text).getString();
    }

    private String colorName(int index) {
        return index >= 0 && index < COLOR_KEYS.length ? tr(COLOR_KEYS[index]) : "?";
    }

    @Override
    protected void init() {
        super.init();
        if (vehicle == null) return;
        selectedPaintColor = vehicle.getPaintColor();

        int tabH = 16;
        int tabY = topPos + 5;
        int tabX = leftPos + 5;
        if (menu.isPaintShop()) {
            currentTab = Tab.PAINT;
        } else {
        addRenderableWidget(new UiButton(tabX, tabY, 56, tabH, Component.translatable("workshop.tab.overview"), b -> switchTab(Tab.OVERVIEW), UiButton.Style.NORMAL));
        tabX += 58;
        addRenderableWidget(new UiButton(tabX, tabY, 50, tabH, Component.translatable("workshop.tab.service"), b -> switchTab(Tab.SERVICE), UiButton.Style.NORMAL));
        tabX += 52;
        addRenderableWidget(new UiButton(tabX, tabY, 55, tabH, Component.translatable("workshop.tab.upgrades"), b -> switchTab(Tab.UPGRADE), UiButton.Style.NORMAL));
        tabX += 57;
        if (hasTires()) {
            addRenderableWidget(new UiButton(tabX, tabY, 50, tabH, Component.translatable("workshop.tab.tires"), b -> switchTab(Tab.TIRES), UiButton.Style.NORMAL));
            tabX += 52;
        }
        }
        tabPaint = menu.isPaintShop() ? addRenderableWidget(new UiButton(tabX, tabY, 50, tabH, Component.translatable("workshop.tab.paint"), b -> switchTab(Tab.PAINT), UiButton.Style.NORMAL)) : null;

        btnAddRepair = cartButton(leftPos + 100, topPos + 60, 96, 16, () -> new WorkshopCartItem(WorkshopCartItem.Type.SERVICE_REPAIR));
        btnAddBattery = cartButton(leftPos + 100, topPos + 100, 96, 16, () -> new WorkshopCartItem(WorkshopCartItem.Type.SERVICE_BATTERY));
        btnAddOil = cartButton(leftPos + 100, topPos + 140, 96, 16, () -> new WorkshopCartItem(WorkshopCartItem.Type.SERVICE_OIL));

        btnAddMotor = cartButton(leftPos + 106, topPos + 42, 88, 13, () -> new WorkshopCartItem(WorkshopCartItem.Type.UPGRADE_MOTOR, vehicle.getMotorLevel() + 1));
        btnAddTank = cartButton(leftPos + 106, topPos + 82, 88, 13, () -> new WorkshopCartItem(WorkshopCartItem.Type.UPGRADE_TANK, vehicle.getTankLevel() + 1));

        tireButtons.clear();
        List<TireType> tires = VehicleUpgrades.tires(vehicle.type);
        for (int i = 0; i < tires.size(); i++) {
            TireType tire = tires.get(i);
            tireButtons.add(addRenderableWidget(new UiButton(leftPos + 140, topPos + TIRE_ROW_TOP + i * TIRE_ROW_HEIGHT + 2, 56, 11,
                    Component.translatable("workshop.btn.mount"), b -> {
                        // nur ein Reifenwechsel je Auftrag: die neue Wahl ersetzt die alte
                        cart.removeIf(item -> item.type() == WorkshopCartItem.Type.TIRE_CHANGE);
                        addToCart(WorkshopCartItem.tire(tire));
                    }, UiButton.Style.NORMAL)));
        }

        paintButtons.clear();
        for (int i = 0; i < 5; i++) {
            final int color = i;
            paintButtons.add(addRenderableWidget(new UiButton(leftPos + 12 + i % 3 * 38, topPos + 60 + i / 3 * 38, 30, 30,
                    Component.literal(""), b -> { selectedPaintColor = color; updateWidgetVisibility(); }, UiButton.Style.NORMAL)));
        }
        btnAddPaint = addRenderableWidget(new UiButton(leftPos + 8, topPos + 178, 96, 16, Component.translatable("workshop.btn.add_to_cart"), b -> {
            if (selectedPaintColor >= 0 && selectedPaintColor != vehicle.getPaintColor()) {
                cart.removeIf(item -> item.type() == WorkshopCartItem.Type.PAINT_CHANGE);
                addToCart(new WorkshopCartItem(WorkshopCartItem.Type.PAINT_CHANGE, selectedPaintColor));
            }
        }, UiButton.Style.NORMAL));

        initCartRemoveButtons();
        btnCheckout = addRenderableWidget(new UiButton(leftPos + 10, topPos + imageHeight - 28, 160, 20,
                Component.translatable("workshop.btn.checkout"), b -> { sendCheckout(); onClose(); }, UiButton.Style.NORMAL));
        addRenderableWidget(new UiButton(leftPos + 180, topPos + imageHeight - 28, 160, 20,
                Component.translatable("workshop.btn.leave"), b -> onClose(), UiButton.Style.NORMAL));
        updateCheckoutButton();
        updateWidgetVisibility();
    }

    private Button cartButton(int x, int y, int width, int height, java.util.function.Supplier<WorkshopCartItem> item) {
        return addRenderableWidget(new UiButton(x, y, width, height, Component.translatable("workshop.btn.add_to_cart"),
                b -> addToCart(item.get()), UiButton.Style.NORMAL));
    }

    private void initCartRemoveButtons() {
        cartRemoveButtons.forEach(this::removeWidget);
        cartRemoveButtons.clear();
        int cartX = leftPos + imageWidth - 160 + 135;
        int cartItemY = topPos + 40;
        int visibleCount = Math.min(cart.size() - cartScrollOffset, CART_VISIBLE_ITEMS);
        for (int i = 0; i < visibleCount; i++) {
            final int idx = i + cartScrollOffset;
            cartRemoveButtons.add(addRenderableWidget(new UiButton(cartX, cartItemY + i * 14, 12, 10, Component.literal("\u00D7"), b -> {
                if (idx < cart.size()) {
                    cart.remove(idx);
                    initCartRemoveButtons();
                    updateCheckoutButton();
                    updateWidgetVisibility();
                }
            }, UiButton.Style.NORMAL)));
        }
    }

    private void updateCheckoutButton() {
        if (btnCheckout == null) return;
        if (cart.isEmpty()) {
            btnCheckout.active = false;
            btnCheckout.setMessage(Component.translatable("workshop.btn.checkout_empty"));
        } else {
            btnCheckout.active = true;
            btnCheckout.setMessage(Component.literal(tr("workshop.gui.checkout_total", cartTotal())));
        }
    }

    private void switchTab(Tab tab) {
        currentTab = tab;
        updateWidgetVisibility();
    }

    private void updateWidgetVisibility() {
        boolean service = currentTab == Tab.SERVICE;
        boolean upgrade = currentTab == Tab.UPGRADE;
        boolean paint = currentTab == Tab.PAINT && vehicle.type.isPaintable();
        if (tabPaint != null) tabPaint.visible = vehicle.type.isPaintable();

        if (btnAddRepair != null) btnAddRepair.visible = service && !inCart(WorkshopCartItem.Type.SERVICE_REPAIR) && damagePercent() > 0;
        if (btnAddBattery != null) btnAddBattery.visible = service && !inCart(WorkshopCartItem.Type.SERVICE_BATTERY) && batteryPercent() < 100;
        if (btnAddOil != null) btnAddOil.visible = service && !inCart(WorkshopCartItem.Type.SERVICE_OIL);

        if (btnAddMotor != null) btnAddMotor.visible = upgrade && vehicle.getMotorLevel() < 3 && !inCart(WorkshopCartItem.Type.UPGRADE_MOTOR);
        if (btnAddTank != null) btnAddTank.visible = upgrade && vehicle.getTankLevel() < 3 && !inCart(WorkshopCartItem.Type.UPGRADE_TANK);

        List<TireType> tires = VehicleUpgrades.tires(vehicle.type);
        for (int i = 0; i < tireButtons.size(); i++) {
            tireButtons.get(i).visible = currentTab == Tab.TIRES && tires.get(i) != vehicle.getTire() && !isOrdered(tires.get(i));
        }

        for (Button button : paintButtons) button.visible = paint;
        if (btnAddPaint != null) btnAddPaint.visible = paint && selectedPaintColor >= 0 && selectedPaintColor != vehicle.getPaintColor()
                && !inCart(WorkshopCartItem.Type.PAINT_CHANGE);
        for (Button button : cartRemoveButtons) button.visible = true;
    }

    private boolean hasTires() {
        return vehicle.type.tires != VehicleType.TireFamily.NONE;
    }

    private void addToCart(WorkshopCartItem item) {
        if (inCart(item.type())) return;
        cart.add(item);
        initCartRemoveButtons();
        updateCheckoutButton();
        updateWidgetVisibility();
    }

    private boolean isOrdered(TireType tire) {
        return cart.stream().anyMatch(item -> item.tireType() == tire);
    }

    private boolean inCart(WorkshopCartItem.Type type) {
        return cart.stream().anyMatch(item -> item.type() == type);
    }

    private double cartTotal() {
        if (vehicle == null || cart.isEmpty()) return 0;
        double total = ModConfigHandler.COMMON.WORKSHOP_BASE_INSPECTION_FEE.get();
        for (WorkshopCartItem item : cart) total += item.calculateCost(vehicle);
        return total;
    }

    private void sendCheckout() {
        if (checkoutSent || vehicle == null || cart.isEmpty()) return;
        checkoutSent = true;
        VehicleNetwork.CHANNEL.sendToServer(new VehicleNetwork.Checkout(new ArrayList<>(cart)));
    }

    /** Ohne zu bezahlen gehen gibt das Fahrzeug wieder frei. */
    private void leaveWithoutPaying() {
        if (checkoutSent || vehicle == null) return;
        checkoutSent = true;
        VehicleNetwork.CHANNEL.sendToServer(new VehicleNetwork.Checkout(List.of()));
    }

    @Override
    public void onClose() {
        leaveWithoutPaying();
        super.onClose();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 264 || keyCode == 265) return true; // Pfeiltasten
        if (keyCode == 256) { // ESC
            onClose();
            return true;
        }
        if (minecraft != null && minecraft.options.keyInventory.matches(keyCode, scanCode)) return true;
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTicks, int mouseX, int mouseY) {
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        int x = leftPos, y = topPos, w = imageWidth, h = imageHeight;
        drawFrame(g, x, y, w, h);
        drawInsetPanel(g, x + 3, y + 3, w - 6, 18, 0xFF8B8B8B);
        int contentW = w - 165;
        drawInsetPanel(g, x + 3, y + 24, contentW, h - 56, COL_CARD_BG);
        drawInsetPanel(g, x + contentW + 6, y + 24, w - contentW - 9, h - 56, COL_CART_BG);
        drawInsetPanel(g, x + 3, y + h - 30, w - 6, 27, UiTheme.SURFACE);

        // Karten und Texte gehören in den Hintergrund: die Knöpfe liegen darüber
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        renderContent(g, partialTicks);
        g.pose().popPose();
    }

    private void drawFrame(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + 1, COL_BLACK);
        g.fill(x, y + h - 1, x + w, y + h, COL_BLACK);
        g.fill(x, y, x + 1, y + h, COL_BLACK);
        g.fill(x + w - 1, y, x + w, y + h, COL_BLACK);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, COL_WHITE);
        g.fill(x + 1, y + 1, x + 2, y + h - 1, COL_WHITE);
        g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, COL_SHADOW);
        g.fill(x + w - 2, y + 1, x + w - 1, y + h - 1, COL_SHADOW);
        g.fill(x + 2, y + 2, x + w - 2, y + h - 2, COL_BG);
    }

    private void drawInsetPanel(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, COL_SHADOW);
        g.fill(x, y, x + 1, y + h, COL_SHADOW);
        g.fill(x, y + h - 1, x + w, y + h, COL_WHITE);
        g.fill(x + w - 1, y, x + w, y + h, COL_WHITE);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, color);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        // Karten und Texte stehen in renderBg, sonst würden sie die Knöpfe verdecken.
        // Die Farbfelder gehören dagegen auf ihre Knöpfe.
        if (vehicle != null && currentTab == Tab.PAINT) renderSwatches(g);
    }

    private void renderContent(GuiGraphics g, float partialTicks) {
        if (vehicle == null || vehicle.isRemoved()) {
            g.drawString(font, tr("workshop.gui.no_vehicle"), 10, 30, COL_RED, false);
            return;
        }
        switch (currentTab) {
            case OVERVIEW -> renderOverviewTab(g, partialTicks);
            case SERVICE -> renderServiceTab(g);
            case UPGRADE -> renderUpgradeTab(g);
            case TIRES -> renderTiresTab(g);
            case PAINT -> renderPaintTab(g);
        }
        renderCart(g);
    }

    private void renderOverviewTab(GuiGraphics g, float partialTicks) {
        int x = 8;
        int y = 28;
        g.drawString(font, vehicle.getDisplayName().getString() + "  " + vehicle.getPlate(), x, y, COL_TEXT, false);
        y += 11;
        renderPreview(g, 100, y + 38, partialTicks);
        y += 42;

        String odometer = String.format("%,d", vehicle.getOdometer()).replace(",", tr("workshop.gui.thousand_sep"));
        g.drawString(font, tr("workshop.gui.odometer", odometer), x, y, COL_TEXT, false);
        y += 11;
        g.drawString(font, tr("workshop.gui.condition_header"), x, y, COL_TEXT, false);
        y += 11;
        renderBar(g, x, y, tr("workshop.gui.damage"), 100 - damagePercent());
        y += 16;
        renderBar(g, x, y, tr("workshop.gui.battery_label"), batteryPercent());
        y += 17;
        g.drawString(font, tr("workshop.gui.parts_header"), x, y, COL_TEXT, false);
        y += 11;
        g.drawString(font, tr("workshop.gui.part_motor", motorName(vehicle.getMotorLevel())), x, y, COL_TEXT_LIGHT, false);
        y += 10;
        g.drawString(font, tr("workshop.gui.part_tank", tankName(vehicle.getTankLevel())), x, y, COL_TEXT_LIGHT, false);
        y += 10;
        if (hasTires()) {
            g.drawString(font, tr("workshop.gui.part_tire", tireName(vehicle.getTire())), x, y, COL_TEXT_LIGHT, false);
            y += 10;
        }
        if (vehicle.type.isPaintable()) {
            g.drawString(font, tr("workshop.gui.part_paint", colorName(vehicle.getPaintColor())), x, y, COL_TEXT_LIGHT, false);
        }
    }

    /** Das Fahrzeug dreht sich als kleine Vorschau; die Länge bestimmt den Maßstab. */
    private void renderPreview(GuiGraphics g, int x, int y, float partialTicks) {
        previewTurn = (previewTurn + partialTicks) % 360;
        float scale = Math.min(20F, 80F / Math.max(vehicle.type.dimensions.length(), vehicle.type.dimensions.width()));
        g.pose().pushPose();
        g.pose().translate(x, y, 100D);
        g.pose().scale(scale, scale, -scale);
        g.pose().mulPose(Axis.ZP.rotationDegrees(180F));
        g.pose().mulPose(Axis.XP.rotationDegrees(-12F));
        g.pose().mulPose(Axis.YP.rotationDegrees(previewTurn));
        EntityRenderDispatcher dispatcher = minecraft.getEntityRenderDispatcher();
        dispatcher.setRenderShadow(false);
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        float yaw = vehicle.getYRot();
        dispatcher.render(vehicle, 0D, 0D, 0D, yaw, 1F, g.pose(), buffers, 0xF000F0);
        buffers.endBatch();
        dispatcher.setRenderShadow(true);
        g.pose().popPose();
    }

    private void renderServiceTab(GuiGraphics g) {
        int x = 8;
        int y = 28;
        g.drawString(font, tr("workshop.gui.service_title"), x, y, COL_TEXT, false);
        y += 12;
        drawServiceCard(g, x, y, tr("workshop.gui.service.repair"), tr("workshop.gui.service.repair_status", damagePercent()),
                damagePercent() > 0 ? damagePercent() * ModConfigHandler.COMMON.WORKSHOP_REPAIR_COST_PER_PERCENT.get() : 0,
                inCart(WorkshopCartItem.Type.SERVICE_REPAIR));
        y += 40;
        drawServiceCard(g, x, y, tr("workshop.gui.service.battery"), tr("workshop.gui.service.battery_status", batteryPercent()),
                batteryPercent() < 100 ? (100 - batteryPercent()) * ModConfigHandler.COMMON.WORKSHOP_BATTERY_COST_PER_PERCENT.get() : 0,
                inCart(WorkshopCartItem.Type.SERVICE_BATTERY));
        y += 40;
        drawServiceCard(g, x, y, tr("workshop.gui.service.oil"), tr("workshop.gui.service.oil_status", vehicle.getOil()),
                ModConfigHandler.COMMON.WORKSHOP_OIL_CHANGE_COST.get(), inCart(WorkshopCartItem.Type.SERVICE_OIL));
    }

    private void drawServiceCard(GuiGraphics g, int x, int y, String title, String subtitle, double cost, boolean inCart) {
        g.fill(x, y, x + 190, y + 37, UiTheme.LINE);
        g.fill(x + 1, y + 1, x + 189, y + 36, UiTheme.SURFACE);
        g.drawString(font, title, x + 4, y + 2, COL_TEXT, false);
        g.drawString(font, subtitle, x + 4, y + 12, COL_TEXT_LIGHT, false);
        if (inCart) g.drawString(font, tr("workshop.gui.in_order"), x + 4, y + 23, COL_GREEN, false);
        else g.drawString(font, tr("workshop.gui.price_format", cost), x + 4, y + 23, COL_PRICE, false);
    }

    private void renderUpgradeTab(GuiGraphics g) {
        int x = 8;
        int y = 28;
        g.drawString(font, tr("workshop.gui.upgrade_title"), x, y, COL_TEXT, false);
        y += 12;

        int motor = vehicle.getMotorLevel();
        drawUpgradeCard(g, x, y, tr("workshop.gui.upgrade.motor"), tr("workshop.gui.upgrade.current", motorName(motor), motor),
                motor < 3 ? tr("workshop.gui.upgrade.next", motorName(motor + 1), motor + 1) : null,
                motor < 3 ? new WorkshopCartItem(WorkshopCartItem.Type.UPGRADE_MOTOR, motor + 1).calculateCost(vehicle) : -1,
                motor >= 3, inCart(WorkshopCartItem.Type.UPGRADE_MOTOR));
        y += 40;

        int tank = vehicle.getTankLevel();
        drawUpgradeCard(g, x, y, tr("workshop.gui.upgrade.tank"), tr("workshop.gui.upgrade.current", tankName(tank), tank),
                tank < 3 ? tr("workshop.gui.upgrade.next", tankName(tank + 1), tank + 1) : null,
                tank < 3 ? new WorkshopCartItem(WorkshopCartItem.Type.UPGRADE_TANK, tank + 1).calculateCost(vehicle) : -1,
                tank >= 3, inCart(WorkshopCartItem.Type.UPGRADE_TANK));
    }

    /** Titel mit Preis (oben rechts liegt der Knopf), darunter Ist- und Zielzustand. */
    private void drawUpgradeCard(GuiGraphics g, int x, int y, String title, String current, String next, double cost, boolean isMax, boolean inCart) {
        g.fill(x, y, x + 190, y + 38, UiTheme.LINE);
        g.fill(x + 1, y + 1, x + 189, y + 37, UiTheme.SURFACE);
        if (isMax) {
            g.drawString(font, title + "  " + tr("workshop.gui.upgrade.max"), x + 4, y + 3, COL_GREEN, false);
            g.drawString(font, current, x + 4, y + 14, COL_TEXT_LIGHT, false);
            return;
        }
        g.drawString(font, title, x + 4, y + 3, COL_TEXT, false);
        String price = inCart ? tr("workshop.gui.in_order") : tr("workshop.gui.price_format_short", cost);
        g.drawString(font, price, x + 8 + font.width(title), y + 3, inCart ? COL_GREEN : COL_PRICE, false);
        g.drawString(font, current, x + 4, y + 15, COL_TEXT_LIGHT, false);
        if (next != null) g.drawString(font, next, x + 4, y + 26, COL_TEXT_LIGHT, false);
    }

    /** Alle passenden Reifen: Bild, Preis, Jahreszeit und was sie beim Fahren bringen. */
    private void renderTiresTab(GuiGraphics g) {
        int x = 8;
        g.drawString(font, tr("workshop.gui.tires_title"), x, 28, COL_TEXT, false);
        List<TireType> tires = VehicleUpgrades.tires(vehicle.type);
        for (int i = 0; i < tires.size(); i++) {
            TireType tire = tires.get(i);
            int y = TIRE_ROW_TOP + i * TIRE_ROW_HEIGHT;
            g.fill(x, y, x + 190, y + 32, UiTheme.LINE);
            g.fill(x + 1, y + 1, x + 189, y + 31, UiTheme.SURFACE);
            g.renderItem(new ItemStack(ModItems.tire(tire)), x + 3, y + 3);

            String name = tireName(tire);
            g.drawString(font, name, x + 22, y + 3, COL_TEXT, false);
            boolean mounted = tire == vehicle.getTire();
            String state = mounted ? tr("workshop.gui.tire.mounted") : isOrdered(tire) ? tr("workshop.gui.in_order")
                    : tr("workshop.gui.price_format_short", WorkshopCartItem.tire(tire).calculateCost(vehicle));
            g.drawString(font, state, x + 26 + font.width(name), y + 3, mounted || isOrdered(tire) ? COL_GREEN : COL_PRICE, false);

            int loss = Math.round((1 - tire.offroadSpeed()) * 100);
            String season = tr("workshop.gui.tire.season." + tire.getSeasonType().name().toLowerCase(Locale.ROOT));
            g.drawString(font, season + " \u00B7 " + (loss > 0 ? tr("workshop.gui.tire.offroad_loss", loss) : tr("workshop.gui.tire.offroad_full")),
                    x + 22, y + 13, COL_TEXT_LIGHT, false);
            g.drawString(font, tire.stage() == 0 ? tr("workshop.gui.tire.handling_normal")
                    : tr("workshop.gui.tire.handling", Math.round((tire.brakeFactor() - 1) * 100), Math.round((tire.steeringFactor() - 1) * 100)),
                    x + 22, y + 22, COL_TEXT_LIGHT, false);
        }
    }

    private void renderSwatches(GuiGraphics g) {
        for (int i = 0; i < 5 && i < paintButtons.size(); i++) {
            int bx = 12 + i % 3 * 38;
            int by = 60 + i / 3 * 38;
            g.fill(bx + 1, by + 1, bx + 29, by + 29, 0xFF000000 | COLOR_HEX[i]);
            if (selectedPaintColor == i) {
                g.fill(bx - 2, by - 2, bx + 32, by, COL_WHITE);
                g.fill(bx - 2, by + 30, bx + 32, by + 32, COL_WHITE);
                g.fill(bx - 2, by, bx, by + 30, COL_WHITE);
                g.fill(bx + 30, by, bx + 32, by + 30, COL_WHITE);
            }
        }
    }

    private void renderPaintTab(GuiGraphics g) {
        int x = 8;
        int y = 28;
        g.drawString(font, tr("workshop.gui.paint_title"), x, y, COL_TEXT, false);
        y += 14;
        g.drawString(font, tr("workshop.gui.paint.current", colorName(vehicle.getPaintColor())), x, y, COL_TEXT_LIGHT, false);
        int infoY = y + 18 + 76 + 5;
        if (selectedPaintColor >= 0 && selectedPaintColor < COLOR_KEYS.length) {
            g.drawString(font, tr("workshop.gui.paint.selection", colorName(selectedPaintColor)), x, infoY, COL_TEXT, false);
            if (selectedPaintColor == vehicle.getPaintColor()) {
                g.drawString(font, tr("workshop.gui.paint.same_color"), x, infoY + 12, COL_TEXT_LIGHT, false);
            } else {
                g.drawString(font, tr("workshop.gui.paint.cost", ModConfigHandler.COMMON.WORKSHOP_PAINT_CHANGE_COST.get()), x, infoY + 12, COL_PRICE, false);
                if (inCart(WorkshopCartItem.Type.PAINT_CHANGE)) g.drawString(font, tr("workshop.gui.in_order"), x, infoY + 24, COL_GREEN, false);
            }
        }
    }

    private void renderCart(GuiGraphics g) {
        int cartX = imageWidth - 157;
        int y = 27;
        g.drawString(font, tr("workshop.gui.cart_title"), cartX, y, COL_TEXT, false);
        y += 13;
        if (cart.isEmpty()) {
            g.drawString(font, tr("workshop.gui.cart.empty"), cartX, y, COL_TEXT_LIGHT, false);
        } else {
            int visibleCount = Math.min(cart.size() - cartScrollOffset, CART_VISIBLE_ITEMS);
            for (int i = 0; i < visibleCount; i++) {
                WorkshopCartItem item = cart.get(i + cartScrollOffset);
                g.drawString(font, cartItemName(item), cartX, y, COL_TEXT, false);
                g.drawString(font, tr("workshop.gui.price_format_short", item.calculateCost(vehicle)), cartX + 100, y, COL_PRICE, false);
                y += 14;
            }
            if (cart.size() > CART_VISIBLE_ITEMS) g.drawString(font, "...", cartX, y, COL_TEXT_LIGHT, false);
        }

        y = imageHeight - 95;
        g.fill(cartX, y, cartX + 148, y + 1, COL_SHADOW);
        y += 4;
        if (cart.isEmpty()) return;

        double fee = ModConfigHandler.COMMON.WORKSHOP_BASE_INSPECTION_FEE.get();
        double total = cartTotal();
        g.drawString(font, tr("workshop.gui.cart.inspection"), cartX, y, COL_TEXT_LIGHT, false);
        drawValue(g, tr("workshop.gui.price_format", fee), cartX, y, COL_TEXT_LIGHT);
        y += 11;
        g.drawString(font, tr("workshop.gui.cart.services"), cartX, y, COL_TEXT_LIGHT, false);
        drawValue(g, tr("workshop.gui.price_format", total - fee), cartX, y, COL_TEXT_LIGHT);
        y += 13;
        g.fill(cartX, y - 2, cartX + 148, y - 1, COL_TEXT);
        g.drawString(font, tr("workshop.gui.cart.total"), cartX, y, COL_TEXT, false);
        drawValue(g, tr("workshop.gui.price_format", total), cartX, y, COL_TEXT);
        y += 16;
        if (minecraft != null && minecraft.player != null) {
            double balance = de.rolandsw.schedulemc.economy.network.ClientBankDataCache.currentBalance(minecraft.player.getUUID());
            g.drawString(font, tr("workshop.gui.cart.balance"), cartX, y, COL_TEXT_LIGHT, false);
            drawValue(g, tr("workshop.gui.price_format", balance), cartX, y, COL_TEXT_LIGHT);
            y += 11;
            g.drawString(font, tr("workshop.gui.cart.after"), cartX, y, COL_TEXT_LIGHT, false);
            drawValue(g, tr("workshop.gui.price_format", balance - total), cartX, y, balance >= total ? COL_GREEN : COL_RED);
        }
    }

    private String cartItemName(WorkshopCartItem item) {
        return switch (item.type()) {
            case SERVICE_REPAIR -> tr("workshop.gui.cart.item.repair");
            case SERVICE_BATTERY -> tr("workshop.gui.cart.item.battery");
            case SERVICE_OIL -> tr("workshop.gui.cart.item.oil");
            case UPGRADE_MOTOR -> tr("workshop.gui.cart.item.motor", item.value());
            case UPGRADE_TANK -> tr("workshop.gui.cart.item.tank", item.value());
            case PAINT_CHANGE -> tr("workshop.gui.cart.item.paint");
            case TIRE_CHANGE -> tr("workshop.gui.cart.item.tire", tireName(item.tireType()));
        };
    }

    private void renderBar(GuiGraphics g, int x, int y, String label, float percent) {
        float clamped = Math.max(0, Math.min(100, percent));
        g.drawString(font, label + ":", x, y, COL_TEXT, false);
        g.fill(x, y + 10, x + 130, y + 15, COL_BAR_BG);
        int color = clamped > 75 ? COL_BAR_GOOD : clamped > 40 ? COL_BAR_MED : COL_BAR_BAD;
        g.fill(x, y + 10, x + (int) (130 * clamped / 100F), y + 15, color);
        g.drawString(font, tr("workshop.gui.percent_format", clamped), x + 134, y, COL_TEXT_LIGHT, false);
    }

    private float batteryPercent() {
        return vehicle == null ? 0 : Math.round(1000F * vehicle.getBattery() / VehicleEntity.MAX_BATTERY) / 10F;
    }

    private float damagePercent() {
        return vehicle == null ? 0 : Math.round(Math.min(vehicle.getDamage(), 100) * 10F) / 10F;
    }

    private String motorName(int level) {
        return switch (level) {
            case 2 -> tr("workshop.gui.motor.performance");
            case 3 -> tr("workshop.gui.motor.performance2");
            default -> tr("workshop.gui.motor.normal");
        };
    }

    private String tankName(int level) {
        var config = ModConfigHandler.VEHICLE_SERVER;
        int milliBuckets = switch (level) {
            case 2 -> config.tankMediumMaxFuel.get();
            case 3 -> config.tankLargeMaxFuel.get();
            default -> config.tankSmallMaxFuel.get();
        };
        double litres = milliBuckets / 1000.0;
        return (litres == Math.rint(litres) ? String.valueOf((int) litres) : String.valueOf(litres)) + " L";
    }

    private String tireName(TireType tire) {
        return tr("workshop.gui.tire." + tire.id);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (mouseX >= leftPos + imageWidth - 160) {
            if (delta > 0 && cartScrollOffset > 0) cartScrollOffset--;
            else if (delta < 0 && cartScrollOffset < cart.size() - CART_VISIBLE_ITEMS) cartScrollOffset++;
            initCartRemoveButtons();
            updateWidgetVisibility();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }
}
