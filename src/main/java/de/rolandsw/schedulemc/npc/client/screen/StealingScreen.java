package de.rolandsw.schedulemc.npc.client.screen;

import de.rolandsw.schedulemc.client.gui.theme.UiButton;
import de.rolandsw.schedulemc.config.ModConfigHandler;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.npc.menu.StealingMenu;
import de.rolandsw.schedulemc.npc.network.NPCNetworkHandler;
import de.rolandsw.schedulemc.npc.network.StealingAttemptPacket;
import de.rolandsw.schedulemc.util.MoneyFormat;
import de.rolandsw.schedulemc.util.ThreadPoolManager;
import java.util.concurrent.TimeUnit;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import java.util.concurrent.ThreadLocalRandom;
import org.lwjgl.glfw.GLFW;

/**
 * GUI für Bestehlen von NPCs
 * - Spacebar-Klick Minigame
 * - Schwierigkeit basierend auf NPC Inventarwert
 */
@OnlyIn(Dist.CLIENT)
public class StealingScreen extends AbstractContainerScreen<StealingMenu> {

    // Auswahl-Modus
    private boolean choosingMode = true; // true = Auswahl, false = Minigame
    private int stealType = 0; // 0 = Geld, 1 = Items

    // Minigame-Variablen
    private boolean gameActive = false;
    private long gameStartTime = 0;
    private float targetPosition = 0.5f; // 0.0 - 1.0
    private float targetZoneSize = 0.2f; // Größe der "Erfolgs-Zone"
    private float currentPosition = 0.0f;
    private float speed = 0.005f; // Geschwindigkeit des Indikators
    private boolean movingRight = true;

    private double inventoryValue = 0.0;
    private int attempts = 0;
    private int maxAttempts = 3;

    // Buttons
    private Button moneyButton;
    private Button itemsButton;
    private Button keyButton;
    private Button codeButton;

    public StealingScreen(StealingMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 220;
        this.imageHeight = 158;
    }

    @Override
    protected void init() {
        super.init();

        moneyButton = choice("screen.stealing.button_money", "screen.stealing.money_desc", NpcGui.AMBER, 0);
        itemsButton = choice("screen.stealing.button_items", "screen.stealing.items_desc", NpcGui.BLUE, 1);
        keyButton = choice("screen.stealing.button_key", "screen.stealing.key_desc", NpcGui.AMBER, 2);
        codeButton = choice("screen.stealing.button_code", "screen.stealing.code_desc", NpcGui.RED, 3);

        addRenderableWidget(moneyButton);
        addRenderableWidget(itemsButton);
        addRenderableWidget(keyButton);
        addRenderableWidget(codeButton);

        updateButtons();
    }

    private Button choice(String key, String descriptionKey, int accent, int type) {
        return new UiButton(leftPos + 6, topPos + NpcGui.HEADER_H + 6 + type * 29, imageWidth - 12, 27,
            Component.translatable(key), button -> {
                stealType = type;
                choosingMode = false;
                startGame();
                updateButtons();
            }, UiButton.Style.ROW).row(Component.translatable(descriptionKey), accent, "");
    }

    /**
     * Aktualisiert Button-Sichtbarkeit
     */
    private void updateButtons() {
        moneyButton.visible = choosingMode;
        itemsButton.visible = choosingMode;
        keyButton.visible = choosingMode;
        codeButton.visible = choosingMode;
    }

    /**
     * Startet das Minigame
     */
    private void startGame() {
        gameActive = true;
        gameStartTime = System.currentTimeMillis();
        currentPosition = 0.0f;
        movingRight = true;
        attempts = 0;

        // Lade Config-Werte
        maxAttempts = ModConfigHandler.COMMON.STEALING_MAX_ATTEMPTS.get();
        speed = ModConfigHandler.COMMON.STEALING_INDICATOR_SPEED.get().floatValue();

        float minZone = ModConfigHandler.COMMON.STEALING_MIN_ZONE_SIZE.get().floatValue();
        float maxZone = ModConfigHandler.COMMON.STEALING_MAX_ZONE_SIZE.get().floatValue();

        // Berechne Inventarwert des NPCs
        CustomNPCEntity npc = menu.getNpc();
        if (npc != null) {
            inventoryValue = calculateInventoryValue(npc);

            // Schwierigkeit basierend auf Inventarwert (logarithmische Skalierung)
            // Je wertvoller, desto kleiner die Zone und schneller der Indikator
            if (inventoryValue <= 0) {
                targetZoneSize = maxZone; // Einfach (wenn NPC nichts hat)
            } else if (inventoryValue < 50) {
                targetZoneSize = maxZone; // Sehr einfach
            } else if (inventoryValue < 200) {
                targetZoneSize = maxZone * 0.8f; // Einfach
            } else if (inventoryValue < 500) {
                targetZoneSize = (minZone + maxZone) / 2; // Mittel
            } else if (inventoryValue < 1000) {
                targetZoneSize = minZone * 1.5f; // Schwer
            } else {
                targetZoneSize = minZone; // Sehr schwer
            }

            // Zufällige Target-Position
            targetPosition = 0.3f + (float)(ThreadLocalRandom.current().nextDouble() * 0.4f);
        }
    }

    /**
     * Berechnet den Wert des NPC Inventars
     */
    private double calculateInventoryValue(CustomNPCEntity npc) {
        double value = 0.0;

        // Geld des NPCs (aus Menu - vom Server gesendet)
        value += menu.getNpcWalletAmount();

        // Items im NPC Inventar (Hotbar)
        for (int i = 0; i < 9; i++) {
            ItemStack stack = npc.getNpcData().getInventory().get(i);
            if (!stack.isEmpty()) {
                // Schätze Item-Wert (vereinfacht: 10€ pro Item)
                value += stack.getCount() * 10;
            }
        }

        return value;
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(guiGraphics);
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        this.renderTooltip(guiGraphics, mouseX, mouseY);
    }

    private int barX() {
        return leftPos + 10;
    }

    private int barWidth() {
        return imageWidth - 20;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        NpcGui.frame(g, leftPos, topPos, imageWidth, imageHeight);
        CustomNPCEntity npc = menu.getNpc();
        NpcGui.header(g, font, leftPos, topPos, imageWidth, npc,
            Component.literal(npc != null ? npc.getNpcName() : ""),
            Component.translatable("screen.stealing.header"));

        if (!choosingMode && gameActive) {
            int barX = barX();
            int barY = topPos + 100;
            int barWidth = barWidth();
            g.fill(barX, barY, barX + barWidth, barY + 16, 0xFF101113);

            int targetStart = (int) (targetPosition * barWidth - (targetZoneSize * barWidth / 2));
            int targetEnd = (int) (targetPosition * barWidth + (targetZoneSize * barWidth / 2));
            g.fill(barX + targetStart, barY, barX + targetEnd, barY + 16, 0xFF2F7D4A);

            int indicator = barX + (int) (currentPosition * barWidth);
            g.fill(indicator - 1, barY - 4, indicator + 2, barY + 20, NpcGui.RED);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        if (choosingMode) {
            return;
        }
        int y = NpcGui.HEADER_H + 10;
        g.drawString(font, Component.translatable("screen.stealing.estimated_value"), 10, y, NpcGui.MUTED, false);
        String value = MoneyFormat.formatNoDecimal(inventoryValue);
        g.drawString(font, value, imageWidth - 10 - font.width(value), y, NpcGui.GREEN, false);
        g.drawString(font, Component.translatable("screen.stealing.attempts"), 10, y + 14, NpcGui.MUTED, false);
        String tries = attempts + "/" + maxAttempts;
        g.drawString(font, tries, imageWidth - 10 - font.width(tries), y + 14, NpcGui.AMBER, false);
        g.drawWordWrap(font, Component.translatable(gameActive ? "screen.stealing.instruction"
            : "screen.stealing.failed"), 10, y + 32, imageWidth - 20, gameActive ? NpcGui.TEXT : NpcGui.RED);
    }

    @Override
    public void containerTick() {
        super.containerTick();

        if (!choosingMode && gameActive) {
            // Bewege Indikator
            if (movingRight) {
                currentPosition += speed;
                if (currentPosition >= 1.0f) {
                    currentPosition = 1.0f;
                    movingRight = false;
                }
            } else {
                currentPosition -= speed;
                if (currentPosition <= 0.0f) {
                    currentPosition = 0.0f;
                    movingRight = true;
                }
            }
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        // Spacebar gedrückt
        if (keyCode == GLFW.GLFW_KEY_SPACE && gameActive) {
            checkStealingAttempt();
            return true;
        }

        // ESC zum Schließen
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            this.onClose();
            return true;
        }

        // Block E key (inventory key - 69) from closing the screen
        return keyCode == 69 || super.keyPressed(keyCode, scanCode, modifiers); // Block E key (GLFW_KEY_E)
    }

    /**
     * Prüft ob der Spieler erfolgreich gestohlen hat
     */
    private void checkStealingAttempt() {
        attempts++;

        // Prüfe ob Indikator in der Target-Zone ist
        float targetMin = targetPosition - (targetZoneSize / 2);
        float targetMax = targetPosition + (targetZoneSize / 2);

        boolean success = currentPosition >= targetMin && currentPosition <= targetMax;

        if (success) {
            // Erfolg! Sende Packet an Server mit stealType
            NPCNetworkHandler.sendToServer(new StealingAttemptPacket(
                menu.getEntityId(),
                true,
                stealType
            ));

            if (minecraft != null && minecraft.player != null) {
                minecraft.player.displayClientMessage(Component.translatable("message.stealing.success"), true);
            }

            this.onClose();
        } else {
            // Fehlgeschlagen
            if (attempts >= maxAttempts) {
                // Zu viele Versuche - sende Fehlschlag an Server
                NPCNetworkHandler.sendToServer(new StealingAttemptPacket(
                    menu.getEntityId(),
                    false,
                    stealType
                ));

                gameActive = false;

                if (minecraft != null && minecraft.player != null) {
                    minecraft.player.displayClientMessage(Component.translatable("message.stealing.failed"), true);
                }

                // THREAD-SAFETY: Use ThreadPoolManager for delayed task
                // Schließe GUI nach 2 Sekunden
                ThreadPoolManager.schedule(() -> {
                    if (minecraft != null) {
                        // nur schliessen, wenn der Spieler inzwischen nichts anderes geoeffnet hat
                        minecraft.execute(() -> {
                            if (minecraft.screen == this) onClose();
                        });
                    }
                }, 2000L, TimeUnit.MILLISECONDS);
            } else {
                // Noch ein Versuch
                if (minecraft != null && minecraft.player != null) {
                    minecraft.player.displayClientMessage(Component.translatable("screen.stealing.try_again"), true);
                }
            }
        }
    }
}
