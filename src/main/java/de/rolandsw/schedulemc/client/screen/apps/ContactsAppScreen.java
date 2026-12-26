package de.rolandsw.schedulemc.client.screen.apps;

import de.rolandsw.schedulemc.client.screen.phone.PhoneScreen;
import de.rolandsw.schedulemc.messaging.HeadRenderer;
import de.rolandsw.schedulemc.player.PlayerTracker;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.List;

/**
 * Kontakte App - Shows all players who have ever joined the server
 */
@OnlyIn(Dist.CLIENT)
public class ContactsAppScreen extends PhoneScreen {

    private static final int CONTACT_ITEM_HEIGHT = 32;
    private List<PlayerTracker.PlayerContact> contacts;
    private String cachedNoContacts;

    public ContactsAppScreen(Screen parent) {
        super(Component.translatable("gui.app.contacts.title"), parent);
    }

    @Override
    protected void init() {
        super.init();


        // Cache translated strings to avoid per-frame allocations
        this.cachedNoContacts = Component.translatable("gui.app.contacts.no_contacts").getString();

        // Load all player contacts, excluding the current player
        contacts = PlayerTracker.getAllContacts();
        if (minecraft != null && minecraft.player != null) {
            contacts.removeIf(contact -> contact.getUuid().equals(minecraft.player.getUUID()));
        }
    }

    @Override
    protected int renderContent(GuiGraphics g, int y, int mouseX, int mouseY) {
        if (contacts == null || contacts.isEmpty()) {
            return note(g, y, Component.literal(cachedNoContacts));
        }
        for (int i = 0; i < contacts.size(); i++) {
            PlayerTracker.PlayerContact contact = contacts.get(i);
            int itemY = y + 4 + i * CONTACT_ITEM_HEIGHT;
            row(g, itemY, CONTACT_ITEM_HEIGHT, leftPos + 40, contact.getName(), "", "›", mouseX, mouseY);
            HeadRenderer.renderPlayerHead(g, leftPos + 10, itemY + 4, 22, contact.getUuid());
        }
        return contacts.size() * CONTACT_ITEM_HEIGHT + 4;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && contacts != null && inContent(mouseX, mouseY)) { // Left click
            int contentY = contentTop() - scroll() + 4;

            for (int i = 0; i < contacts.size(); i++) {
                int itemY = contentY + (i * CONTACT_ITEM_HEIGHT);
                int itemX = leftPos;
                int itemWidth = WIDTH;

                if (mouseX >= itemX && mouseX <= itemX + itemWidth &&
                    mouseY >= itemY && mouseY <= itemY + CONTACT_ITEM_HEIGHT) {

                    // Open contact detail screen
                    if (minecraft != null) {
                        minecraft.setScreen(new ContactDetailScreen(this, contacts.get(i)));
                    }
                    return true;
                }
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }
}
