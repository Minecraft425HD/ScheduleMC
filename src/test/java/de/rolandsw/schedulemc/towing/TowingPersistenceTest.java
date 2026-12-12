package de.rolandsw.schedulemc.towing;

import de.rolandsw.schedulemc.util.WorldPaths;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class TowingPersistenceTest {

    @Test
    void unpaidInvoicesAndTransactionsSurviveRestart(@TempDir Path dir) {
        WorldPaths.initForRoot(dir);
        try {
            TowingYardManager.resetForNewWorld();
            UUID player = UUID.randomUUID();
            UUID vehicle = UUID.randomUUID();
            TowingInvoiceData invoice = TowingYardManager.createInvoice(player, vehicle, "yard-1", 250.0, 1234L);
            TowingYardManager.recordTransaction(1234L, player, vehicle, "yard-1", 250.0, 200.0, MembershipTier.NONE);
            TowingYardManager.save();

            TowingYardManager.resetForNewWorld();
            assertTrue(TowingYardManager.getUnpaidInvoices(player).isEmpty());
            TowingYardManager.load();

            var invoices = TowingYardManager.getUnpaidInvoices(player);
            assertEquals(1, invoices.size());
            assertEquals(invoice.getInvoiceId(), invoices.get(0).getInvoiceId());
            assertEquals(250.0, invoices.get(0).getAmount());
            assertEquals(1, TowingYardManager.getTransactions("yard-1").size());
        } finally {
            TowingYardManager.resetForNewWorld();
            WorldPaths.clear();
        }
    }
}
