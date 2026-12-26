package de.rolandsw.schedulemc.npc.events;

import de.rolandsw.schedulemc.economy.EconomyManager;
import de.rolandsw.schedulemc.npc.crime.CrimeManager;
import de.rolandsw.schedulemc.npc.crime.PoliceBalance;
import de.rolandsw.schedulemc.npc.crime.evidence.EvidenceManager;

import java.util.UUID;

/** Berechnet die Strafe aus den offenen Taten eines Spielers (gemeinsam fuer Festnahme und Akte-Vorschau). */
public final class PoliceSentencing {

    private PoliceSentencing() {
    }

    /** Strafe laut {@link PoliceBalance#sentence}, die Haftzeit schon mit der Beweislage (Zeugen, Polizei vor Ort). */
    public static PoliceBalance.Sentence compute(UUID playerUUID, int stars) {
        var unserved = CrimeManager.getCrimeHistory(playerUUID).stream().filter(r -> !r.isServed()).toList();
        double assets = PoliceCash.cashOnHand(playerUUID) + EconomyManager.getBalance(playerUUID);
        PoliceBalance.Sentence s = PoliceBalance.sentence(
            unserved.stream().map(r -> r.getFineAmount()).toList(),
            unserved.stream().map(r -> r.getPrisonDays()).toList(),
            stars, assets);
        EvidenceManager evidence = EvidenceManager.getInstance();
        int jail = evidence == null ? s.jailSeconds()
            : PoliceBalance.jailWithEvidence(s.jailSeconds(), evidence.jailMultiplier(playerUUID));
        return new PoliceBalance.Sentence(s.fine(), s.floor(), jail, s.bail());
    }
}
