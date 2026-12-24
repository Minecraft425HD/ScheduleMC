package de.rolandsw.schedulemc.client.screen.apps;

import de.rolandsw.schedulemc.client.gui.theme.UiButton;
import de.rolandsw.schedulemc.client.gui.theme.UiTheme;
import de.rolandsw.schedulemc.messaging.Conversation;
import de.rolandsw.schedulemc.messaging.HeadRenderer;
import de.rolandsw.schedulemc.messaging.Message;
import de.rolandsw.schedulemc.messaging.network.MessageNetworkHandler;
import de.rolandsw.schedulemc.messaging.network.SendMessagePacket;
import de.rolandsw.schedulemc.messaging.network.DialogueStatePacket;
import de.rolandsw.schedulemc.npc.network.NPCNetworkHandler;
import de.rolandsw.schedulemc.npc.network.SelectDialogueOptionPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * WhatsApp-style NPC/Player chat screen — Design C (Modernes Overlay).
 *
 * HEIGHT is fixed at 232px so the window fits the smallest scaled screen (240px).  topPos is centred
 * vertically so the panel never falls off-screen.
 *
 * NPC layout (Y relative to topPos):
 *   0 – 40  : green header  (← clickable for back)
 *  45 – 154 : scrollable message history (110px)
 * 155 – 156 : teal divider
 * 157 – 238 : dark overlay with ≤4 dialogue-option buttons (3 + "more" page button when there are more)
 *
 * Player layout:
 *   0 – 40  : green header
 *  45 – 154 : scrollable message history (110px)
 * 162 – 181 : EditBox (130px) + Send button (45px) on the same row
 * 188 – 205 : Back button
 */
@OnlyIn(Dist.CLIENT)
public class ChatScreen extends Screen {

    private final Screen parentScreen;
    private final Conversation conversation;
    /** Entity ID of NPC for dialogue packets, or -1 for player chats. */
    private final int npcEntityId;

    // ── Layout constants ─────────────────────────────────────
    private static final int WIDTH                = 220;
    private static final int HEIGHT               = 232;
    private static final int HEADER_H             = 40;
    private static final int MESSAGES_TOP         = 45;   // = HEADER_H + 5
    private static final int MESSAGES_H           = 107;
    private static final int OVERLAY_START        = 152;  // = MESSAGES_TOP + MESSAGES_H
    private static final int MAX_DIALOGUE_BUTTONS = 4;
    private static final int BTN_HEIGHT           = 16;
    private static final int BTN_SPACING          = 19;   // BTN_HEIGHT + 3px gap
    /** Minimum gap (px) between consecutive message bubbles. */
    private static final int MSG_GAP              = 3;
    /** Padding inside each message bubble. */
    private static final int MSG_PADDING          = 8;

    // ── Instance state ────────────────────────────────────────
    private int leftPos;
    private int topPos;
    /** Scroll offset in pixels (0 = bottom-most messages visible). */
    private int scrollOffset = 0;
    private EditBox messageInput;

    /** Dialogue option buttons (NPC chat, filled via handleDialogueState). */
    private final List<Button> dialogueButtons = new ArrayList<>();
    private final String[] dialogueOptionIds   = new String[MAX_DIALOGUE_BUTTONS];
    private final String[] dialogueOptionTexts = new String[MAX_DIALOGUE_BUTTONS];
    /**
     * Last known options — persisted so init() (called on resize/fullscreen
     * toggle) can restore button state without a server round-trip.
     */
    private List<DialogueStatePacket.OptionEntry> lastDialogueOptions = new ArrayList<>();
    /** Current page when there are more options than buttons (3 options + "more" button per page). */
    private int dialoguePage = 0;
    /** True while the last button slot acts as the "more options" page switcher. */
    private boolean dialoguePaged = false;

    // ── Per-frame caches ──────────────────────────────────────
    private String cachedOnlineStr;
    private String cachedNoMessagesStr;
    private String cachedNowStr;
    private final Map<String, List<String>> wrappedTextCache = new ConcurrentHashMap<>();
    private long renderFrameTime;

    // ─────────────────────────────────────────────────────────
    // CONSTRUCTORS
    // ─────────────────────────────────────────────────────────

    public ChatScreen(Screen parent, Conversation conversation) {
        this(parent, conversation, -1);
    }

    public ChatScreen(Screen parent, Conversation conversation, int npcEntityId) {
        super(Component.translatable("gui.app.chat.title"));
        this.parentScreen = parent;
        this.conversation = conversation;
        this.npcEntityId  = npcEntityId;
    }

    public UUID getParticipantUUID() {
        return conversation.getParticipantUUID();
    }

    // ─────────────────────────────────────────────────────────
    // INIT  (called on first open AND on every resize)
    // ─────────────────────────────────────────────────────────

    @Override
    protected void init() {
        super.init();

        this.leftPos = (this.width - WIDTH) / 2;
        // Centre vertically so the panel never falls off-screen
        this.topPos  = Math.max(2, (this.height - HEIGHT) / 2);

        this.cachedOnlineStr    = Component.translatable("gui.app.chat.online").getString();
        this.cachedNoMessagesStr = Component.translatable("gui.app.chat.no_messages").getString();
        this.cachedNowStr       = Component.translatable("gui.app.chat.now").getString();

        if (!conversation.isPlayerParticipant()) {
            // ── NPC chat: up to 3 dialogue option buttons in overlay ─────
            dialogueButtons.clear();
            int buttonBaseY = topPos + OVERLAY_START + 2;
            for (int i = 0; i < MAX_DIALOGUE_BUTTONS; i++) {
                final int idx = i;
                Button btn = new UiButton(leftPos + 8, buttonBaseY + idx * BTN_SPACING, WIDTH - 16, BTN_HEIGHT, Component.empty(), b -> {
                    if (dialoguePaged && idx == MAX_DIALOGUE_BUTTONS - 1) {
                        dialoguePage++;
                        applyDialogueOptions(lastDialogueOptions);
                        return;
                    }
                    if (dialogueOptionIds[idx] != null && npcEntityId != -1) {
                        NPCNetworkHandler.sendToServer(new SelectDialogueOptionPacket(
                            npcEntityId, dialogueOptionIds[idx], dialogueOptionTexts[idx]));
                    }
                }, UiButton.Style.NORMAL);
                btn.visible = false;
                dialogueButtons.add(btn);
                addRenderableWidget(btn);
            }
            // Restore state lost during resize / fullscreen toggle
            if (!lastDialogueOptions.isEmpty()) {
                applyDialogueOptions(lastDialogueOptions);
            }
            // Back via ← in header (see mouseClicked) — no extra button needed

        } else {
            // ── Player chat: input row + back button ─────────────────────
            messageInput = new EditBox(this.font,
                leftPos + 8, topPos + 180, 150, 20,
                Component.translatable("gui.app.chat.message_hint"));
            messageInput.setMaxLength(100);
            addRenderableWidget(messageInput);

            addRenderableWidget(new UiButton(leftPos + 162, topPos + 180, 50, 20,
                Component.translatable("gui.app.chat.send"), b -> {
                    if (messageInput != null && !messageInput.getValue().isEmpty()) {
                        sendMessage(messageInput.getValue());
                        messageInput.setValue("");
                    }
                }, UiButton.Style.PRIMARY));

            addRenderableWidget(new UiButton(leftPos + 8, topPos + HEIGHT - 23, 70, 18,
                Component.translatable("gui.common.back"), b -> {
                    if (minecraft != null) minecraft.setScreen(parentScreen);
                }, UiButton.Style.NORMAL));
        }
    }

    // ─────────────────────────────────────────────────────────
    // DIALOGUE STATE  (called by DialogueStatePacket handler)
    // ─────────────────────────────────────────────────────────

    public void handleDialogueState(List<DialogueStatePacket.OptionEntry> options) {
        lastDialogueOptions = new ArrayList<>(options); // persist for resize
        dialoguePage = 0;
        applyDialogueOptions(options);
    }

    private void applyDialogueOptions(List<DialogueStatePacket.OptionEntry> options) {
        for (int i = 0; i < dialogueButtons.size(); i++) {
            dialogueButtons.get(i).visible = false;
            dialogueOptionIds[i]   = null;
            dialogueOptionTexts[i] = null;
        }
        dialoguePaged = options.size() > MAX_DIALOGUE_BUTTONS;
        int perPage = dialoguePaged ? MAX_DIALOGUE_BUTTONS - 1 : MAX_DIALOGUE_BUTTONS;
        int pages = Math.max(1, (options.size() + perPage - 1) / perPage);
        if (dialoguePage >= pages) dialoguePage = 0;
        int first = dialoguePage * perPage;
        int count = Math.min(perPage, options.size() - first);
        for (int i = 0; i < count; i++) {
            DialogueStatePacket.OptionEntry e = options.get(first + i);
            dialogueOptionIds[i]   = e.id();
            dialogueOptionTexts[i] = e.text();
            Button btn = dialogueButtons.get(i);
            btn.setMessage(Component.literal(e.text()));
            btn.visible = true;
        }
        if (dialoguePaged) {
            Button more = dialogueButtons.get(MAX_DIALOGUE_BUTTONS - 1);
            more.setMessage(Component.translatable("gui.app.chat.more_options", dialoguePage + 1, pages));
            more.visible = true;
        }
    }

    // ─────────────────────────────────────────────────────────
    // RENDER
    // ─────────────────────────────────────────────────────────

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);

        UiTheme.frame(g, leftPos, topPos, WIDTH, HEIGHT);
        g.fill(leftPos, topPos, leftPos + WIDTH, topPos + HEADER_H, UiTheme.SURFACE);
        g.fill(leftPos, topPos + HEADER_H, leftPos + WIDTH, topPos + HEADER_H + 1, UiTheme.LINE);

        // ← back arrow  (interactive — see mouseClicked)
        g.drawString(this.font, "←", leftPos + 8, topPos + 14, 0xFFFFFFFF, false);

        // Profile picture
        int headX = leftPos + 25;
        int headY = topPos + 6;
        HeadRenderer.renderPlayerHead(g, headX, headY, 28, (ResourceLocation) null);

        // Name + online status
        g.drawString(this.font, conversation.getParticipantName(),
            headX + 36, topPos + 12, 0xFFFFFFFF, false);
        g.drawString(this.font, cachedOnlineStr,
            headX + 36, topPos + 24, UiTheme.MUTED, false);

        this.renderFrameTime = de.rolandsw.schedulemc.messaging.MessageManager.serverNow();

        // Messages
        renderMessages(g, topPos + MESSAGES_TOP, MESSAGES_H);

        if (!conversation.isPlayerParticipant()) {
            g.fill(leftPos, topPos + OVERLAY_START, leftPos + WIDTH, topPos + OVERLAY_START + 1, UiTheme.LINE);
        }

        super.render(g, mouseX, mouseY, partialTick);
    }

    // ─────────────────────────────────────────────────────────
    // MESSAGE RENDERING  (variable-height bubbles, no overlap)
    // ─────────────────────────────────────────────────────────

    private void renderMessages(GuiGraphics g, int startY, int areaHeight) {
        List<Message> messages = conversation.getMessages();
        if (messages.isEmpty()) {
            g.drawCenteredString(this.font, cachedNoMessagesStr,
                leftPos + WIDTH / 2, startY + 20, 0xFFFFFF);
            return;
        }

        // Scissor-clip to the message area so bubbles never bleed into the
        // header above or the NPC overlay panel below.
        g.enableScissor(leftPos, startY, leftPos + WIDTH, startY + areaHeight);

        // Render newest-first from the bottom of the area upwards.
        // Each message's bubble height is calculated on-the-fly so there
        // is never any overlap regardless of text length.
        int y = startY + areaHeight + scrollOffset;
        for (int i = messages.size() - 1; i >= 0; i--) {
            Message msg = messages.get(i);
            int bubbleH = bubbleHeight(msg.getContent());
            y -= bubbleH + MSG_GAP;
            if (y + bubbleH >= startY && y <= startY + areaHeight) {
                renderMessage(g, msg, y, startY, startY + areaHeight);
            }
            if (y < startY - bubbleH) break; // no more visible messages above
        }

        g.disableScissor();
    }

    /** Height in pixels of the bubble for the given message text. */
    private int bubbleHeight(String content) {
        List<String> lines = wrappedTextCache.computeIfAbsent(
            content, k -> wrapText(k, WIDTH - 70 - MSG_PADDING * 2));
        return lines.size() * 10 + MSG_PADDING * 2 + 6;
    }

    private void renderMessage(GuiGraphics g, Message message,
                               int y, int clipTop, int clipBottom) {
        // Clip bubbles that are partially scrolled out of the area
        if (y + bubbleHeight(message.getContent()) <= clipTop || y >= clipBottom) return;

        boolean mine = minecraft != null && minecraft.player != null
            && message.getSenderUUID().equals(minecraft.player.getUUID());

        String content = message.getContent();
        List<String> lines = wrappedTextCache.computeIfAbsent(
            content, k -> wrapText(k, WIDTH - 70 - MSG_PADDING * 2));

        int maxLineW = 0;
        for (String l : lines) maxLineW = Math.max(maxLineW, this.font.width(l));

        int padding   = MSG_PADDING;
        int msgWidth  = Math.min(WIDTH - 70, maxLineW + padding * 2 + 20);
        int msgHeight = lines.size() * 10 + padding * 2 + 6;

        String timeStr = getMessageTime(message.getTimestamp());
        int timeW      = this.font.width(timeStr);

        if (mine) {
            int msgX = leftPos + WIDTH - msgWidth - 8;
            drawRoundedBubble(g, msgX, y, msgWidth, msgHeight, 0xFF2F4A3A);
            for (int i = 0; i < lines.size(); i++)
                g.drawString(this.font, lines.get(i),
                    msgX + padding, y + padding + i * 10, UiTheme.TEXT, false);
            g.drawString(this.font, timeStr,
                msgX + msgWidth - timeW - padding, y + msgHeight - 10, UiTheme.MUTED, false);
        } else {
            int msgX = leftPos + 8;
            drawRoundedBubble(g, msgX, y, msgWidth, msgHeight, UiTheme.SURFACE);
            for (int i = 0; i < lines.size(); i++)
                g.drawString(this.font, lines.get(i),
                    msgX + padding, y + padding + i * 10, UiTheme.TEXT, false);
            g.drawString(this.font, timeStr,
                msgX + msgWidth - timeW - padding, y + msgHeight - 10, UiTheme.MUTED, false);
        }
    }

    private void drawRoundedBubble(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x + 2, y,     x + w - 2, y + h,     color);
        g.fill(x,     y + 2, x + w,     y + h - 2, color);
        g.fill(x + 1, y + 1, x + 2,     y + 2,     color);
        g.fill(x + w - 2, y + 1, x + w - 1, y + 2, color);
        g.fill(x + 1, y + h - 2, x + 2,     y + h - 1, color);
        g.fill(x + w - 2, y + h - 2, x + w - 1, y + h - 1, color);
    }

    // ─────────────────────────────────────────────────────────
    // INPUT HANDLING
    // ─────────────────────────────────────────────────────────

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        // Header ← zone: navigate back
        if (mx >= leftPos + 4 && mx <= leftPos + 24
            && my >= topPos + 8 && my <= topPos + 28) {
            if (minecraft != null) minecraft.setScreen(parentScreen);
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        // Compute total pixel height of all messages
        int totalH = 0;
        for (Message m : conversation.getMessages()) {
            totalH += bubbleHeight(m.getContent()) + MSG_GAP;
        }
        if (totalH > MESSAGES_H) {
            scrollOffset += (int) (delta * 12);
            scrollOffset = Math.max(0, Math.min(scrollOffset, totalH - MESSAGES_H));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 264 || keyCode == 265) { // NOPMD
            return true;
        }

        return keyCode == 69 || super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void tick() {
        super.tick();
        markRead();
    }

    /** The open chat counts as read; the server stores it so it survives restarts. */
    private void markRead() {
        if (conversation.getUnreadCount() > 0) {
            conversation.markAsRead();
            MessageNetworkHandler.sendToServer(
                new de.rolandsw.schedulemc.messaging.network.MarkConversationReadPacket(conversation.getParticipantUUID()));
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ─────────────────────────────────────────────────────────
    // HELPERS
    // ─────────────────────────────────────────────────────────

    private void sendMessage(String content) {
        if (minecraft != null && minecraft.player != null) {
            MessageNetworkHandler.sendToServer(new SendMessagePacket(
                conversation.getParticipantUUID(),
                conversation.getParticipantName(),
                conversation.isPlayerParticipant(),
                content));
        }
    }

    private String getMessageTime(long timestamp) {
        long diff    = renderFrameTime - timestamp;
        long seconds = diff / 1000;
        long minutes = seconds / 60;
        long hours   = minutes / 60;
        if (hours >= 24) return (hours / 24) + "d";
        if (hours > 0)   return hours + "h";
        if (minutes > 0) return minutes + "m";
        return cachedNowStr;
    }

    private List<String> wrapText(String text, int maxWidth) {
        List<String> lines = new ArrayList<>();
        String[] words = text.split(" ");
        StringBuilder cur = new StringBuilder();
        for (String word : words) {
            String test = cur.length() == 0 ? word : cur + " " + word;
            if (this.font.width(test) <= maxWidth) {
                if (cur.length() > 0) cur.append(' ');
                cur.append(word);
            } else {
                if (cur.length() > 0) { lines.add(cur.toString()); cur = new StringBuilder(word); }
                else                  { lines.add(word); }
            }
        }
        if (cur.length() > 0) lines.add(cur.toString());
        // Ueberlange Woerter umbrechen, damit die Blase nicht aus dem Fenster ragt
        List<String> fitted = new ArrayList<>();
        for (String line : lines) {
            while (this.font.width(line) > maxWidth) {
                String head = this.font.plainSubstrByWidth(line, maxWidth);
                if (head.isEmpty()) break;
                fitted.add(head);
                line = line.substring(head.length());
            }
            fitted.add(line);
        }
        return fitted.isEmpty() ? List.of(text) : fitted;
    }
}
