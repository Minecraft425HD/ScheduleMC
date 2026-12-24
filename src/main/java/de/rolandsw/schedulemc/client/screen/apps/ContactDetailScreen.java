package de.rolandsw.schedulemc.client.screen.apps;

import de.rolandsw.schedulemc.client.screen.phone.PhoneScreen;
import de.rolandsw.schedulemc.client.gui.theme.UiButton;
import de.rolandsw.schedulemc.client.gui.theme.UiTheme;
import de.rolandsw.schedulemc.messaging.Conversation;
import de.rolandsw.schedulemc.messaging.HeadRenderer;
import de.rolandsw.schedulemc.messaging.MessageManager;
import de.rolandsw.schedulemc.player.PlayerTracker;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.Date;

/**
 * Contact Detail Screen - Shows options for a specific contact
 */
@OnlyIn(Dist.CLIENT)
public class ContactDetailScreen extends Screen {

    private final Screen parentScreen;
    private final PlayerTracker.PlayerContact contact;
    private static final int WIDTH = 240;
    private static final int HEIGHT = 232;
    private static final int MARGIN_TOP = 5;
    private int leftPos;
    private int topPos;

    // PERFORMANCE: Cache header string
    private String cachedDetailTitle;

    // Favorites list (in-memory, per session)
    private static final java.util.Set<java.util.UUID> favorites = new java.util.HashSet<>();

    public ContactDetailScreen(Screen parent, PlayerTracker.PlayerContact contact) {
        super(Component.translatable("gui.app.contact.detail_title"));
        this.parentScreen = parent;
        this.contact = contact;
    }

    @Override
    protected void init() {
        super.init();

        this.leftPos = (this.width - WIDTH) / 2;
        this.topPos = PhoneScreen.top(this.height);

        cachedDetailTitle = Component.translatable("gui.app.contact.detail_title").getString();

        int buttonY = topPos + 138;
        int buttonWidth = WIDTH - 40;

        // Option 1: Nachricht senden (Opens chat)
        addRenderableWidget(new UiButton(leftPos + 20, buttonY, buttonWidth, 24, Component.translatable("gui.app.contact.message"), button -> {
            if (minecraft != null && minecraft.player != null) {
                // Get or create conversation
                Conversation conversation = MessageManager.getOrCreateConversation(
                    minecraft.player.getUUID(),
                    contact.getUuid(),
                    contact.getName(),
                    true // isPlayerParticipant
                );

                // Open chat screen
                minecraft.setScreen(new ChatScreen(this, conversation));
            }
        }, UiButton.Style.NORMAL));

        // Option 2: Spieler Info - zeigt zuletzt gesehen Zeitpunkt
        addRenderableWidget(new UiButton(leftPos + 20, buttonY + 28, buttonWidth, 24, Component.translatable("gui.app.contact.info"), button -> {
            if (minecraft != null && minecraft.player != null) {
                long lastSeen = contact.getLastSeen();
                String lastSeenStr = lastSeen > 0
                    ? new java.text.SimpleDateFormat("dd.MM.yyyy HH:mm").format(new Date(lastSeen))
                    : de.rolandsw.schedulemc.util.Tx.s("Unknown");
                minecraft.player.sendSystemMessage(de.rolandsw.schedulemc.util.Tx.c("§b%s§r - Last seen: §e%s", contact.getName(), lastSeenStr));
            }
        }, UiButton.Style.NORMAL));

        // Option 3: Zu Favoriten hinzufügen
        addRenderableWidget(new UiButton(leftPos + 20, buttonY + 56, buttonWidth, 24, Component.translatable("gui.app.contact.favorite"), button -> {
            if (minecraft != null && minecraft.player != null) {
                boolean added = favorites.add(contact.getUuid());
                if (added) {
                    minecraft.player.sendSystemMessage(de.rolandsw.schedulemc.util.Tx.c("§a%s added to favorites.", contact.getName()));
                } else {
                    favorites.remove(contact.getUuid());
                    minecraft.player.sendSystemMessage(de.rolandsw.schedulemc.util.Tx.c("§e%s removed from favorites.", contact.getName()));
                }
            }
        }, UiButton.Style.NORMAL));

        // Zurück-Button
        addRenderableWidget(new UiButton(leftPos + 8, topPos + HEIGHT - 23, 70, 18, Component.translatable("gui.common.back"), button -> {
            if (minecraft != null) {
                minecraft.setScreen(parentScreen);
            }
        }, UiButton.Style.NORMAL));
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(guiGraphics);

        PhoneScreen.chrome(guiGraphics, this.font, leftPos, topPos, cachedDetailTitle);

        // Profile section
        int profileY = topPos + 50;

        // Large profile picture
        int headSize = 64;
        int headX = leftPos + (WIDTH - headSize) / 2;
        HeadRenderer.renderPlayerHead(guiGraphics, headX, profileY, headSize, contact.getUuid());

        // Name
        int nameY = profileY + headSize + 10;
        guiGraphics.drawCenteredString(this.font, "§l" + contact.getName(),
            leftPos + WIDTH / 2, nameY, UiTheme.TEXT);

        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        // Block E key (inventory key - 69) from closing the screen
        return keyCode == 69 || super.keyPressed(keyCode, scanCode, modifiers); // Block E key (GLFW_KEY_E)
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
