package de.rolandsw.schedulemc.vehicle.gui;

import de.rolandsw.schedulemc.client.gui.theme.UiTheme;
import de.rolandsw.schedulemc.client.gui.theme.UiButton;
import com.mojang.blaze3d.systems.RenderSystem;
import de.rolandsw.schedulemc.config.ModConfigHandler;
import de.rolandsw.schedulemc.vehicle.Main;
import de.rolandsw.schedulemc.vehicle.entity.vehicle.base.EntityGenericVehicle;
import de.rolandsw.schedulemc.vehicle.entity.vehicle.parts.*;
import de.rolandsw.schedulemc.vehicle.items.IVehiclePart;
import de.rolandsw.schedulemc.vehicle.net.*;
import de.rolandsw.schedulemc.vehicle.util.VehicleUtils;
import de.maxhenkel.corelib.inventory.ScreenBase;
import de.maxhenkel.corelib.math.MathUtils;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class GuiWorkshop extends ScreenBase<ContainerWorkshop> {

    private static final ResourceLocation WORKSHOP_GUI_TEXTURE = ResourceLocation.fromNamespaceAndPath(Main.MODID, "textures/gui/gui_workshop.png");

    // Colors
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

    private final EntityGenericVehicle vehicle;
    final private VehicleUtils.VehicleRenderer vehicleRenderer;

    // Tab system
    private enum Tab { OVERVIEW, SERVICE, UPGRADE, PAINT, CONTAINER }
    private Tab currentTab = Tab.OVERVIEW;

    // Shopping cart
    private final List<WorkshopCartItem> cart = new ArrayList<>();

    // Tab buttons (only tabContainer stored — needed to set visibility for truck mode)
    private Button tabContainer;

    // Service buttons (add to cart)
    private Button btnAddRepair, btnAddBattery, btnAddOil, btnTireSeasonSwitch;

    // Upgrade buttons (add to cart)
    private Button btnAddMotor, btnAddTank, btnAddTire, btnAddFender;

    // Paint buttons
    private final List<Button> paintButtons = new ArrayList<>();
    private int selectedPaintColor = -1;
    private Button btnAddPaint;

    // Container buttons (direct operations, not cart)
    private Button btnInstallItemContainer, btnRemoveItemContainer;
    private Button btnInstallFluidContainer, btnRemoveFluidContainer;

    // Cart remove buttons
    private final List<Button> cartRemoveButtons = new ArrayList<>();

    // Bottom buttons
    private Button btnCheckout;

    // Cart scroll offset
    private int cartScrollOffset = 0;
    private static final int CART_VISIBLE_ITEMS = 6;

    // Guard against double checkout messages
    private boolean checkoutSent = false;

    // Color translation keys (indexed by paint color ID)
    private static final String[] COLOR_KEYS = {
            "workshop.gui.color.white", "workshop.gui.color.black",
            "workshop.gui.color.red", "workshop.gui.color.blue",
            "workshop.gui.color.yellow"
    };

    /** Betraege rechtsbuendig, damit auch grosse Kontostaende im Warenkorb bleiben. */
    private void drawValue(GuiGraphics g, String value, int cartX, int y, int color) {
        g.drawString(font, value, cartX + 148 - font.width(value), y, color, false);
    }

    private String tr(String key, Object... args) {
        // Minecraft macht aus %.2f in Sprachdateien %s: Zahlen deshalb hier selbst formatieren
        int decimals = key.endsWith("_short") || key.contains("status") || key.contains("percent") ? 0 : 2;
        Object[] text = args.clone();
        for (int i = 0; i < text.length; i++) {
            if (text[i] instanceof Double || text[i] instanceof Float) {
                text[i] = String.format(java.util.Locale.GERMANY, "%." + decimals + "f", ((Number) text[i]).doubleValue());
            }
        }
        return Component.translatable(key, text).getString();
    }

    private String getColorName(int index) {
        if (index >= 0 && index < COLOR_KEYS.length) {
            return tr(COLOR_KEYS[index]);
        }
        return "?";
    }

    public GuiWorkshop(ContainerWorkshop containerWorkshop, Inventory playerInv, Component title) {
        super(WORKSHOP_GUI_TEXTURE, containerWorkshop, playerInv, title);
        this.vehicle = containerWorkshop.getVehicle();
        this.vehicleRenderer = new VehicleUtils.VehicleRenderer(1.0F);

        imageWidth = 370;
        imageHeight = 262;
    }

    @Override
    protected void init() {
        super.init();
        if (vehicle == null) return;

        selectedPaintColor = vehicle.getPaintColor();

        // Tab buttons
        int tabW = 50;
        int firstTabW = 56;
        int tabH = 16;
        int tabY = topPos + 5;
        int tabX = leftPos + 5;

        addRenderableWidget(new UiButton(tabX, tabY, firstTabW, tabH, 
                Component.translatable("workshop.tab.overview"), b -> switchTab(Tab.OVERVIEW), UiButton.Style.NORMAL));
        tabX += firstTabW + 2;

        addRenderableWidget(new UiButton(tabX, tabY, tabW, tabH, 
                Component.translatable("workshop.tab.service"), b -> switchTab(Tab.SERVICE), UiButton.Style.NORMAL));
        tabX += tabW + 2;

        addRenderableWidget(new UiButton(tabX, tabY, tabW + 5, tabH, 
                Component.translatable("workshop.tab.upgrades"), b -> switchTab(Tab.UPGRADE), UiButton.Style.NORMAL));
        tabX += tabW + 7;

        addRenderableWidget(new UiButton(tabX, tabY, tabW, tabH, 
                Component.translatable("workshop.tab.paint"), b -> switchTab(Tab.PAINT), UiButton.Style.NORMAL));
        tabX += tabW + 2;

        tabContainer = addRenderableWidget(new UiButton(tabX, tabY, tabW + 5, tabH, 
                Component.translatable("workshop.container.tab"), b -> switchTab(Tab.CONTAINER), UiButton.Style.NORMAL));

        // Service buttons
        initServiceButtons();
        initUpgradeButtons();
        initPaintButtons();
        initContainerButtons();
        initCartRemoveButtons();
        initBottomButtons();

        updateWidgetVisibility();
    }

    private void initServiceButtons() {
        int btnW = 96;
        int btnH = 16;
        int btnX = leftPos + 100;

        btnAddRepair = addRenderableWidget(new UiButton(btnX, topPos + 68, btnW, btnH, 
                Component.translatable("workshop.btn.add_to_cart"), b -> addToCart(new WorkshopCartItem(WorkshopCartItem.Type.SERVICE_REPAIR)), UiButton.Style.NORMAL));

        btnAddBattery = addRenderableWidget(new UiButton(btnX, topPos + 114, btnW, btnH, 
                Component.translatable("workshop.btn.add_to_cart"), b -> addToCart(new WorkshopCartItem(WorkshopCartItem.Type.SERVICE_BATTERY)), UiButton.Style.NORMAL));

        btnAddOil = addRenderableWidget(new UiButton(btnX, topPos + 160, btnW, btnH, 
                Component.translatable("workshop.btn.add_to_cart"), b -> addToCart(new WorkshopCartItem(WorkshopCartItem.Type.SERVICE_OIL)), UiButton.Style.NORMAL));

        // Sommer/Winter-Tausch
        // Wie bei den Upgrades oben rechts, darunter stehen zwei Textzeilen
        btnTireSeasonSwitch = addRenderableWidget(new UiButton(leftPos + 106, topPos + 184, 88, 13,
                Component.translatable("workshop.btn.add_to_cart"), b -> addToCart(new WorkshopCartItem(WorkshopCartItem.Type.TIRE_SEASON_SWITCH)), UiButton.Style.NORMAL));
    }

    private void initUpgradeButtons() {
        int btnW = 96;
        int btnH = 16;
        int btnX = leftPos + 100;
        int spacing = 46;

        int motorLevel = getCurrentMotorLevel();
        btnAddMotor = addRenderableWidget(new UiButton(leftPos + 106, topPos + 68 - 21, 88, 13, 
                Component.translatable("workshop.btn.add_to_cart"), b -> addToCart(new WorkshopCartItem(WorkshopCartItem.Type.UPGRADE_MOTOR, motorLevel + 1)), UiButton.Style.NORMAL));

        int tankLevel = getCurrentTankLevel();
        btnAddTank = addRenderableWidget(new UiButton(leftPos + 106, topPos + 68 + spacing - 21, 88, 13, 
                Component.translatable("workshop.btn.add_to_cart"), b -> addToCart(new WorkshopCartItem(WorkshopCartItem.Type.UPGRADE_TANK, tankLevel + 1)), UiButton.Style.NORMAL));

        int tireIdx = getCurrentTireIndex();
        btnAddTire = addRenderableWidget(new UiButton(leftPos + 106, topPos + 68 + spacing * 2 - 21, 88, 13, 
                Component.translatable("workshop.btn.add_to_cart"), b -> addToCart(new WorkshopCartItem(WorkshopCartItem.Type.UPGRADE_TIRE, tireIdx + 1)), UiButton.Style.NORMAL));

        int fenderLevel = getCurrentFenderLevel();
        btnAddFender = addRenderableWidget(new UiButton(leftPos + 106, topPos + 68 + spacing * 3 - 21, 88, 13, 
                Component.translatable("workshop.btn.add_to_cart"), b -> addToCart(new WorkshopCartItem(WorkshopCartItem.Type.UPGRADE_FENDER, fenderLevel + 1)), UiButton.Style.NORMAL));

    }

    private void initPaintButtons() {
        paintButtons.clear();
        int size = 30;
        int gap = 8;
        int startX = leftPos + 12;
        int startY = topPos + 60;

        for (int i = 0; i < 5; i++) {
            final int colorIdx = i;
            int col = i % 3;
            int row = i / 3;
            Button btn = addRenderableWidget(new UiButton(startX + col * (size + gap), startY + row * (size + gap), size, size, 
                    Component.literal(""), b -> { selectedPaintColor = colorIdx; updateWidgetVisibility(); }, UiButton.Style.NORMAL));
            paintButtons.add(btn);
        }

        btnAddPaint = addRenderableWidget(new UiButton(leftPos + 8, topPos + 178, 96, 16, 
                Component.translatable("workshop.btn.add_to_cart"), b -> {
                    if (selectedPaintColor >= 0 && selectedPaintColor != vehicle.getPaintColor()) {
                        // Remove existing paint item from cart
                        cart.removeIf(item -> item.getType() == WorkshopCartItem.Type.PAINT_CHANGE);
                        addToCart(new WorkshopCartItem(WorkshopCartItem.Type.PAINT_CHANGE, selectedPaintColor));
                    }
                }, UiButton.Style.NORMAL));
    }

    private void initContainerButtons() {
        int btnW = 96;
        int btnH = 16;
        int btnX = leftPos + 100;

        // Install buttons add to cart (checkout required)
        btnInstallItemContainer = addRenderableWidget(new UiButton(btnX, topPos + 80, btnW, btnH, 
                Component.translatable("workshop.btn.add_to_cart"), b -> addToCart(new WorkshopCartItem(WorkshopCartItem.Type.CONTAINER_ITEM)), UiButton.Style.NORMAL));

        // Remove buttons are direct operations (no cart needed)
        btnRemoveItemContainer = addRenderableWidget(new UiButton(btnX, topPos + 80, btnW, btnH, 
                Component.translatable("workshop.container.remove"), b -> sendContainerRemove(MessageContainerOperation.Operation.REMOVE_ITEM), UiButton.Style.NORMAL));

        btnInstallFluidContainer = addRenderableWidget(new UiButton(btnX, topPos + 150, btnW, btnH, 
                Component.translatable("workshop.btn.add_to_cart"), b -> addToCart(new WorkshopCartItem(WorkshopCartItem.Type.CONTAINER_FLUID)), UiButton.Style.NORMAL));

        btnRemoveFluidContainer = addRenderableWidget(new UiButton(btnX, topPos + 150, btnW, btnH, 
                Component.translatable("workshop.container.remove"), b -> sendContainerRemove(MessageContainerOperation.Operation.REMOVE_FLUID), UiButton.Style.NORMAL));
    }

    private void sendContainerRemove(MessageContainerOperation.Operation operation) {
        if (vehicle == null || minecraft == null) return;
        Main.SIMPLE_CHANNEL.sendToServer(new MessageContainerOperation(vehicle.getId(), operation));
    }

    private void initCartRemoveButtons() {
        cartRemoveButtons.forEach(this::removeWidget);
        cartRemoveButtons.clear();

        int btnW = 12;
        int btnH = 10;
        int cartX = leftPos + imageWidth - 160 + 135;
        int cartItemY = topPos + 40;

        int visibleCount = Math.min(cart.size() - cartScrollOffset, CART_VISIBLE_ITEMS);
        for (int i = 0; i < visibleCount; i++) {
            final int idx = i + cartScrollOffset;
            Button removeBtn = addRenderableWidget(new UiButton(cartX, cartItemY + i * 14, btnW, btnH, 
                    Component.literal("\u00D7"), b -> {
                        if (idx < cart.size()) {
                            cart.remove(idx);
                            rebuildCartButtons();
                            updateCheckoutButton();
                        }
                    }, UiButton.Style.NORMAL));
            cartRemoveButtons.add(removeBtn);
        }
    }

    private void rebuildCartButtons() {
        initCartRemoveButtons();
        updateWidgetVisibility();
    }

    private void initBottomButtons() {
        int btnW = 160;
        int btnH = 20;
        int centerX = leftPos + (imageWidth - 160) / 2 - 80;  // NOPMD

        btnCheckout = addRenderableWidget(new UiButton(leftPos + 10, topPos + imageHeight - 28, btnW, btnH, 
                Component.translatable("workshop.btn.checkout"), b -> { sendCheckout(); onClose(); }, UiButton.Style.NORMAL));

        addRenderableWidget(new UiButton(leftPos + 180, topPos + imageHeight - 28, btnW, btnH, 
                Component.translatable("workshop.btn.leave"), b -> onClose(), UiButton.Style.NORMAL));

        updateCheckoutButton();
    }

    private void updateCheckoutButton() {
        if (btnCheckout == null) return;
        double total = calculateCartTotal();
        if (cart.isEmpty()) {
            btnCheckout.active = false;
            btnCheckout.setMessage(Component.translatable("workshop.btn.checkout_empty"));
        } else {
            btnCheckout.active = true;
            btnCheckout.setMessage(Component.literal(tr("workshop.gui.checkout_total", total)));
        }
    }

    // === Tab Switching ===

    private void switchTab(Tab newTab) {
        currentTab = newTab;
        updateWidgetVisibility();
    }

    private void updateWidgetVisibility() {
        boolean isService = currentTab == Tab.SERVICE;
        boolean isUpgrade = currentTab == Tab.UPGRADE;
        boolean isPaint = currentTab == Tab.PAINT;
        boolean isContainer = currentTab == Tab.CONTAINER;
        boolean isTruck = isTruckVehicle();

        // Container tab only visible for trucks
        if (tabContainer != null) tabContainer.visible = isTruck;

        // Service buttons
        if (btnAddRepair != null) btnAddRepair.visible = isService && !isInCart(WorkshopCartItem.Type.SERVICE_REPAIR) && getDamagePercent() > 0;
        if (btnAddBattery != null) btnAddBattery.visible = isService && !isInCart(WorkshopCartItem.Type.SERVICE_BATTERY) && getBatteryPercent() < 100;
        if (btnAddOil != null) btnAddOil.visible = isService && !isInCart(WorkshopCartItem.Type.SERVICE_OIL);

        // Upgrade buttons
        if (btnAddMotor != null) btnAddMotor.visible = isUpgrade && getCurrentMotorLevel() < 3 && !isInCart(WorkshopCartItem.Type.UPGRADE_MOTOR);
        if (btnAddTank != null) btnAddTank.visible = isUpgrade && getCurrentTankLevel() < 3 && !isInCart(WorkshopCartItem.Type.UPGRADE_TANK);
        if (btnAddTire != null) btnAddTire.visible = isUpgrade && getCurrentTireIndex() < 2 && !isInCart(WorkshopCartItem.Type.UPGRADE_TIRE);
        boolean canHaveFender = !isTruckVehicle() && !isSportVehicle();
        if (btnAddFender != null) btnAddFender.visible = isUpgrade && canHaveFender && getCurrentFenderLevel() < 3 && !isInCart(WorkshopCartItem.Type.UPGRADE_FENDER);
        if (btnTireSeasonSwitch != null) btnTireSeasonSwitch.visible = isService && !isTruckVehicle() && isSeasonSwitchApplicable() && !isInCart(WorkshopCartItem.Type.TIRE_SEASON_SWITCH);

        // Paint buttons
        for (Button pb : paintButtons) pb.visible = isPaint;
        if (btnAddPaint != null) btnAddPaint.visible = isPaint
                && selectedPaintColor >= 0
                && selectedPaintColor != vehicle.getPaintColor()
                && !isInCart(WorkshopCartItem.Type.PAINT_CHANGE);

        // Container buttons - use direct inventory scan for reliable detection after install/remove
        boolean hasItemContainer = hasInstalledItemContainer();
        boolean hasFluidContainer = hasInstalledFluidContainer();
        boolean itemInCart = isInCart(WorkshopCartItem.Type.CONTAINER_ITEM);
        boolean fluidInCart = isInCart(WorkshopCartItem.Type.CONTAINER_FLUID);
        if (btnInstallItemContainer != null) btnInstallItemContainer.visible = isContainer && isTruck && !hasItemContainer && !hasFluidContainer && !itemInCart && !fluidInCart;
        if (btnRemoveItemContainer != null) btnRemoveItemContainer.visible = isContainer && isTruck && hasItemContainer;
        if (btnInstallFluidContainer != null) btnInstallFluidContainer.visible = isContainer && isTruck && !hasFluidContainer && !hasItemContainer && !fluidInCart && !itemInCart;
        if (btnRemoveFluidContainer != null) btnRemoveFluidContainer.visible = isContainer && isTruck && hasFluidContainer;

        // Cart remove buttons always visible
        for (Button rb : cartRemoveButtons) rb.visible = true;
    }

    private boolean isTruckVehicle() {
        if (vehicle == null) return false;
        PartBody body = vehicle.getPartByClass(PartBody.class);
        return body instanceof PartTruckChassis;
    }

    private boolean isSportVehicle() {
        if (vehicle == null) return false;
        PartBody body = vehicle.getPartByClass(PartBody.class);
        return body instanceof PartLuxusChassis;
    }

    private boolean isSeasonSwitchApplicable() {
        if (vehicle == null) return false;
        PartTireBase tire = vehicle.getPartByClass(PartTireBase.class);
        return tire != null && tire.getSeasonType() != TireSeasonType.ALL_SEASON;
    }

    private boolean isCurrentTireWinter() {
        if (vehicle == null) return false;
        PartTireBase tire = vehicle.getPartByClass(PartTireBase.class);
        return tire != null && tire.getSeasonType() == TireSeasonType.WINTER;
    }

    private boolean hasInstalledItemContainer() {
        if (vehicle == null) return false;
        Container partInv = vehicle.getInventoryComponent().getPartInventory();
        for (int i = 0; i < partInv.getContainerSize(); i++) {
            ItemStack stack = partInv.getItem(i);
            if (!stack.isEmpty() && stack.getItem() instanceof IVehiclePart partItem) {
                Part part = partItem.getPart(stack);
                if (part instanceof PartContainer) return true;
            }
        }
        return false;
    }

    private boolean hasInstalledFluidContainer() {
        if (vehicle == null) return false;
        Container partInv = vehicle.getInventoryComponent().getPartInventory();
        for (int i = 0; i < partInv.getContainerSize(); i++) {
            ItemStack stack = partInv.getItem(i);
            if (!stack.isEmpty() && stack.getItem() instanceof IVehiclePart partItem) {
                Part part = partItem.getPart(stack);
                if (part instanceof PartTankContainer) return true;
            }
        }
        return false;
    }

    // === Cart Management ===

    private void addToCart(WorkshopCartItem item) {
        // Don't add duplicates of same type
        if (isInCart(item.getType())) return;
        cart.add(item);
        rebuildCartButtons();
        updateCheckoutButton();
        updateWidgetVisibility();
    }

    private boolean isInCart(WorkshopCartItem.Type type) {
        return cart.stream().anyMatch(item -> item.getType() == type);
    }

    private double calculateCartTotal() {
        if (vehicle == null) return 0;
        double inspectionFee = cart.isEmpty() ? 0 : ModConfigHandler.COMMON.WORKSHOP_BASE_INSPECTION_FEE.get();
        double itemsTotal = 0;
        for (WorkshopCartItem item : cart) {
            itemsTotal += item.calculateCost(vehicle);
        }
        return inspectionFee + itemsTotal;
    }

    // === Actions ===

    private void sendCheckout() {
        if (checkoutSent || vehicle == null || minecraft == null || minecraft.player == null || cart.isEmpty()) return;
        checkoutSent = true;
        Main.SIMPLE_CHANNEL.sendToServer(new MessageWorkshopCheckout(
                minecraft.player.getUUID(),
                vehicle.getUUID(),
                new ArrayList<>(cart)
        ));
    }

    private void leaveWithoutPaying() {
        if (checkoutSent || vehicle == null || minecraft == null || minecraft.player == null) return;
        checkoutSent = true;
        // Send empty checkout = just unlock and leave
        Main.SIMPLE_CHANNEL.sendToServer(new MessageWorkshopCheckout(
                minecraft.player.getUUID(),
                vehicle.getUUID(),
                new ArrayList<>()
        ));
    }

    // === Tick-based updates ===

    @Override
    protected void containerTick() {
        super.containerTick();
        // Refresh container tab buttons after server processes install/remove
        if (currentTab == Tab.CONTAINER) {
            updateWidgetVisibility();
        }
    }

    // === ESC/Close behavior ===

    @Override
    public void onClose() {
        leaveWithoutPaying();
        super.onClose();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 264 || keyCode == 265) { // NOPMD
            return true;
        }

        if (keyCode == 256) { // ESC
            leaveWithoutPaying();
            super.onClose();
            return true;
        }
        if (this.minecraft != null && this.minecraft.options.keyInventory.matches(keyCode, scanCode)) {  // NOPMD
            return true; // Block inventory key while in workshop
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    // === Rendering ===

    @Override
    protected void renderBg(GuiGraphics g, float partialTicks, int mouseX, int mouseY) {
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

        int x = leftPos;
        int y = topPos;
        int w = imageWidth;
        int h = imageHeight;

        // Main frame
        drawFrame(g, x, y, w, h, COL_BG);

        // Tab bar background
        drawInsetPanel(g, x + 3, y + 3, w - 6, 18, 0xFF8B8B8B);

        // Left content panel
        int contentW = w - 165;
        drawInsetPanel(g, x + 3, y + 24, contentW, h - 56, COL_CARD_BG);

        // Right cart panel
        int cartX = x + contentW + 6;
        int cartW = w - contentW - 9;
        drawInsetPanel(g, cartX, y + 24, cartW, h - 56, COL_CART_BG);

        // Bottom bar
        drawInsetPanel(g, x + 3, y + h - 30, w - 6, 27, UiTheme.SURFACE);

        // Karten und Texte gehoeren in den Hintergrund: die Knoepfe liegen darueber
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        renderContent(g);
        g.pose().popPose();
    }

    private void drawFrame(GuiGraphics g, int x, int y, int w, int h, int bgColor) {
        g.fill(x, y, x + w, y + 1, COL_BLACK);
        g.fill(x, y + h - 1, x + w, y + h, COL_BLACK);
        g.fill(x, y, x + 1, y + h, COL_BLACK);
        g.fill(x + w - 1, y, x + w, y + h, COL_BLACK);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, COL_WHITE);
        g.fill(x + 1, y + 1, x + 2, y + h - 1, COL_WHITE);
        g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, COL_SHADOW);
        g.fill(x + w - 2, y + 1, x + w - 1, y + h - 1, COL_SHADOW);
        g.fill(x + 2, y + 2, x + w - 2, y + h - 2, bgColor);
    }

    private void drawInsetPanel(GuiGraphics g, int x, int y, int w, int h, int bgColor) {
        g.fill(x, y, x + w, y + 1, COL_SHADOW);
        g.fill(x, y, x + 1, y + h, COL_SHADOW);
        g.fill(x, y + h - 1, x + w, y + h, COL_WHITE);
        g.fill(x + w - 1, y, x + w, y + h, COL_WHITE);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, bgColor);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        // Karten und Texte stehen in renderBg, sonst wuerden sie die Knoepfe verdecken.
        // Die Farbfelder gehoeren dagegen auf ihre Knoepfe.
        if (vehicle != null && currentTab == Tab.PAINT) renderSwatches(g);
    }

    private void renderContent(GuiGraphics g) {
        if (vehicle == null || vehicle.isRemoved()) {
            g.drawString(font, tr("workshop.gui.no_vehicle"), 10, 30, COL_RED, false);
            return;
        }

        // Render tab content (left side)
        switch (currentTab) {
            case OVERVIEW -> renderOverviewTab(g);
            case SERVICE -> renderServiceTab(g);
            case UPGRADE -> renderUpgradeTab(g);
            case PAINT -> renderPaintTab(g);
            case CONTAINER -> renderContainerTab(g);
        }

        // Render cart (right side)
        renderCart(g);
    }

    // === Tab: Overview ===

    private void renderOverviewTab(GuiGraphics g) {
        int x = 8;
        int y = 28;

        // Vehicle name
        g.drawString(font, vehicle.getDisplayName().getString(), x, y, COL_TEXT, false);
        y += 14;

        // 3D vehicle preview
        vehicleRenderer.tick();
        if (vehicle != null) {
            vehicleRenderer.render(g, vehicle, 75, y + 35, 22);
        }
        y += 62;

        // Odometer
        long odo = vehicle.getOdometer();
        String odoFormatted = String.format("%,d", odo).replace(",", tr("workshop.gui.thousand_sep"));
        g.drawString(font, tr("workshop.gui.odometer", odoFormatted), x, y, COL_TEXT, false);
        y += 14;

        // Status bars
        g.drawString(font, tr("workshop.gui.condition_header"), x, y, COL_TEXT, false);
        y += 12;
        renderBar(g, x, y, tr("workshop.gui.damage"), 100 - getDamagePercent());
        y += 16;
        renderBar(g, x, y, tr("workshop.gui.battery_label"), getBatteryPercent());
        y += 18;

        // Current parts
        g.drawString(font, tr("workshop.gui.parts_header"), x, y, COL_TEXT, false);
        y += 12;

        g.drawString(font, tr("workshop.gui.part_motor", getMotorName()), x, y, COL_TEXT_LIGHT, false);
        y += 10;
        g.drawString(font, tr("workshop.gui.part_tank", getTankName()), x, y, COL_TEXT_LIGHT, false);
        y += 10;
        g.drawString(font, tr("workshop.gui.part_tire", getTireName()), x, y, COL_TEXT_LIGHT, false);
        y += 10;
        if (!isTruckVehicle() && !isSportVehicle()) {
            g.drawString(font, tr("workshop.gui.part_fender", getFenderName()), x, y, COL_TEXT_LIGHT, false);
            y += 10;
        }

        g.drawString(font, tr("workshop.gui.part_paint", getColorName(vehicle.getPaintColor())), x, y, COL_TEXT_LIGHT, false);
    }

    // === Tab: Service ===

    private void renderServiceTab(GuiGraphics g) {
        int x = 8;
        int y = 28;

        g.drawString(font, tr("workshop.gui.service_title"), x, y, COL_TEXT, false);
        y += 16;

        // Repair card
        drawServiceCard(g, x, y, tr("workshop.gui.service.repair"),
                tr("workshop.gui.service.repair_status", getDamagePercent()),
                getDamagePercent() > 0 ? getDamagePercent() * ModConfigHandler.COMMON.WORKSHOP_REPAIR_COST_PER_PERCENT.get() : 0,
                isInCart(WorkshopCartItem.Type.SERVICE_REPAIR));
        y += 46;

        // Battery card
        drawServiceCard(g, x, y, tr("workshop.gui.service.battery"),
                tr("workshop.gui.service.battery_status", getBatteryPercent()),
                getBatteryPercent() < 100 ? (100 - getBatteryPercent()) * ModConfigHandler.COMMON.WORKSHOP_BATTERY_COST_PER_PERCENT.get() : 0,
                isInCart(WorkshopCartItem.Type.SERVICE_BATTERY));
        y += 46;

        // Oil card
        drawServiceCard(g, x, y, tr("workshop.gui.service.oil"),
                tr("workshop.gui.service.oil_status", vehicle.getDamageComponent().getOilLevel()),
                ModConfigHandler.COMMON.WORKSHOP_OIL_CHANGE_COST.get(),
                isInCart(WorkshopCartItem.Type.SERVICE_OIL));
        y += 46;

        // Sommer/Winter-Tausch (nur für Nicht-LKW mit Sommer/Winterreifen)
        if (!isTruckVehicle() && isSeasonSwitchApplicable()) {
            boolean isWinter = isCurrentTireWinter();
            String currentLabel = isWinter ? tr("workshop.gui.tire.current_winter") : tr("workshop.gui.tire.current_summer");
            String nextLabel    = isWinter ? tr("workshop.gui.tire.switch_to_summer") : tr("workshop.gui.tire.switch_to_winter");
            double cost = ModConfigHandler.COMMON.WORKSHOP_TIRE_UPGRADE_COST.get();
            drawUpgradeCard(g, x, y, tr("workshop.gui.tire.season_switch"),
                    currentLabel, nextLabel, cost, false,
                    isInCart(WorkshopCartItem.Type.TIRE_SEASON_SWITCH));
        }
    }

    private void drawServiceCard(GuiGraphics g, int x, int y, String title, String subtitle, double cost, boolean inCart) {
        // Card background
        g.fill(x, y, x + 190, y + 40, UiTheme.LINE);
        g.fill(x + 1, y + 1, x + 189, y + 39, UiTheme.SURFACE);

        g.drawString(font, title, x + 4, y + 3, COL_TEXT, false);
        g.drawString(font, subtitle, x + 4, y + 14, COL_TEXT_LIGHT, false);

        if (inCart) {
            g.drawString(font, tr("workshop.gui.in_order"), x + 4, y + 26, COL_GREEN, false);
        } else {
            g.drawString(font, tr("workshop.gui.price_format", cost), x + 4, y + 26, COL_PRICE, false);
        }
    }

    // === Tab: Upgrades ===

    private void renderUpgradeTab(GuiGraphics g) {
        int x = 8;
        int y = 28;
        int spacing = 46;

        g.drawString(font, tr("workshop.gui.upgrade_title"), x, y, COL_TEXT, false);
        y += 16;

        // Motor
        int motorLevel = getCurrentMotorLevel();
        drawUpgradeCard(g, x, y, tr("workshop.gui.upgrade.motor"),
                tr("workshop.gui.upgrade.current", getMotorName(), motorLevel),
                motorLevel < 3 ? tr("workshop.gui.upgrade.next", getMotorNameByLevel(motorLevel + 1), motorLevel + 1) : null,
                motorLevel < 3 ? getMotorUpgradeCost(motorLevel) : -1,
                motorLevel >= 3,
                isInCart(WorkshopCartItem.Type.UPGRADE_MOTOR));
        y += spacing;

        // Tank
        int tankLevel = getCurrentTankLevel();
        drawUpgradeCard(g, x, y, tr("workshop.gui.upgrade.tank"),
                tr("workshop.gui.upgrade.current", getTankName(), tankLevel),
                tankLevel < 3 ? tr("workshop.gui.upgrade.next", getTankNameByLevel(tankLevel + 1), tankLevel + 1) : null,
                tankLevel < 3 ? getTankUpgradeCost(tankLevel) : -1,
                tankLevel >= 3,
                isInCart(WorkshopCartItem.Type.UPGRADE_TANK));
        y += spacing;

        // Tire
        int tireIdx = getCurrentTireIndex();
        drawUpgradeCard(g, x, y, tr("workshop.gui.upgrade.tire"),
                tr("workshop.gui.upgrade.current", getTireName(), tireIdx + 1),
                tireIdx < 2 ? tr("workshop.gui.upgrade.next", getTireNameByIndex(tireIdx + 1), tireIdx + 2) : null,
                tireIdx < 2 ? ModConfigHandler.COMMON.WORKSHOP_TIRE_UPGRADE_COST.get() : -1,
                tireIdx >= 2,
                isInCart(WorkshopCartItem.Type.UPGRADE_TIRE));
        y += spacing;

        // Fender (not available for trucks and sports cars)
        if (!isTruckVehicle() && !isSportVehicle()) {
            int fenderLevel = getCurrentFenderLevel();
            drawUpgradeCard(g, x, y, tr("workshop.gui.upgrade.fender"),
                    tr("workshop.gui.upgrade.current", getFenderName(), fenderLevel),
                    fenderLevel < 3 ? tr("workshop.gui.upgrade.next", getFenderNameByLevel(fenderLevel + 1), fenderLevel + 1) : null,
                    fenderLevel < 3 ? getFenderUpgradeCost(fenderLevel) : -1,
                    fenderLevel >= 3,
                    isInCart(WorkshopCartItem.Type.UPGRADE_FENDER));
            y += spacing;  // NOPMD
        }

    }

    /** Titel mit Preis (oben rechts liegt der Knopf), darunter Ist- und Zielzustand. */
    private void drawUpgradeCard(GuiGraphics g, int x, int y, String title, String current, String next, double cost, boolean isMax, boolean inCart) {
        g.fill(x, y, x + 190, y + 42, UiTheme.LINE);
        g.fill(x + 1, y + 1, x + 189, y + 41, UiTheme.SURFACE);

        if (isMax) {
            g.drawString(font, title + "  " + tr("workshop.gui.upgrade.max"), x + 4, y + 3, COL_GREEN, false);
            g.drawString(font, current, x + 4, y + 14, COL_TEXT_LIGHT, false);
        } else {
            g.drawString(font, title, x + 4, y + 3, COL_TEXT, false);
            String price = inCart ? tr("workshop.gui.in_order") : tr("workshop.gui.price_format_short", cost);
            g.drawString(font, price, x + 8 + font.width(title), y + 3, inCart ? COL_GREEN : COL_PRICE, false);
            g.drawString(font, current, x + 4, y + 17, COL_TEXT_LIGHT, false);
            if (next != null) {
                g.drawString(font, next, x + 4, y + 28, COL_TEXT_LIGHT, false);
            }
        }
    }

    // === Tab: Paint ===

    private void renderSwatches(GuiGraphics g) {
        int[] colorHex = {0xFFFFFF, 0x000000, 0xFF0000, 0x0000FF, 0xFFFF00};
        int size = 30;
        int gap = 8;
        for (int i = 0; i < 5 && i < paintButtons.size(); i++) {
            int bx = 12 + i % 3 * (size + gap);
            int by = 60 + i / 3 * (size + gap);
            g.fill(bx + 1, by + 1, bx + size - 1, by + size - 1, 0xFF000000 | colorHex[i]);
            if (selectedPaintColor == i) {
                g.fill(bx - 2, by - 2, bx + size + 2, by, COL_WHITE);
                g.fill(bx - 2, by + size, bx + size + 2, by + size + 2, COL_WHITE);
                g.fill(bx - 2, by, bx, by + size, COL_WHITE);
                g.fill(bx + size, by, bx + size + 2, by + size, COL_WHITE);
            }
        }
    }

    private void renderPaintTab(GuiGraphics g) {
        int x = 8;
        int y = 28;

        g.drawString(font, tr("workshop.gui.paint_title"), x, y, COL_TEXT, false);
        y += 14;

        int currentColor = vehicle.getPaintColor();
        g.drawString(font, tr("workshop.gui.paint.current", getColorName(currentColor)), x, y, COL_TEXT_LIGHT, false);
        y += 18;

        int size = 30;
        int gap = 8;
        int startY = y;

        // Cost info below swatches
        int infoY = startY + 2 * (size + gap) + 5;
        if (selectedPaintColor >= 0 && selectedPaintColor < COLOR_KEYS.length) {
            g.drawString(font, tr("workshop.gui.paint.selection", getColorName(selectedPaintColor)), x, infoY, COL_TEXT, false);
            if (selectedPaintColor == vehicle.getPaintColor()) {
                g.drawString(font, tr("workshop.gui.paint.same_color"), x, infoY + 12, COL_TEXT_LIGHT, false);
            } else {
                g.drawString(font, tr("workshop.gui.paint.cost", ModConfigHandler.COMMON.WORKSHOP_PAINT_CHANGE_COST.get()), x, infoY + 12, COL_PRICE, false);
                if (isInCart(WorkshopCartItem.Type.PAINT_CHANGE)) {
                    g.drawString(font, tr("workshop.gui.in_order"), x, infoY + 24, COL_GREEN, false);
                }
            }
        }
    }

    // === Tab: Container ===

    private void renderContainerTab(GuiGraphics g) {
        int x = 8;
        int y = 28;

        g.drawString(font, tr("workshop.container.tab"), x, y, COL_TEXT, false);
        y += 16;

        if (!isTruckVehicle()) {
            g.drawString(font, tr("workshop.container.truck_only"), x, y, COL_RED, false);
            return;
        }

        boolean hasItemContainer = hasInstalledItemContainer();
        boolean hasFluidContainer = hasInstalledFluidContainer();
        boolean hadItem = vehicle.hasHadItemContainer();
        boolean hadFluid = vehicle.hasHadFluidContainer();

        boolean itemInCart = isInCart(WorkshopCartItem.Type.CONTAINER_ITEM);
        boolean fluidInCart = isInCart(WorkshopCartItem.Type.CONTAINER_FLUID);

        // Item Container card
        drawContainerCard(g, x, y,
                tr("workshop.container.item_container"),
                tr("workshop.container.item_slots", "12"),
                hasItemContainer, hadItem, itemInCart);
        y += 70;

        // Fluid Container card
        drawContainerCard(g, x, y,
                tr("workshop.container.fluid_container"),
                tr("workshop.container.fluid_capacity", "100"),
                hasFluidContainer, hadFluid, fluidInCart);
    }

    private void drawContainerCard(GuiGraphics g, int x, int y, String title, String info, boolean installed, boolean hadBefore, boolean inCart) {
        g.fill(x, y, x + 190, y + 60, UiTheme.LINE);
        g.fill(x + 1, y + 1, x + 189, y + 59, UiTheme.SURFACE);

        g.drawString(font, title, x + 4, y + 3, COL_TEXT, false);
        g.drawString(font, info, x + 4, y + 14, COL_TEXT_LIGHT, false);

        if (installed) {
            g.drawString(font, tr("workshop.container.status_installed"), x + 4, y + 26, COL_GREEN, false);
        } else if (inCart) {
            g.drawString(font, tr("workshop.gui.in_order"), x + 4, y + 26, COL_GREEN, false);
        } else {
            g.drawString(font, tr("workshop.container.status_not_installed"), x + 4, y + 26, COL_TEXT_LIGHT, false);
            if (hadBefore) {
                double cost = ModConfigHandler.VEHICLE_SERVER.containerReinstallationCost.get();
                g.drawString(font, tr("workshop.gui.price_format_short", cost), x + 4, y + 38, COL_PRICE, false);
            } else {
                g.drawString(font, tr("workshop.container.cost_free"), x + 4, y + 38, COL_PRICE, false);
            }
        }
    }

    // === Cart Panel ===

    private void renderCart(GuiGraphics g) {
        int cartX = imageWidth - 157;
        int y = 27;

        g.drawString(font, tr("workshop.gui.cart_title"), cartX, y, COL_TEXT, false);
        y += 13;

        if (cart.isEmpty()) {
            g.drawString(font, tr("workshop.gui.cart.empty"), cartX, y, COL_TEXT_LIGHT, false);
        } else {
            // Cart items
            int visibleCount = Math.min(cart.size() - cartScrollOffset, CART_VISIBLE_ITEMS);
            for (int i = 0; i < visibleCount; i++) {
                WorkshopCartItem item = cart.get(i + cartScrollOffset);
                String name = getCartItemDisplayName(item);
                double cost = item.calculateCost(vehicle);
                g.drawString(font, name, cartX, y, COL_TEXT, false);
                g.drawString(font, tr("workshop.gui.price_format_short", cost), cartX + 100, y, COL_PRICE, false);
                y += 14;
            }

            if (cart.size() > CART_VISIBLE_ITEMS) {
                g.drawString(font, "...", cartX, y, COL_TEXT_LIGHT, false);
                y += 10;  // NOPMD
            }
        }

        // Separator and totals
        y = imageHeight - 95;
        g.fill(cartX, y, cartX + 148, y + 1, COL_SHADOW);
        y += 4;

        if (!cart.isEmpty()) {
            double inspectionFee = ModConfigHandler.COMMON.WORKSHOP_BASE_INSPECTION_FEE.get();
            double itemsTotal = 0;
            for (WorkshopCartItem item : cart) {
                itemsTotal += item.calculateCost(vehicle);
            }
            double total = inspectionFee + itemsTotal;

            g.drawString(font, tr("workshop.gui.cart.inspection"), cartX, y, COL_TEXT_LIGHT, false);
            drawValue(g, tr("workshop.gui.price_format", inspectionFee), cartX, y, COL_TEXT_LIGHT);
            y += 11;

            g.drawString(font, tr("workshop.gui.cart.services"), cartX, y, COL_TEXT_LIGHT, false);
            drawValue(g, tr("workshop.gui.price_format", itemsTotal), cartX, y, COL_TEXT_LIGHT);
            y += 13;

            // Total line
            g.fill(cartX, y - 2, cartX + 148, y - 1, COL_TEXT);
            g.drawString(font, tr("workshop.gui.cart.total"), cartX, y, COL_TEXT, false);
            drawValue(g, tr("workshop.gui.price_format", total), cartX, y, COL_TEXT);
            y += 16;

            // Balance info
            if (minecraft != null && minecraft.player != null) {
                double balance = de.rolandsw.schedulemc.economy.network.ClientBankDataCache.currentBalance(minecraft.player.getUUID());
                double afterPayment = balance - total;

                g.drawString(font, tr("workshop.gui.cart.balance"), cartX, y, COL_TEXT_LIGHT, false);
                drawValue(g, tr("workshop.gui.price_format", balance), cartX, y, COL_TEXT_LIGHT);
                y += 11;

                g.drawString(font, tr("workshop.gui.cart.after"), cartX, y, COL_TEXT_LIGHT, false);
                int balColor = afterPayment >= 0 ? COL_GREEN : COL_RED;
                drawValue(g, tr("workshop.gui.price_format", afterPayment), cartX, y, balColor);
            }
        }
    }

    private String getCartItemDisplayName(WorkshopCartItem item) {
        return switch (item.getType()) {
            case SERVICE_REPAIR -> tr("workshop.gui.cart.item.repair");
            case SERVICE_BATTERY -> tr("workshop.gui.cart.item.battery");
            case SERVICE_OIL -> tr("workshop.gui.cart.item.oil");
            case UPGRADE_MOTOR -> tr("workshop.gui.cart.item.motor", item.getValue());
            case UPGRADE_TANK -> tr("workshop.gui.cart.item.tank", item.getValue());
            case UPGRADE_TIRE -> tr("workshop.gui.cart.item.tire", item.getValue() + 1);
            case UPGRADE_FENDER -> tr("workshop.gui.cart.item.fender", item.getValue());
            case PAINT_CHANGE -> tr("workshop.gui.cart.item.paint");
            case CONTAINER_ITEM -> tr("workshop.cart.container_item");
            case CONTAINER_FLUID -> tr("workshop.cart.container_fluid");
            case TIRE_SEASON_SWITCH -> tr("workshop.cart.tire_season_switch");
        };
    }

    // === Helper rendering ===

    private void renderBar(GuiGraphics g, int x, int y, String label, float percent) {
        float clampedPercent = Math.max(0, Math.min(100, percent));
        g.drawString(font, label + ":", x, y, COL_TEXT, false);

        int barX = x;
        int barY = y + 10;
        int barW = 130;
        int barH = 5;

        g.fill(barX, barY, barX + barW, barY + barH, COL_BAR_BG);
        int fillW = (int) (barW * (clampedPercent / 100f));
        int barColor = clampedPercent > 75 ? COL_BAR_GOOD : clampedPercent > 40 ? COL_BAR_MED : COL_BAR_BAD;
        g.fill(barX, barY, barX + fillW, barY + barH, barColor);

        g.drawString(font, tr("workshop.gui.percent_format", clampedPercent), barX + barW + 4, y, COL_TEXT_LIGHT, false);
    }

    // === Vehicle Data Helpers ===

    public float getBatteryPercent() {
        if (vehicle == null) return 0;
        return MathUtils.round(vehicle.getBatteryComponent().getBatteryPercentage() * 100F, 1);
    }

    public float getDamagePercent() {
        if (vehicle == null) return 0;
        return MathUtils.round(Math.min(vehicle.getDamageComponent().getDamage(), 100), 1);
    }

    private int getCurrentMotorLevel() {
        if (vehicle == null) return 1;
        Container partInv = vehicle.getInventoryComponent().getPartInventory();
        for (int i = 0; i < partInv.getContainerSize(); i++) {
            ItemStack stack = partInv.getItem(i);
            if (!stack.isEmpty() && stack.getItem() instanceof IVehiclePart partItem) {
                Part part = partItem.getPart(stack);
                if (part instanceof PartEngine) {
                    if (part == PartRegistry.PERFORMANCE_2_MOTOR) return 3;
                    if (part == PartRegistry.PERFORMANCE_MOTOR) return 2;
                    return 1;
                }
            }
        }
        return 1;
    }

    private int getCurrentTankLevel() {
        if (vehicle == null) return 1;
        Container partInv = vehicle.getInventoryComponent().getPartInventory();
        for (int i = 0; i < partInv.getContainerSize(); i++) {
            ItemStack stack = partInv.getItem(i);
            if (!stack.isEmpty() && stack.getItem() instanceof IVehiclePart partItem) {
                Part part = partItem.getPart(stack);
                if (part instanceof PartTank) {
                    if (part == PartRegistry.TANK_50L) return 3;
                    if (part == PartRegistry.TANK_30L) return 2;
                    return 1;
                }
            }
        }
        return 1;
    }

    private int getCurrentTireIndex() {
        if (vehicle == null) return 0;
        Container partInv = vehicle.getInventoryComponent().getPartInventory();
        PartBody body = vehicle.getPartByClass(PartBody.class);
        boolean isTruck = body != null && (body.getTranslationKey().contains("transporter")
                || body.getTranslationKey().contains("delivery"));
        for (int i = 0; i < partInv.getContainerSize(); i++) {
            ItemStack stack = partInv.getItem(i);
            if (!stack.isEmpty() && stack.getItem() instanceof IVehiclePart partItem) {
                Part part = partItem.getPart(stack);
                if (part instanceof PartTireBase) {
                    if (isTruck) {
                        if (part == PartRegistry.HEAVY_DUTY_TIRE) return 2;
                        if (part == PartRegistry.ALLTERRAIN_TIRE) return 1;
                        return 0;
                    } else {
                        if (part == PartRegistry.PREMIUM_TIRE) return 2;
                        if (part == PartRegistry.SPORT_TIRE) return 1;
                        return 0;
                    }
                }
            }
        }
        return 0;
    }

    private int getCurrentFenderLevel() {
        if (vehicle == null) return 0;
        Container partInv = vehicle.getInventoryComponent().getPartInventory();
        for (int i = 0; i < partInv.getContainerSize(); i++) {
            ItemStack stack = partInv.getItem(i);
            if (!stack.isEmpty() && stack.getItem() instanceof IVehiclePart partItem) {
                Part part = partItem.getPart(stack);
                if (part instanceof PartBumper) { // PartChromeBumper and PartSportBumper extend PartBumper
                    if (part == PartRegistry.FENDER_SPORT) return 3;
                    if (part == PartRegistry.FENDER_CHROME) return 2;
                    return 1;
                }
            }
        }
        return 0; // No fender installed
    }

    // === Name Helpers ===

    private String getMotorName() {
        return getMotorNameByLevel(getCurrentMotorLevel());
    }

    private String getMotorNameByLevel(int level) {
        return switch (level) {
            case 1 -> tr("workshop.gui.motor.normal");
            case 2 -> tr("workshop.gui.motor.performance");
            case 3 -> tr("workshop.gui.motor.performance2");
            default -> "?";
        };
    }

    private String getTankName() {
        return getTankNameByLevel(getCurrentTankLevel());
    }

    private String getTankNameByLevel(int level) {
        int milliBuckets = switch (level) {
            case 1 -> ModConfigHandler.VEHICLE_SERVER.tankSmallMaxFuel.get();
            case 2 -> ModConfigHandler.VEHICLE_SERVER.tankMediumMaxFuel.get();
            case 3 -> ModConfigHandler.VEHICLE_SERVER.tankLargeMaxFuel.get();
            default -> 0;
        };
        if (milliBuckets <= 0) return "?";
        double litres = milliBuckets / 1000.0;
        return (litres == Math.rint(litres) ? String.valueOf((int) litres) : String.valueOf(litres)) + " L";
    }

    private String getTireName() {
        return getTireNameByIndex(getCurrentTireIndex());
    }

    private String getTireNameByIndex(int index) {
        PartBody body = vehicle != null ? vehicle.getPartByClass(PartBody.class) : null;
        boolean isTruck = body != null && (body.getTranslationKey().contains("transporter")
                || body.getTranslationKey().contains("delivery"));
        if (isTruck) {
            return switch (index) {
                case 0 -> tr("workshop.gui.tire.offroad");
                case 1 -> tr("workshop.gui.tire.allterrain");
                case 2 -> tr("workshop.gui.tire.heavyduty");
                default -> "?";
            };
        } else {
            return switch (index) {
                case 0 -> tr("workshop.gui.tire.standard");
                case 1 -> tr("workshop.gui.tire.sport");
                case 2 -> tr("workshop.gui.tire.premium");
                default -> "?";
            };
        }
    }

    private String getFenderName() {
        return getFenderNameByLevel(getCurrentFenderLevel());
    }

    private String getFenderNameByLevel(int level) {
        return switch (level) {
            case 0 -> tr("workshop.gui.fender.none");
            case 1 -> tr("workshop.gui.fender.basic");
            case 2 -> tr("workshop.gui.fender.chrome");
            case 3 -> tr("workshop.gui.fender.sport");
            default -> "?";
        };
    }

    // === Cost Helpers ===

    private double getMotorUpgradeCost(int currentLevel) {
        return currentLevel == 1 ? ModConfigHandler.COMMON.WORKSHOP_MOTOR_UPGRADE_COST_LVL2.get()
                : ModConfigHandler.COMMON.WORKSHOP_MOTOR_UPGRADE_COST_LVL3.get();
    }

    private double getTankUpgradeCost(int currentLevel) {
        return currentLevel == 1 ? ModConfigHandler.COMMON.WORKSHOP_TANK_UPGRADE_COST_LVL2.get()
                : ModConfigHandler.COMMON.WORKSHOP_TANK_UPGRADE_COST_LVL3.get();
    }

    private double getFenderUpgradeCost(int currentLevel) {
        return switch (currentLevel) {
            case 0 -> 0.0; // Basic fender is free for vehicles without one
            case 1 -> ModConfigHandler.COMMON.WORKSHOP_FENDER_UPGRADE_COST_LVL2.get();
            default -> ModConfigHandler.COMMON.WORKSHOP_FENDER_UPGRADE_COST_LVL3.get();
        };
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        // Scroll cart
        int cartScreenX = leftPos + imageWidth - 160;
        if (mouseX >= cartScreenX) {
            if (delta > 0 && cartScrollOffset > 0) {
                cartScrollOffset--;
                rebuildCartButtons();
            } else if (delta < 0 && cartScrollOffset < cart.size() - CART_VISIBLE_ITEMS) {
                cartScrollOffset++;
                rebuildCartButtons();
            }
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }
}
