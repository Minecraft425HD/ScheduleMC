package de.rolandsw.schedulemc.region;

import de.rolandsw.schedulemc.region.network.PlotSyncPacket;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PlotSyncTest {

    @AfterEach
    void cleanup() {
        PlotManager.clearAllPlots();
    }

    @Test
    void snapshotKeepsRentInformationAndSurvivesCompression() throws IOException {
        UUID owner = UUID.randomUUID();
        UUID renter = UUID.randomUUID();
        PlotRegion plot = new PlotRegion("plot_sync_1", new BlockPos(0, 0, 0), new BlockPos(10, 10, 10), 100);
        plot.setOwner(owner, "Owner");
        plot.setForRent(true);
        plot.setRentPricePerDay(25);
        plot.setRenterUUID(renter.toString());
        plot.setRentEndTime(System.currentTimeMillis() + 86_400_000L);

        byte[] data = PlotSyncPacket.compress(PlotManager.toSnapshotJson(List.of(plot)));
        PlotManager.clearAllPlots();
        PlotManager.applyClientSnapshot(PlotSyncPacket.decompress(data));

        PlotRegion received = PlotManager.getPlotAt(new BlockPos(5, 5, 5));
        assertNotNull(received);
        assertEquals("plot_sync_1", received.getPlotId());
        assertEquals(renter.toString(), received.getRenterUUID());
        assertTrue(received.isRented());
        assertEquals(25, received.getRentPricePerDay());
    }

    @Test
    void applyingASnapshotReplacesOldClientData() {
        PlotRegion old = new PlotRegion("plot_old", new BlockPos(100, 0, 100), new BlockPos(110, 10, 110), 1);
        PlotManager.applyClientSnapshot(PlotManager.toSnapshotJson(List.of(old)));
        assertNotNull(PlotManager.getPlotAt(new BlockPos(105, 5, 105)));

        PlotRegion fresh = new PlotRegion("plot_new", new BlockPos(0, 0, 0), new BlockPos(5, 5, 5), 1);
        PlotManager.applyClientSnapshot(PlotManager.toSnapshotJson(List.of(fresh)));
        assertNull(PlotManager.getPlotAt(new BlockPos(105, 5, 105)));
        assertNotNull(PlotManager.getPlotAt(new BlockPos(1, 1, 1)));
    }

    @Test
    void utilityBillsAndAutoPaySurviveTheSync() {
        UUID owner = UUID.randomUUID();
        PlotRegion plot = new PlotRegion("plot_util_1", new BlockPos(0, 0, 0), new BlockPos(10, 10, 10), 100);
        plot.setOwner(owner, "Owner");
        PlotManager.addPlot(plot);
        de.rolandsw.schedulemc.utility.PlotUtilityManager.setAutoPayForOwner(owner, true);
        var data = de.rolandsw.schedulemc.utility.PlotUtilityManager.getPlotData("plot_util_1").orElseThrow();
        data.accrueDailyBill(42.5, 10.0, 200.0, 2);

        String json = de.rolandsw.schedulemc.utility.PlotUtilityManager.toSnapshotJson(List.of("plot_util_1", "unknown"));
        de.rolandsw.schedulemc.utility.PlotUtilityManager.resetForNewWorld();
        assertTrue(de.rolandsw.schedulemc.utility.PlotUtilityManager.getPlotData("plot_util_1").isEmpty());

        de.rolandsw.schedulemc.utility.PlotUtilityManager.applyClientSnapshot(json);
        var received = de.rolandsw.schedulemc.utility.PlotUtilityManager.getPlotData("plot_util_1").orElseThrow();
        assertEquals(42.5, received.getOutstandingBill(), 1e-9);
        assertEquals(2, received.getUnpaidDays());
        assertTrue(received.isAutoPayEnabled());
        assertTrue(de.rolandsw.schedulemc.utility.PlotUtilityManager.getPlotData("unknown").isEmpty());
        assertTrue(de.rolandsw.schedulemc.utility.PlotUtilityManager.isAutoPayEnabledForOwner(owner));
        de.rolandsw.schedulemc.utility.PlotUtilityManager.resetForNewWorld();
    }

    @Test
    void towingYardSummaryAndMembershipSurviveTheSync() {
        String yards = "{\"yard_far\":[3,10],\"yard_full\":[0,4]}";
        de.rolandsw.schedulemc.towing.TowingYardManager.applyClientSummary(yards);
        assertEquals(2, de.rolandsw.schedulemc.towing.TowingYardManager.getAllTowingYards().size());
        assertEquals(3, de.rolandsw.schedulemc.towing.TowingYardManager.countFreeSpots("yard_far"));
        assertEquals(10, de.rolandsw.schedulemc.towing.TowingYardManager.countTotalSpots("yard_far"));
        assertEquals(0, de.rolandsw.schedulemc.towing.TowingYardManager.countFreeSpots("yard_full"));
        assertEquals(0, de.rolandsw.schedulemc.towing.TowingYardManager.countFreeSpots("unknown"));
        de.rolandsw.schedulemc.towing.TowingYardManager.resetForNewWorld();
        assertTrue(de.rolandsw.schedulemc.towing.TowingYardManager.getAllTowingYards().isEmpty());

        UUID player = UUID.randomUUID();
        var membership = de.rolandsw.schedulemc.towing.MembershipManager.getMembership(player);
        membership.setTier(de.rolandsw.schedulemc.towing.MembershipTier.values()[1]);
        membership.setTowsThisPeriod(2);
        String json = de.rolandsw.schedulemc.towing.MembershipManager.toSnapshotJson(player);
        de.rolandsw.schedulemc.towing.MembershipManager.resetForNewWorld();

        de.rolandsw.schedulemc.towing.MembershipManager.applyClientSnapshot(player, json);
        var received = de.rolandsw.schedulemc.towing.MembershipManager.getMembership(player);
        assertEquals(de.rolandsw.schedulemc.towing.MembershipTier.values()[1], received.getTier());
        assertEquals(2, received.getTowsThisPeriod());
        assertEquals(membership.isActive(), received.isActive());
        assertEquals(membership.getNextPaymentDate(), received.getNextPaymentDate(), 2000);
        de.rolandsw.schedulemc.towing.MembershipManager.resetForNewWorld();
    }

    @Test
    void messagesAndContactsSurviveTheSyncAndUpdateOpenChatsInPlace() throws IOException {
        UUID me = UUID.randomUUID();
        UUID friend = UUID.randomUUID();
        de.rolandsw.schedulemc.messaging.MessageManager.sendMessage(me, "Me", true, friend, "Friend", true, "hello");
        de.rolandsw.schedulemc.messaging.MessageManager.sendMessage(friend, "Friend", true, me, "Me", true, "hi back");
        de.rolandsw.schedulemc.player.PlayerTracker.registerPlayer(friend, "Friend");
        String messages = de.rolandsw.schedulemc.messaging.MessageManager.toSnapshotJson(me);
        String contacts = de.rolandsw.schedulemc.player.PlayerTracker.toSnapshotJson();
        long expectedTime = de.rolandsw.schedulemc.messaging.MessageManager.getConversation(me, friend).getLastMessageTime();

        de.rolandsw.schedulemc.messaging.MessageManager.resetForNewWorld();
        de.rolandsw.schedulemc.player.PlayerTracker.resetForNewWorld();
        // an open chat screen holds this (still empty) local conversation
        var open = de.rolandsw.schedulemc.messaging.MessageManager.getOrCreateConversation(me, friend, "Friend", true);

        de.rolandsw.schedulemc.messaging.MessageManager.applyClientSnapshot(me,
            PlotSyncPacket.decompress(PlotSyncPacket.compress(messages)));
        de.rolandsw.schedulemc.player.PlayerTracker.applyClientSnapshot(contacts);

        assertSame(open, de.rolandsw.schedulemc.messaging.MessageManager.getConversation(me, friend));
        assertEquals(2, open.getMessageCount());
        assertEquals("hi back", open.getLastMessage().getContent());
        assertEquals(expectedTime, open.getLastMessageTime());
        assertEquals(1, de.rolandsw.schedulemc.player.PlayerTracker.getAllContacts().size());
        assertEquals("Friend", de.rolandsw.schedulemc.player.PlayerTracker.getContact(friend).getName());

        // a conversation removed on the server disappears, a newly empty local one stays
        var empty = de.rolandsw.schedulemc.messaging.MessageManager.getOrCreateConversation(me, UUID.randomUUID(), "New", true);
        de.rolandsw.schedulemc.messaging.MessageManager.applyClientSnapshot(me, "[]");
        assertNull(de.rolandsw.schedulemc.messaging.MessageManager.getConversation(me, friend));
        assertSame(empty, de.rolandsw.schedulemc.messaging.MessageManager.getConversation(me, empty.getParticipantUUID()));

        de.rolandsw.schedulemc.messaging.MessageManager.resetForNewWorld();
        de.rolandsw.schedulemc.player.PlayerTracker.resetForNewWorld();
    }

    @Test
    void onlyChangedConversationsCarryTheirMessages() {
        de.rolandsw.schedulemc.messaging.MessageManager.resetForNewWorld();
        UUID me = UUID.randomUUID();
        UUID anna = UUID.randomUUID();
        UUID ben = UUID.randomUUID();
        de.rolandsw.schedulemc.messaging.MessageManager.sendMessage(anna, "Anna", true, me, "Me", true, "first");
        de.rolandsw.schedulemc.messaging.MessageManager.sendMessage(ben, "Ben", true, me, "Me", true, "second");

        java.util.Map<UUID, Long> sent = new java.util.HashMap<>();
        String full = de.rolandsw.schedulemc.messaging.MessageManager.toSnapshotJson(me, java.util.Map.of(), sent);
        long before = de.rolandsw.schedulemc.messaging.MessageManager.revisionOf(me);
        assertEquals(before, de.rolandsw.schedulemc.messaging.MessageManager.revisionOf(me));

        de.rolandsw.schedulemc.messaging.MessageManager.sendMessage(ben, "Ben", true, me, "Me", true, "third");
        assertNotEquals(before, de.rolandsw.schedulemc.messaging.MessageManager.revisionOf(me));
        String delta = de.rolandsw.schedulemc.messaging.MessageManager.toSnapshotJson(me, sent, new java.util.HashMap<>());
        assertTrue(delta.contains("third"));
        assertFalse(delta.contains("first"), "Anna's unchanged chat is only named");
        assertTrue(delta.contains(anna.toString()));

        // the client keeps what it was not sent again
        de.rolandsw.schedulemc.messaging.MessageManager.resetForNewWorld();
        de.rolandsw.schedulemc.messaging.MessageManager.applyClientSnapshot(me, full);
        de.rolandsw.schedulemc.messaging.MessageManager.applyClientSnapshot(me, delta);
        assertEquals("first", de.rolandsw.schedulemc.messaging.MessageManager.getConversation(me, anna)
            .getLastMessage().getContent());
        assertEquals(2, de.rolandsw.schedulemc.messaging.MessageManager.getConversation(me, ben).getMessageCount());
        de.rolandsw.schedulemc.messaging.MessageManager.resetForNewWorld();
    }

    @Test
    void readStateIsPersistedSyncedAndOwnMessagesCountAsRead() throws InterruptedException {
        UUID me = UUID.randomUUID();
        UUID friend = UUID.randomUUID();
        de.rolandsw.schedulemc.messaging.MessageManager.sendMessage(friend, "Friend", true, me, "Me", true, "ping");
        // own reply is read, the incoming message before it as well (everything up to the newest message)
        var conv = de.rolandsw.schedulemc.messaging.MessageManager.getConversation(me, friend);
        assertEquals(1, conv.getUnreadCount());
        de.rolandsw.schedulemc.messaging.MessageManager.markConversationRead(me, friend);
        assertEquals(0, conv.getUnreadCount());

        String json = de.rolandsw.schedulemc.messaging.MessageManager.toSnapshotJson(me);
        de.rolandsw.schedulemc.messaging.MessageManager.resetForNewWorld();
        de.rolandsw.schedulemc.messaging.MessageManager.applyClientSnapshot(me, json);
        assertEquals(0, de.rolandsw.schedulemc.messaging.MessageManager.getConversation(me, friend).getUnreadCount());

        // a new incoming message after the sync is unread again (timestamps are millisecond based)
        Thread.sleep(5);
        de.rolandsw.schedulemc.messaging.MessageManager.sendMessage(friend, "Friend", true, me, "Me", true, "ping 2");
        assertEquals(1, de.rolandsw.schedulemc.messaging.MessageManager.getConversation(me, friend).getUnreadCount());
        de.rolandsw.schedulemc.messaging.MessageManager.resetForNewWorld();
    }
}
