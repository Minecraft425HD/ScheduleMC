package de.rolandsw.schedulemc.client.screen.apps;

import de.rolandsw.schedulemc.client.gui.theme.UiTheme;
import de.rolandsw.schedulemc.client.screen.phone.PhoneScreen;
import de.rolandsw.schedulemc.messaging.Conversation;
import de.rolandsw.schedulemc.messaging.HeadRenderer;
import de.rolandsw.schedulemc.messaging.MessageManager;
import de.rolandsw.schedulemc.npc.network.NPCNetworkHandler;
import de.rolandsw.schedulemc.npc.network.StartDialoguePacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.List;

/**
 * Nachrichten App - chat list
 */
@OnlyIn(Dist.CLIENT)
public class MessagesAppScreen extends PhoneScreen {

    private static final int CHAT_ITEM_HEIGHT = 32;
    private List<Conversation> conversations;

    // PERFORMANCE: Cache static strings and per-frame timestamp
    private String cachedNoChatsStr;
    private String cachedTapPlayerLine1;
    private String cachedTapPlayerLine2;
    private String cachedNowStr;
    private long renderFrameTime;

    public MessagesAppScreen(Screen parent) {
        super(Component.translatable("gui.app.messages.title"), parent);
    }

    @Override
    protected void init() {
        super.init();


        // Load conversations
        if (minecraft != null && minecraft.player != null) {
            conversations = MessageManager.getConversations(minecraft.player.getUUID());
        }

        // PERFORMANCE: Cache static translatable strings once in init()
        cachedNoChatsStr = Component.translatable("gui.app.messages.no_chats").getString();
        cachedTapPlayerLine1 = Component.translatable("gui.app.messages.tap_player_line1").getString();
        cachedTapPlayerLine2 = Component.translatable("gui.app.messages.tap_player_line2").getString();
        cachedNowStr = Component.translatable("gui.app.chat.now").getString();
    }

    @Override
    protected int renderContent(GuiGraphics g, int y, int mouseX, int mouseY) {
        if (conversations == null || conversations.isEmpty()) {
            return note(g, y, Component.literal(cachedNoChatsStr + " " + cachedTapPlayerLine1 + " " + cachedTapPlayerLine2));
        }
        renderFrameTime = MessageManager.serverNow();
        for (int i = 0; i < conversations.size(); i++) {
            Conversation conversation = conversations.get(i);
            int itemY = y + 4 + i * CHAT_ITEM_HEIGHT;
            int unread = conversation.getUnreadCount();
            String right = getTimeString(conversation.getLastMessageTime());
            row(g, itemY, CHAT_ITEM_HEIGHT, leftPos + 40, conversation.getParticipantName(),
                conversation.getPreviewText(), right, mouseX, mouseY);
            HeadRenderer.renderPlayerHead(g, leftPos + 10, itemY + 4, 22, (ResourceLocation) null);
            if (unread > 0) {
                g.fill(leftPos + 28, itemY + 2, leftPos + 36, itemY + 10, UiTheme.GREEN);
            }
        }
        return conversations.size() * CHAT_ITEM_HEIGHT + 4;
    }

    private String getTimeString(long timestamp) {
        long minutes = (renderFrameTime - timestamp) / 60000;
        if (minutes >= 1440) {
            return (minutes / 1440) + "d";
        }
        if (minutes >= 60) {
            return (minutes / 60) + "h";
        }
        return minutes > 0 ? minutes + "m" : cachedNowStr;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && conversations != null && inContent(mouseX, mouseY)) { // Left click
            int contentY = contentTop() - scroll() + 4;

            for (int i = 0; i < conversations.size(); i++) {
                int itemY = contentY + (i * CHAT_ITEM_HEIGHT);
                int itemX = leftPos;
                int itemWidth = WIDTH;

                if (mouseX >= itemX && mouseX <= itemX + itemWidth &&
                    mouseY >= itemY && mouseY <= itemY + CHAT_ITEM_HEIGHT) {

                    if (minecraft != null) {
                        Conversation conv = conversations.get(i);
                        // For NPC conversations, find the entity by UUID so we can
                        // send StartDialoguePacket and show dialogue option buttons.
                        if (!conv.isPlayerParticipant() && minecraft.level != null) {
                            Entity npcEntity = null;
                            for (Entity e : minecraft.level.entitiesForRendering()) {
                                if (e.getUUID().equals(conv.getParticipantUUID())) {
                                    npcEntity = e;
                                    break;
                                }
                            }
                            if (npcEntity != null) {
                                NPCNetworkHandler.sendToServer(
                                    new StartDialoguePacket(npcEntity.getId()));
                                minecraft.setScreen(
                                    new ChatScreen(this, conv, npcEntity.getId()));
                            } else {
                                // NPC out of range — open history-only chat
                                minecraft.setScreen(new ChatScreen(this, conv));
                            }
                        } else {
                            minecraft.setScreen(new ChatScreen(this, conv));
                        }
                    }
                    return true;
                }
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }
}
