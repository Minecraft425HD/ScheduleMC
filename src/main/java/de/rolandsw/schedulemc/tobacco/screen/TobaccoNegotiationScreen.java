package de.rolandsw.schedulemc.tobacco.screen;

import de.rolandsw.schedulemc.client.gui.theme.UiButton;
import de.rolandsw.schedulemc.npc.client.screen.NpcGui;
import de.rolandsw.schedulemc.npc.data.NPCPersonality;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.npc.personality.NPCPersonalityTrait;
import de.rolandsw.schedulemc.production.core.DrugType;
import de.rolandsw.schedulemc.production.items.PackagedDrugItem;
import de.rolandsw.schedulemc.tobacco.TobaccoQuality;
import de.rolandsw.schedulemc.tobacco.TobaccoType;
import de.rolandsw.schedulemc.tobacco.business.*;
import de.rolandsw.schedulemc.tobacco.menu.TobaccoNegotiationMenu;
import de.rolandsw.schedulemc.tobacco.network.ModNetworking;
import de.rolandsw.schedulemc.tobacco.network.NegotiationPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * Negotiation window: goods on the left, the buyer on the right, price slider below.
 */
public class TobaccoNegotiationScreen extends AbstractContainerScreen<TobaccoNegotiationMenu> {

    // ═══════════════════════════════════════════════════════════
    // LAYOUT CONSTANTS
    // ═══════════════════════════════════════════════════════════

    private static final int GUI_WIDTH = 340;
    private static final int GUI_HEIGHT = 236;

    // Panels below the header
    private static final int PANEL_Y = NpcGui.HEADER_H + 4;
    private static final int PANEL_H = 94;
    private static final int INFO_X = 74;

    // Price slider
    private static final int ITEM_Y = 137;
    private static final int BAR_X = 10;
    private static final int BAR_Y = 160;
    private static final int BAR_WIDTH = GUI_WIDTH - 2 * BAR_X;
    private static final int BAR_HEIGHT = 10;

    private static final int RESPONSE_Y = 198;

    private static final int COLOR_GREEN = NpcGui.GREEN;
    private static final int COLOR_YELLOW = NpcGui.AMBER;
    private static final int COLOR_RED = NpcGui.RED;
    private static final int COLOR_SLIDER_BG = 0xFF101113;

    // ═══════════════════════════════════════════════════════════
    // STATE
    // ═══════════════════════════════════════════════════════════

    private int selectedSlot = -1;
    private double currentPrice = 0.0;
    private double fairPrice = 0.0;
    private double npcTargetPrice = 0.0;
    private double minPrice = 0.0;
    private double maxPrice = 0.0;

    // Score-Daten (vom Server synchronisiert)
    private NegotiationScoreCalculator scoreData;
    private NegotiationState negotiationState;

    // NPC-Daten
    private NPCPersonality personality;
    private NPCPersonalityTrait trait;
    private int addictionLevel = 0;
    private int walletBalance = 0;
    private int relationLevel = 0;

    // Buttons
    private Button offerButton;
    // Slider state - ersetzt Buttons
    private boolean isDraggingSlider = false;

    // Response
    private String npcResponse = "";
    private boolean hasCooldown = false;

    // Server-synchronisierte Werte für Stimmung und Runde
    private float serverMood = 100.0f;
    private int serverRound = 0;
    private int serverMaxRounds = 6;

    // ═══════════════════════════════════════════════════════════
    // CONSTRUCTOR
    // ═══════════════════════════════════════════════════════════

    public TobaccoNegotiationScreen(TobaccoNegotiationMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = GUI_WIDTH;
        this.imageHeight = GUI_HEIGHT;
        this.inventoryLabelY = this.imageHeight + 10; // Verstecke Standard-Label
        this.titleLabelY = -100; // Verstecke Standard-Titel
    }

    // ═══════════════════════════════════════════════════════════
    // INITIALIZATION
    // ═══════════════════════════════════════════════════════════

    @Override
    protected void init() {
        super.init();

        offerButton = addRenderableWidget(new UiButton(leftPos + GUI_WIDTH - 96, topPos + GUI_HEIGHT - 22, 90, 18,
            Component.translatable("gui.negotiation.button.offer"), btn -> makeOffer(), UiButton.Style.PRIMARY));
        addRenderableWidget(new UiButton(leftPos + GUI_WIDTH - 164, topPos + GUI_HEIGHT - 22, 62, 18,
            Component.translatable("gui.common.close"), btn -> onClose(), UiButton.Style.NORMAL));
        offerButton.active = false;

        // Lade initiale NPC-Daten
        loadNPCData();

        // Check Cooldown
        scoreData = menu.getScore();
        if (scoreData != null) {
            addictionLevel = scoreData.getAddictionLevel();
            relationLevel = scoreData.getNpcRelationLevel();
        }
        hasCooldown = menu.hasCooldown();
        updateButtonStates();
    }

    // ═══════════════════════════════════════════════════════════
    // DATA LOADING
    // ═══════════════════════════════════════════════════════════

    private void loadNPCData() {
        CustomNPCEntity npc = menu.getNpc();
        if (npc == null || minecraft == null || minecraft.player == null) return;

        // Lade Persönlichkeit
        String personalityStr = npc.getNpcData().getCustomData().getString("personality");
        if (!personalityStr.isEmpty()) {
            try {
                personality = NPCPersonality.valueOf(personalityStr);
            } catch (IllegalArgumentException e) {
                personality = NPCPersonality.BALANCED;
            }
        } else {
            personality = NPCPersonality.BALANCED;
        }

        // Lade Trait
        String traitStr = npc.getNpcData().getCustomData().getString("personalityTrait");
        if (!traitStr.isEmpty()) {
            try {
                trait = NPCPersonalityTrait.valueOf(traitStr);
            } catch (IllegalArgumentException e) {
                trait = NPCPersonalityTrait.NEUTRAL;
            }
        } else {
            trait = NPCPersonalityTrait.NEUTRAL;
        }

        // Wallet
        walletBalance = npc.getNpcData().getWallet();

        // Initialisiere Verhandlungs-State
        negotiationState = new NegotiationState(personality, trait);
    }

    /**
     * Wird vom Server aufgerufen um Verhandlungs-State zu synchronisieren
     */
    public void updateNegotiationState(NegotiationState state) {
        this.negotiationState = state;
        this.npcResponse = de.rolandsw.schedulemc.tobacco.business.NegotiationEngine.decodeMessage(state.getLastNPCResponse());
    }

    /**
     * Wird vom PurchaseDecisionSyncPacket aufgerufen, um die Kaufbereitschaft anzuzeigen
     * (Kompatibilität mit altem Packet-System)
     */
    public void updatePurchaseDecision(int score, boolean willing, int amount, int wallet) {
        // Aktualisiere lokale Werte basierend auf dem alten Packet-Format
        this.walletBalance = wallet;
        // Score wird im neuen System über updateScoreData gesetzt
    }

    /**
     * Setzt den Cooldown-Status
     */
    public void setCooldown(boolean cooldown) {
        this.hasCooldown = cooldown;
        updateButtonStates();
    }

    // ═══════════════════════════════════════════════════════════
    // SLOT SELECTION
    // ═══════════════════════════════════════════════════════════

    @Override
    protected void slotClicked(@NotNull Slot slot, int slotId, int mouseButton, @NotNull net.minecraft.world.inventory.ClickType type) {
        // Nur Linksklick für Auswahl
        if (mouseButton != 0) return;
        if (slotId < 0 || slotId >= TobaccoNegotiationMenu.HOTBAR_SLOT_COUNT) return;

        // Prüfe ob Slot gültiges Item enthält
        if (menu.isSlotValid(slotId)) {
            selectedSlot = slotId;
            menu.selectSlot(slotId);
            calculatePrices();
            updateButtonStates();
        }
    }

    private void calculatePrices() {
        if (selectedSlot < 0) return;

        ItemStack stack = menu.getSelectedItem();
        if (stack.isEmpty() || !(stack.getItem() instanceof PackagedDrugItem)) return;

        CustomNPCEntity npc = menu.getNpc();
        if (npc == null) return;

        // Get DrugType to handle different types correctly
        DrugType drugType = PackagedDrugItem.getDrugType(stack);
        int weight = PackagedDrugItem.getWeight(stack);

        // Get NPC metrics
        NPCBusinessMetrics metrics = new NPCBusinessMetrics(npc);
        int reputation = metrics.getReputation(minecraft.player.getStringUUID());
        int satisfaction = metrics.getSatisfaction();
        DemandLevel demand = metrics.getDemand();

        // Calculate prices based on DrugType
        if (drugType == DrugType.TOBACCO) {
            // Tobacco-specific price calculation
            String variantStr = PackagedDrugItem.getVariant(stack);
            TobaccoType type = TobaccoType.VIRGINIA;
            if (variantStr != null) {
                try {
                    String[] vParts = variantStr.split("\\.");
                    if (vParts.length >= 2) type = TobaccoType.valueOf(vParts[1]);
                } catch (IllegalArgumentException ex) {
                    type = TobaccoType.VIRGINIA;
                }
            }

            String qualityStr = PackagedDrugItem.getQuality(stack);
            TobaccoQuality quality = TobaccoQuality.GOOD;
            if (qualityStr != null) {
                try {
                    String[] qParts = qualityStr.split("\\.");
                    if (qParts.length >= 2) quality = TobaccoQuality.valueOf(qParts[1]);
                } catch (IllegalArgumentException ex) {
                    quality = TobaccoQuality.GOOD;
                }
            }

            fairPrice = PriceCalculator.calculateFairPrice(type, quality, weight, demand, reputation, satisfaction);
            npcTargetPrice = PriceCalculator.calculateIdealPrice(fairPrice);
        } else {
            // Generic price calculation for other drugs (Cannabis, etc.)
            double basePrice = PackagedDrugItem.calculatePrice(stack);

            // Apply NPC modifiers
            double demandMultiplier = demand.getPriceMultiplier();
            double reputationMultiplier = 0.85 + (reputation / 100.0 * 0.35);
            double satisfactionMultiplier = 0.80 + (satisfaction / 100.0 * 0.30);

            fairPrice = basePrice * demandMultiplier * reputationMultiplier * satisfactionMultiplier;
            npcTargetPrice = fairPrice * 0.85;
        }

        // Dynamische Preisspanne: 0 bis 200% des fairen Preises
        minPrice = 0.0;
        maxPrice = fairPrice * 2.0;

        // Setze initialen Preis auf Fair Price
        currentPrice = fairPrice;
    }

    // ═══════════════════════════════════════════════════════════
    // PRICE ADJUSTMENT
    // ═══════════════════════════════════════════════════════════

    private void adjustPrice(double delta) {
        currentPrice = Math.max(minPrice, Math.min(maxPrice, currentPrice + delta));
    }

    /** Lehnt der Server ein Angebot ab, kommt keine Antwort: dann das Angebot wieder freigeben. */
    private int responseTimeout;

    @Override
    protected void containerTick() {
        super.containerTick();
        if (responseTimeout > 0 && --responseTimeout == 0) {
            npcResponse = "";
            updateButtonStates();
        }
    }

    private void updateButtonStates() {
        boolean canOffer = selectedSlot >= 0 && !hasCooldown && currentPrice > 0;
        offerButton.active = canOffer;
    }

    // ═══════════════════════════════════════════════════════════
    // OFFER SUBMISSION
    // ═══════════════════════════════════════════════════════════

    private void makeOffer() {
        if (selectedSlot < 0 || hasCooldown) return;

        ItemStack stack = menu.getSelectedItem();
        if (stack.isEmpty()) return;

        int weight = PackagedDrugItem.getWeight(stack);

        // Sende Angebot an Server
        ModNetworking.sendToServer(new NegotiationPacket(
            menu.getNpcEntityId(),
            selectedSlot,
            currentPrice,
            weight
        ));

        // GUI bleibt offen - wird vom Server-Response geschlossen wenn Deal akzeptiert
        // Zeige "Warte auf Antwort..." Status
        npcResponse = de.rolandsw.schedulemc.util.Tx.s("Waiting for response...");
        offerButton.active = false;  // Verhindere mehrfaches Klicken
        responseTimeout = 40;
    }

    /**
     * Wird vom Server aufgerufen (via NegotiationResponsePacket) um die GUI zu aktualisieren
     */
    public void updateNegotiationResponse(String message, double counterOffer, float mood, int round, int maxRounds) {
        responseTimeout = 0;
        this.npcResponse = message;
        this.npcTargetPrice = counterOffer;  // NPC's Gegenangebot als neuer Zielpreis

        // Aktualisiere lokalen NegotiationState mit den Server-Daten
        if (this.negotiationState != null) {
            // Wir müssen die Stimmung und Runde irgendwie speichern
            // Da wir keinen direkten Zugriff auf die internen Felder haben,
            // speichern wir sie lokal
            this.serverMood = mood;
            this.serverRound = round;
            this.serverMaxRounds = maxRounds;
        }

        // Reaktiviere den Offer-Button
        updateButtonStates();
    }

    // ═══════════════════════════════════════════════════════════
    // RENDERING
    // ═══════════════════════════════════════════════════════════

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(@NotNull GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;

        NpcGui.frame(graphics, x, y, GUI_WIDTH, GUI_HEIGHT);
        CustomNPCEntity npc = menu.getNpc();
        NpcGui.header(graphics, font, x, y, GUI_WIDTH, npc,
            Component.literal(npc != null ? npc.getNpcName() : "NPC"),
            Component.translatable("gui.negotiation.header"));

        graphics.fill(x + 6, y + PANEL_Y, x + INFO_X - 4, y + PANEL_Y + PANEL_H, NpcGui.SURFACE);
        graphics.fill(x + INFO_X, y + PANEL_Y, x + GUI_WIDTH - 6, y + PANEL_Y + PANEL_H, NpcGui.SURFACE);
        renderSlotBackgrounds(graphics, x, y);
    }

    private void renderSlotBackgrounds(GuiGraphics graphics, int baseX, int baseY) {
        for (int i = 0; i < TobaccoNegotiationMenu.HOTBAR_SLOT_COUNT; i++) {
            Slot slot = menu.slots.get(i);
            int slotX = baseX + slot.x - 1;
            int slotY = baseY + slot.y - 1;
            int border = i == selectedSlot ? COLOR_GREEN : menu.isSlotValid(i) ? 0xFF555A64 : NpcGui.LINE;
            graphics.fill(slotX, slotY, slotX + 18, slotY + 18, border);
            graphics.fill(slotX + 1, slotY + 1, slotX + 17, slotY + 17, COLOR_SLIDER_BG);
        }
    }

    @Override
    protected void renderLabels(@NotNull GuiGraphics graphics, int mouseX, int mouseY) {
        renderInventorySection(graphics);
        renderNPCInfoSection(graphics);
        renderSliderSection(graphics);
        renderResponseSection(graphics);
    }

    private void renderInventorySection(GuiGraphics graphics) {
        ItemStack stack = selectedSlot >= 0 ? menu.getSelectedItem() : ItemStack.EMPTY;
        if (stack.isEmpty() || !(stack.getItem() instanceof PackagedDrugItem)) {
            graphics.drawString(font, Component.translatable("gui.negotiation.select_item"),
                BAR_X, ITEM_Y, NpcGui.MUTED, false);
            return;
        }
        var variant = PackagedDrugItem.parseVariant(PackagedDrugItem.getVariant(stack));
        String typeDisplay = variant != null ? variant.getDisplayName()
            : PackagedDrugItem.getDrugType(stack).getDisplayName();
        String qualityDisplay = PackagedDrugItem.parseQuality(PackagedDrugItem.getQuality(stack)).getDisplayName();

        graphics.drawString(font, Component.translatable("gui.negotiation.selected_item",
            PackagedDrugItem.getWeight(stack), typeDisplay, qualityDisplay), BAR_X, ITEM_Y, NpcGui.TEXT, false);
        String fair = Component.translatable("gui.negotiation.fair_price",
            de.rolandsw.schedulemc.util.MoneyText.number(fairPrice, 2)).getString();
        graphics.drawString(font, fair, GUI_WIDTH - BAR_X - font.width(fair), ITEM_Y, NpcGui.MUTED, false);
    }

    private void renderNPCInfoSection(GuiGraphics graphics) {
        int x = INFO_X + 6;
        int y = PANEL_Y + 5;
        int right = GUI_WIDTH - 12;
        int barX = x + 76;

        String personalityStr = personality == null ? "?" : Component.translatable(
            "enum.npc_personality." + personality.name().toLowerCase(java.util.Locale.ROOT)).getString();
        String traitStr = trait != null ? trait.getDisplayName() : "?";
        graphics.drawString(font, NpcGui.fit(font, personalityStr + " · " + traitStr, right - x),
            x, y, NpcGui.TEXT, false);

        y += 15;
        graphics.drawString(font, Component.translatable("gui.negotiation.wallet", walletBalance),
            x, y, NpcGui.MUTED, false);
        String relation = Component.translatable("gui.negotiation.relation",
            (relationLevel >= 0 ? "+" : "") + relationLevel).getString();
        graphics.drawString(font, relation, right - font.width(relation), y, NpcGui.MUTED, false);

        y += 15;
        renderStat(graphics, Component.translatable("gui.negotiation.addiction_label"),
            addictionLevel, "%", COLOR_RED, x, barX, y, right);
        y += 14;
        int score = scoreData != null ? scoreData.getTotalScore() : 50;
        renderStat(graphics, Component.translatable("gui.negotiation.score"),
            score, "/100", getScoreColor(score), x, barX, y, right);
        y += 14;
        int risk = scoreData != null ? scoreData.getAbortRisk() : 20;
        renderStat(graphics, Component.translatable("gui.negotiation.risk"),
            risk, "%", COLOR_RED, x, barX, y, right);
        y += 14;
        int mood = Math.round(serverMood);
        renderStat(graphics, Component.translatable("gui.negotiation.mood", serverRound, serverMaxRounds),
            mood, "%", getScoreColor(mood), x, barX, y, right);
    }

    private void renderStat(GuiGraphics graphics, Component label, int value, String unit, int color,
                            int x, int barX, int y, int right) {
        graphics.drawString(font, NpcGui.fit(font, label.getString(), barX - x - 4), x, y, NpcGui.MUTED, false);
        renderProgressBar(graphics, barX, y, right - barX - 44, 8, value / 100.0f, color);
        String text = value + unit;
        graphics.drawString(font, text, right - font.width(text), y, NpcGui.TEXT, false);
    }

    private void renderSliderSection(GuiGraphics graphics) {
        graphics.fill(BAR_X, BAR_Y, BAR_X + BAR_WIDTH, BAR_Y + BAR_HEIGHT, COLOR_SLIDER_BG);

        if (selectedSlot < 0 || maxPrice <= minPrice) {
            graphics.drawString(font, Component.translatable("gui.negotiation.select_first"),
                BAR_X, BAR_Y + 16, NpcGui.MUTED, false);
            return;
        }
        renderPriceZones(graphics, BAR_X, BAR_Y, BAR_WIDTH);

        // Scale: zero, fair price, maximum
        int labelY = BAR_Y - 12;
        String zero = de.rolandsw.schedulemc.util.MoneyFormat.formatNoDecimal(0);
        graphics.drawString(font, zero, BAR_X, labelY, NpcGui.MUTED, false);
        String fair = de.rolandsw.schedulemc.util.MoneyFormat.formatNoDecimal(fairPrice);
        graphics.drawString(font, fair, pricePos(fairPrice) - font.width(fair) / 2, labelY, COLOR_GREEN, false);
        String max = de.rolandsw.schedulemc.util.MoneyFormat.formatNoDecimal(maxPrice);
        graphics.drawString(font, max, BAR_X + BAR_WIDTH - font.width(max), labelY, NpcGui.MUTED, false);

        int target = pricePos(npcTargetPrice);
        graphics.fill(target - 1, BAR_Y + BAR_HEIGHT, target + 1, BAR_Y + BAR_HEIGHT + 4, COLOR_YELLOW);
        graphics.drawString(font, de.rolandsw.schedulemc.util.Tx.s("NPC"), target - 8, BAR_Y + BAR_HEIGHT + 5,
            COLOR_YELLOW, false);

        int handle = pricePos(currentPrice);
        graphics.fill(handle - 3, BAR_Y - 3, handle + 3, BAR_Y + BAR_HEIGHT + 3,
            isDraggingSlider ? 0xFFFFFFFF : NpcGui.TEXT);

        String price = de.rolandsw.schedulemc.util.MoneyFormat.format(currentPrice)
            + "  (" + (int) ((currentPrice / fairPrice) * 100) + "%)";
        graphics.drawString(font, price, (GUI_WIDTH - font.width(price)) / 2, BAR_Y + 24, NpcGui.TEXT, false);
    }

    private int pricePos(double price) {
        double share = (price - minPrice) / (maxPrice - minPrice);
        return BAR_X + (int) (Math.max(0, Math.min(1, share)) * BAR_WIDTH);
    }

    private void renderPriceZones(GuiGraphics graphics, int sliderX, int sliderY, int sliderWidth) {
        // Grüne Zone: 80-120% des NPC-Zielpreises
        double greenLow = npcTargetPrice * 0.80;
        double greenHigh = npcTargetPrice * 1.20;

        // Gelbe Zone: 60-80% und 120-150%
        double yellowLow = npcTargetPrice * 0.60;
        double yellowHigh = npcTargetPrice * 1.50;

        // Berechne Positionen
        int greenLowPos = (int) (Math.max(0, (greenLow - minPrice) / (maxPrice - minPrice)) * sliderWidth);
        int greenHighPos = (int) (Math.min(1, (greenHigh - minPrice) / (maxPrice - minPrice)) * sliderWidth);
        int yellowLowPos = (int) (Math.max(0, (yellowLow - minPrice) / (maxPrice - minPrice)) * sliderWidth);
        int yellowHighPos = (int) (Math.min(1, (yellowHigh - minPrice) / (maxPrice - minPrice)) * sliderWidth);

        // Rote Zonen (außen)
        graphics.fill(sliderX, sliderY, sliderX + yellowLowPos, sliderY + BAR_HEIGHT, COLOR_RED);
        graphics.fill(sliderX + yellowHighPos, sliderY, sliderX + sliderWidth, sliderY + BAR_HEIGHT, COLOR_RED);

        // Gelbe Zonen
        graphics.fill(sliderX + yellowLowPos, sliderY, sliderX + greenLowPos, sliderY + BAR_HEIGHT, COLOR_YELLOW);
        graphics.fill(sliderX + greenHighPos, sliderY, sliderX + yellowHighPos, sliderY + BAR_HEIGHT, COLOR_YELLOW);

        // Grüne Zone
        graphics.fill(sliderX + greenLowPos, sliderY, sliderX + greenHighPos, sliderY + BAR_HEIGHT, COLOR_GREEN);
    }

    private void renderResponseSection(GuiGraphics graphics) {
        if (hasCooldown) {
            graphics.drawWordWrap(font, Component.translatable("gui.negotiation.cooldown_active"),
                BAR_X, RESPONSE_Y, BAR_WIDTH, COLOR_RED);
        } else if (!npcResponse.isEmpty()) {
            String prefix = Component.translatable("gui.negotiation.npc_says").getString();
            graphics.drawWordWrap(font, Component.literal(prefix + " \"" + npcResponse + "\""),
                BAR_X, RESPONSE_Y, BAR_WIDTH, NpcGui.TEXT);
        }
    }

    // ═══════════════════════════════════════════════════════════
    // HELPER RENDERING
    // ═══════════════════════════════════════════════════════════

    private void renderProgressBar(GuiGraphics graphics, int x, int y, int width, int height, float progress, int color) {
        graphics.fill(x, y, x + width, y + height, COLOR_SLIDER_BG);
        int filledWidth = (int) (width * Math.max(0, Math.min(1, progress)));
        graphics.fill(x, y, x + filledWidth, y + height, color);
    }

    private int getScoreColor(int score) {
        if (score >= 70) return COLOR_GREEN;
        if (score >= 40) return COLOR_YELLOW;
        return COLOR_RED;
    }

    // ═══════════════════════════════════════════════════════════
    // INPUT HANDLING
    // ═══════════════════════════════════════════════════════════

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 264 || keyCode == 265) { // NOPMD
            return true;
        }

        // Block E key from closing
        return keyCode == 69 || super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        // Linksklick auf Slider
        if (button == 0 && isMouseOverSlider(mouseX, mouseY)) {
            isDraggingSlider = true;
            updatePriceFromMouse(mouseX);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && isDraggingSlider) {
            isDraggingSlider = false;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (isDraggingSlider && selectedSlot >= 0) {
            updatePriceFromMouse(mouseX);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    /**
     * Prüft ob die Maus über dem Slider ist
     */
    private boolean isMouseOverSlider(double mouseX, double mouseY) {
        if (selectedSlot < 0) return false;
        return mouseX >= leftPos + BAR_X && mouseX <= leftPos + BAR_X + BAR_WIDTH
            && mouseY >= topPos + BAR_Y - 4 && mouseY <= topPos + BAR_Y + BAR_HEIGHT + 4;
    }

    /**
     * Aktualisiert den Preis basierend auf der Mausposition
     */
    private void updatePriceFromMouse(double mouseX) {
        if (selectedSlot < 0 || maxPrice <= minPrice) return;

        // Berechne Position als Prozentsatz (0-1)
        double relativeX = (mouseX - leftPos - BAR_X) / BAR_WIDTH;
        relativeX = Math.max(0.0, Math.min(1.0, relativeX));

        // Konvertiere zu Preis
        currentPrice = minPrice + (relativeX * (maxPrice - minPrice));

        // Runde auf 0.50€ Schritte für bessere Bedienbarkeit
        currentPrice = Math.round(currentPrice * 2) / 2.0;

        updateButtonStates();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        // Scroll zum Anpassen des Preises (auf 1% des Maxpreises)
        if (selectedSlot >= 0) {
            double step = maxPrice * 0.01;  // 1% des Maxpreises pro Scroll
            adjustPrice(delta > 0 ? step : -step);
            updateButtonStates();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }
}
