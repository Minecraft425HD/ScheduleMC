package de.rolandsw.schedulemc.messaging;

import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;

public class Conversation {
    private static final int MAX_MESSAGES = 200;
    /** Gemeinsam fuer alle Unterhaltungen: eine Aenderung bekommt immer eine neue, groessere Nummer. */
    private static final AtomicLong REVISIONS = new AtomicLong();
    private volatile long revision = REVISIONS.incrementAndGet();

    private final UUID participantUUID;
    private final String participantName;
    private final boolean isPlayerParticipant;
    private final List<Message> messages;
    private volatile long lastMessageTime;
    private final AtomicLong lastReadTime = new AtomicLong(0);
    private int reputation; // -100 bis 100, nur für NPC-Konversationen relevant

    public Conversation(UUID participantUUID, String participantName, boolean isPlayerParticipant) {
        this.participantUUID = participantUUID;
        this.participantName = participantName;
        this.isPlayerParticipant = isPlayerParticipant;
        this.messages = new CopyOnWriteArrayList<>();
        this.lastMessageTime = System.currentTimeMillis();
        this.reputation = 0; // Anfänger-Reputation
    }

    public void addMessage(Message message) {
        messages.add(message);
        lastMessageTime = message.getTimestamp();
        touch();
        // Cap bei MAX_MESSAGES um unbegrenztes Wachstum zu verhindern
        while (messages.size() > MAX_MESSAGES) {
            messages.remove(0);
        }
    }

    /** Client sync: replaces the content in place so open chat screens keep their reference. */
    public void replaceMessages(List<Message> newMessages, long lastMessageTime, int reputation, long serverLastRead) {
        messages.clear();
        messages.addAll(newMessages);
        this.lastMessageTime = lastMessageTime;
        this.reputation = Math.max(-100, Math.min(100, reputation));
        // keep a local "read" that the server has not confirmed yet
        lastReadTime.accumulateAndGet(serverLastRead, Math::max);
        touch();
    }

    public UUID getParticipantUUID() {
        return participantUUID;
    }

    public String getParticipantName() {
        return participantName;
    }

    public boolean isPlayerParticipant() {
        return isPlayerParticipant;
    }

    public List<Message> getMessages() {
        return Collections.unmodifiableList(messages);
    }

    public long getLastMessageTime() {
        return lastMessageTime;
    }

    public Message getLastMessage() {
        return messages.isEmpty() ? null : messages.get(messages.size() - 1);
    }

    public String getPreviewText() {
        Message lastMsg = getLastMessage();
        if (lastMsg == null) {
            return de.rolandsw.schedulemc.util.Tx.s("No messages");
        }
        String content = lastMsg.getContent();
        return content.length() > 30 ? content.substring(0, 27) + "..." : content;
    }

    public int getReputation() {
        return reputation;
    }

    public void setReputation(int reputation) {
        this.reputation = Math.max(-100, Math.min(100, reputation));
        touch();
    }

    public int getUnreadCount() {
        long readTime = lastReadTime.get();
        return (int) messages.stream().filter(m -> m.getTimestamp() > readTime).count();
    }

    /** Marks everything up to the newest message as read (message timestamps are server time). */
    public void markAsRead() {
        Message last = getLastMessage();
        if (last != null && last.getTimestamp() > lastReadTime.get()) {
            lastReadTime.accumulateAndGet(last.getTimestamp(), Math::max);
            touch();
        }
    }

    public long getLastReadTime() {
        return lastReadTime.get();
    }

    public void setLastReadTime(long time) {
        lastReadTime.set(time);
        touch();
    }

    /** Changes with every change of this conversation; used to sync only what changed. */
    long getRevision() {
        return revision;
    }

    private void touch() {
        revision = REVISIONS.incrementAndGet();
    }

    public int getMessageCount() {
        return messages.size();
    }
}
