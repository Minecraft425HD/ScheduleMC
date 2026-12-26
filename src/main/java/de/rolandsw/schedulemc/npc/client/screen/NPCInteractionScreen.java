package de.rolandsw.schedulemc.npc.client.screen;

import de.rolandsw.schedulemc.towing.network.OpenTowingInvoicePacket;
import de.rolandsw.schedulemc.towing.network.TowingNetworkHandler;
import de.rolandsw.schedulemc.client.gui.theme.UiButton;
import de.rolandsw.schedulemc.client.screen.apps.ChatScreen;
import de.rolandsw.schedulemc.messaging.Conversation;
import de.rolandsw.schedulemc.messaging.MessageManager;
import de.rolandsw.schedulemc.npc.data.BankCategory;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.npc.menu.NPCInteractionMenu;
import de.rolandsw.schedulemc.npc.data.NPCType;
import de.rolandsw.schedulemc.npc.network.NPCNetworkHandler;
import de.rolandsw.schedulemc.npc.network.OpenMerchantShopPacket;
import de.rolandsw.schedulemc.npc.network.OpenBankerMenuPacket;
import de.rolandsw.schedulemc.npc.network.OpenStockMarketMenuPacket;
import de.rolandsw.schedulemc.npc.network.OpenCreditAdvisorMenuPacket;
import de.rolandsw.schedulemc.npc.network.StartDialoguePacket;
import de.rolandsw.schedulemc.client.screen.apps.MissionsAppScreen;
import de.rolandsw.schedulemc.tobacco.network.ModNetworking;
import de.rolandsw.schedulemc.tobacco.network.OpenTobaccoNegotiationPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.ArrayList;
import java.util.List;

/**
 * GUI für NPC Interaktion
 * - Dialog anzeigen
 * - Optionen: Dialog, Verkaufen, Kaufen
 */
@OnlyIn(Dist.CLIENT)
public class NPCInteractionScreen extends AbstractContainerScreen<NPCInteractionMenu> {

    private static final int ROW_H = 26;

    /** Visible actions in display order; the number keys press them. */
    private final List<UiButton> rows = new ArrayList<>();

    private UiButton buyRow;
    private UiButton invoiceRow;

    public NPCInteractionScreen(NPCInteractionMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 270;
    }

    @Override
    protected void init() {
        CustomNPCEntity npc = menu.getNpc();
        NPCType type = npc != null ? npc.getNpcType() : null;
        BankCategory bank = type == NPCType.BANK ? npc.getBankCategory() : null;
        boolean sells = type == NPCType.MERCHANT || type == NPCType.TOW_TRUCK_DRIVER;

        rows.clear();
        buyRow = null;
        invoiceRow = null;
        if (sells) {
            buyRow = addRow("gui.common.buy", "gui.npc.menu.buy.desc", NpcGui.GREEN, this::openShopBuy);
            updateBuyRow();
        }
        if (type == NPCType.TOW_TRUCK_DRIVER) {
            invoiceRow = addRow("gui.npc.towing_invoice", "gui.npc.menu.invoice.desc", NpcGui.AMBER, this::openTowingInvoice);
            updateBuyRow();
        }
        if (npc != null && npc.getNpcData().hasInventoryAndWallet()) {
            addRow("gui.npc.interaction.sell", "gui.npc.menu.sell.desc", NpcGui.AMBER, this::openShopSell);
        }
        if (type == NPCType.MERCHANT && npc.getMerchantCategory()
                == de.rolandsw.schedulemc.npc.data.MerchantCategory.STAFF_MANAGEMENT) {
            addRow("gui.npc.hire_staff", "gui.npc.menu.hire.desc", NpcGui.BLUE, () -> {
                if (minecraft != null) {
                    minecraft.setScreen(new de.rolandsw.schedulemc.delivery.client.HireStaffScreen(
                            menu.getEntityId(), this));
                }
            });
        }
        // Only these types have a dialogue tree
        if (type == NPCType.CITIZEN || type == NPCType.MERCHANT || type == NPCType.POLICE
                || type == NPCType.DRUG_DEALER) {
            addRow("gui.npc.interaction.chat", "gui.npc.menu.chat.desc", NpcGui.BLUE, this::openMessage);
        }
        if (type == NPCType.BANKER || bank == BankCategory.BANKER) {
            addRow("gui.npc.banking", "gui.npc.menu.banking.desc", NpcGui.BLUE, this::openBankerMenu);
        }
        if (bank == BankCategory.STOCK_MARKET) {
            addRow("gui.npc.stock_market", "gui.npc.menu.stock.desc", NpcGui.GREEN, this::openStockMarketMenu);
        }
        if (bank == BankCategory.CREDIT_ADVISOR) {
            addRow("gui.npc.apply_credit", "gui.npc.menu.credit.desc", NpcGui.AMBER, this::openCreditAdvisorMenu);
        }
        if (npc != null && !npc.getNpcData().getMissionIds().isEmpty()) {
            addRow("gui.npc.missions", "gui.npc.menu.missions.desc", NpcGui.AMBER, this::openNpcMissions);
        }

        this.imageHeight = NpcGui.HEADER_H + 8 + Math.max(1, rows.size()) * (ROW_H + 2);
        super.init();
        for (int i = 0; i < rows.size(); i++) {
            UiButton row = rows.get(i);
            row.setPosition(leftPos + 6, topPos + NpcGui.HEADER_H + 6 + i * (ROW_H + 2));
            addRenderableWidget(row);
        }
    }

    /** Buying needs working hours and the merchant standing on its work plot. */
    private void updateBuyRow() {
        CustomNPCEntity npc = menu.getNpc();
        if (buyRow == null || npc == null || minecraft == null || minecraft.level == null) {
            return;
        }
        boolean open = npc.getNpcData().getScheduleData().isWithinWorkingHours(minecraft.level);
        boolean atWork = npc.isOnWorkPlot();
        buyRow.active = open && atWork;
        buyRow.row(Component.translatable(!open ? "gui.npc.menu.closed_now"
            : atWork ? "gui.npc.menu.buy.desc" : "gui.npc.menu.not_at_work"), NpcGui.GREEN, "1");
        if (invoiceRow != null) {
            // Rechnungen gibt es wie Waren nur am Arbeitsplatz waehrend der Arbeitszeit
            invoiceRow.active = open && atWork;
            invoiceRow.row(Component.translatable(!open ? "gui.npc.menu.closed_now"
                : atWork ? "gui.npc.menu.invoice.desc" : "gui.npc.menu.not_at_work"), NpcGui.AMBER, "2");
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateBuyRow();
    }

    private UiButton addRow(String labelKey, String descriptionKey, int accent, Runnable action) {
        UiButton row = new UiButton(0, 0, imageWidth - 12, ROW_H, Component.translatable(labelKey),
            button -> action.run(), UiButton.Style.ROW)
            .row(Component.translatable(descriptionKey), accent, String.valueOf(rows.size() + 1));
        rows.add(row);
        return row;
    }

    /**
     * Öffnet die Missions-App für diesen NPC
     */
    private void openNpcMissions() {
        if (minecraft != null) {
            minecraft.setScreen(new MissionsAppScreen(this));
        }
    }

    /**
     * Öffnet Nachricht (WhatsApp chat)
     */
    private void openMessage() {
        CustomNPCEntity npc = menu.getNpc();
        if (npc != null && minecraft != null && minecraft.player != null) {
            // Get or create conversation with this NPC
            Conversation conversation = MessageManager.getOrCreateConversation(
                minecraft.player.getUUID(),
                npc.getUUID(),
                npc.getNpcName(),
                false // NPC, not player
            );

            // Notify server to start dialogue session
            NPCNetworkHandler.sendToServer(new StartDialoguePacket(menu.getEntityId()));

            // Open chat screen
            minecraft.setScreen(new ChatScreen(this, conversation, menu.getEntityId()));
        }
    }

    /**
     * Öffnet Shop (Verkaufen) - Tabak-Verhandlung
     */
    private void openShopSell() {
        CustomNPCEntity npc = menu.getNpc();
        if (npc != null && npc.getNpcData().hasInventoryAndWallet()) {
            // Sende Packet an Server um Tobacco Negotiation GUI zu öffnen
            ModNetworking.sendToServer(new OpenTobaccoNegotiationPacket(menu.getEntityId()));
            // Schließe aktuelles GUI - das Negotiation-GUI wird vom Server geöffnet
            this.onClose();
        } else {
            if (minecraft != null && minecraft.player != null) {
                minecraft.player.sendSystemMessage(Component.translatable("message.npc.does_not_buy_items"));
            }
        }
    }

    /**
     * Öffnet Shop (Kaufen)
     */
    private void openShopBuy() {
        CustomNPCEntity npc = menu.getNpc();
        if (npc != null && (npc.getNpcType() == NPCType.MERCHANT || npc.getNpcType() == NPCType.TOW_TRUCK_DRIVER)) {
            // Sende Packet an Server um Shop zu öffnen
            NPCNetworkHandler.sendToServer(new OpenMerchantShopPacket(menu.getEntityId()));
            // Schließe aktuelles GUI - das Shop-GUI wird vom Server geöffnet
            this.onClose();
        } else {
            if (minecraft != null && minecraft.player != null) {
                minecraft.player.sendSystemMessage(Component.translatable("message.npc.not_seller"));
            }
        }
    }

    private void openTowingInvoice() {
        TowingNetworkHandler.sendToServer(new OpenTowingInvoicePacket(menu.getEntityId()));
        this.onClose();
    }

    /**
     * Öffnet Banker-Menü
     */
    private void openBankerMenu() {
        CustomNPCEntity npc = menu.getNpc();
        if (npc != null && npc.getNpcType() == NPCType.BANK) {
            // Sende Packet an Server um Banker-Menü zu öffnen
            NPCNetworkHandler.sendToServer(new OpenBankerMenuPacket(menu.getEntityId()));
            // Schließe aktuelles GUI - das Banker-GUI wird vom Server geöffnet
            this.onClose();
        }
    }

    /**
     * Öffnet Börsen-Menü
     */
    private void openStockMarketMenu() {
        CustomNPCEntity npc = menu.getNpc();
        if (npc != null && npc.getNpcType() == NPCType.BANK) {
            // Sende Packet an Server um Börsen-Menü zu öffnen
            NPCNetworkHandler.sendToServer(new OpenStockMarketMenuPacket(menu.getEntityId()));
            // Schließe aktuelles GUI - das Börsen-GUI wird vom Server geöffnet
            this.onClose();
        }
    }

    /**
     * Öffnet Kreditberater-Menü
     */
    private void openCreditAdvisorMenu() {
        CustomNPCEntity npc = menu.getNpc();
        if (npc != null && npc.getNpcType() == NPCType.BANK &&
            npc.getBankCategory() == BankCategory.CREDIT_ADVISOR) {
            // Sende Packet an Server um Kreditberater-Menü zu öffnen
            NPCNetworkHandler.sendToServer(new OpenCreditAdvisorMenuPacket(menu.getEntityId()));
            // Schließe aktuelles GUI - das Kreditberater-GUI wird vom Server geöffnet
            this.onClose();
        }
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(guiGraphics);
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        this.renderTooltip(guiGraphics, mouseX, mouseY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        // Number keys 1-9 pick an action
        int index = keyCode - 49;
        if (index >= 0 && index < Math.min(9, rows.size())) {
            UiButton row = rows.get(index);
            if (row.active) {
                row.onPress();
            }
            return true;
        }
        // Block E key (inventory key - 69) from closing the screen
        return keyCode == 69 || super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        CustomNPCEntity npc = menu.getNpc();
        NpcGui.frame(g, leftPos, topPos, imageWidth, imageHeight);
        NpcGui.header(g, font, leftPos, topPos, imageWidth, npc,
            Component.literal(npc != null ? npc.getNpcName() : ""), NpcGui.role(npc));
        if (npc != null && (npc.getNpcType() == NPCType.MERCHANT || npc.getNpcType() == NPCType.TOW_TRUCK_DRIVER)
                && minecraft != null && minecraft.level != null) {
            boolean open = npc.getNpcData().getScheduleData().isWithinWorkingHours(minecraft.level);
            String until = NpcGui.clock(open ? npc.getNpcData().getScheduleData().getWorkEndTime()
                : npc.getNpcData().getScheduleData().getWorkStartTime());
            NpcGui.headerRight(g, font, leftPos, topPos, imageWidth,
                Component.translatable(open ? "gui.npc.menu.open" : "gui.npc.menu.closed").getString(),
                open ? NpcGui.GREEN : NpcGui.RED,
                Component.translatable(open ? "gui.npc.menu.until" : "gui.npc.menu.from", until).getString(),
                NpcGui.MUTED);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        // Everything is in the header
    }
}
