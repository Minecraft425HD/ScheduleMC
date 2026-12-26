package de.rolandsw.schedulemc.npc.life.witness;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * WitnessReport - Ein Zeugenbericht über ein beobachtetes Verbrechen
 *
 * Enthält alle Details die ein NPC über ein Verbrechen beobachtet hat.
 */
public class WitnessReport {

    // ═══════════════════════════════════════════════════════════
    // DATA
    // ═══════════════════════════════════════════════════════════

    /** Eindeutige ID des Reports */
    private final UUID reportId;

    /** Wer wurde beim Verbrechen beobachtet? */
    private final UUID criminalUUID;

    /** Welcher NPC hat das Verbrechen beobachtet? */
    private final UUID witnessNPCUUID;

    /** Typ des Verbrechens */
    private final CrimeType crimeType;

    /** Wo fand das Verbrechen statt? */
    private final BlockPos location;

    /** Wann wurde das Verbrechen beobachtet? (Game Time in Ticks) */
    private final long timestamp;

    /** Spieltag des Verbrechens */
    private final long gameDay;

    /** Wurde das Verbrechen bereits gemeldet? */
    private boolean reported = false;

    /** Wurde der Zeuge bestochen? */
    private boolean bribed = false;

    /** Höhe der Bestechung */
    private int bribeAmount = 0;

    /** Optional: Opfer des Verbrechens */
    @Nullable
    private UUID victimUUID;

    /** Optional: Zusätzliche Details */
    private String details = "";

    /** Glaubwürdigkeit des Zeugen (0-100) */
    private float witnessCredibility = 100.0f;

    /** Sterne, die diese Meldung beim Eingang bei der Polizei vergibt (nur ein Bericht je Tat traegt sie). */
    private int pendingStars = 0;

    /** Dieser Bericht liefert beim Eingang des Anrufs Sterne und CrimeRecord der Tat (nur ein Bericht je Tat). */
    private boolean carriesCrime = false;

    /** Dieser Zeuge ruft die Polizei. */
    private boolean willCall = false;

    /** Verbleibende Sekunden des laufenden Anrufs; -1 = kein Anruf (nicht gespeichert). */
    private transient int callSecondsLeft = -1;

    // ═══════════════════════════════════════════════════════════
    // CONSTRUCTOR
    // ═══════════════════════════════════════════════════════════

    public WitnessReport(UUID criminalUUID, UUID witnessNPCUUID, CrimeType crimeType,
                        BlockPos location, long timestamp, long gameDay) {
        this.reportId = UUID.randomUUID();
        this.criminalUUID = criminalUUID;
        this.witnessNPCUUID = witnessNPCUUID;
        this.crimeType = crimeType;
        this.location = location;
        this.timestamp = timestamp;
        this.gameDay = gameDay;
    }

    // ═══════════════════════════════════════════════════════════
    // REPORT MANAGEMENT
    // ═══════════════════════════════════════════════════════════

    /**
     * Markiert den Report als an die Polizei gemeldet
     */
    public void markAsReported() {
        this.reported = true;
    }

    /**
     * Markiert den Zeugen als bestochen
     */
    public void markAsBribed(int amount) {
        this.bribed = true;
        this.bribeAmount = amount;
    }

    /**
     * Prüft ob der Report noch gültig ist (nicht zu alt)
     */
    public boolean isValid(long currentGameDay) {
        // Reports sind für (Schwere * 2) Tage gültig
        long validDays = crimeType.getWantedDuration();
        return (currentGameDay - gameDay) <= validDays;
    }

    // ═══════════════════════════════════════════════════════════
    // CALCULATED VALUES
    // ═══════════════════════════════════════════════════════════

    /**
     * Berechnet den Beweiswert dieses Reports
     */
    public float getEvidenceValue() {
        if (bribed) return 0.0f;

        float value = crimeType.getSeverity() * 10.0f;
        value *= (witnessCredibility / 100.0f);

        return value;
    }

    /**
     * Berechnet das Kopfgeld basierend auf diesem Report
     */
    public int calculateBounty(boolean repeatOffender) {
        if (bribed) return 0;
        return crimeType.calculateBounty(repeatOffender, false);
    }

    // ═══════════════════════════════════════════════════════════
    // GETTERS
    // ═══════════════════════════════════════════════════════════

    public UUID getCriminalUUID() {
        return criminalUUID;
    }

    public UUID getWitnessNPCUUID() {
        return witnessNPCUUID;
    }

    public CrimeType getCrimeType() {
        return crimeType;
    }

    public BlockPos getLocation() {
        return location;
    }

    /**
     * Alias für getLocation() - Gibt den Ort des Verbrechens zurück
     */
    public BlockPos getCrimeLocation() {
        return location;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public boolean isReported() {
        return reported;
    }

    public boolean isBribed() {
        return bribed;
    }

    public void setVictimUUID(@Nullable UUID victimUUID) {
        this.victimUUID = victimUUID;
    }

    public String getDetails() {
        return details;
    }

    public void setDetails(String details) {
        this.details = details;
    }

    public int getPendingStars() {
        return pendingStars;
    }

    public void setPendingStars(int pendingStars) {
        this.pendingStars = Math.max(0, pendingStars);
    }

    public boolean carriesCrime() {
        return carriesCrime;
    }

    /** Dieser Bericht liefert Sterne und Record der Tat, sobald sein Anruf durch ist. */
    public void carryCrime(int stars) {
        this.carriesCrime = true;
        setPendingStars(stars);
    }

    /** Uebergibt die Tat an einen anderen Bericht (Anruf unterbrochen); liefert die Sterne. */
    public int releaseCrime() {
        int stars = pendingStars;
        this.carriesCrime = false;
        this.pendingStars = 0;
        return stars;
    }

    public boolean willCall() {
        return willCall;
    }

    public void setWillCall(boolean willCall) {
        this.willCall = willCall;
    }

    /** Ein Anruf laeuft (auch wenn der Zeuge inzwischen bestochen wurde: dann bricht er ab). */
    public boolean hasRunningCall() {
        return willCall && !reported && callSecondsLeft >= 0;
    }

    public boolean isCallActive() {
        return willCall && !reported && !bribed && callSecondsLeft >= 0;
    }

    public void startCall(int seconds) {
        this.callSecondsLeft = seconds;
    }

    /** @return true, wenn der Anruf jetzt durch ist */
    public boolean tickCall() {
        if (callSecondsLeft < 0) return false;
        callSecondsLeft--;
        return callSecondsLeft <= 0;
    }

    public void cancelCall() {
        this.callSecondsLeft = -1;
        this.willCall = false;
    }

    public void setWitnessCredibility(float witnessCredibility) {
        this.witnessCredibility = Math.max(0, Math.min(100, witnessCredibility));
    }

    // ═══════════════════════════════════════════════════════════
    // NBT SERIALIZATION
    // ═══════════════════════════════════════════════════════════

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("ReportId", reportId);
        tag.putUUID("CriminalUUID", criminalUUID);
        tag.putUUID("WitnessNPCUUID", witnessNPCUUID);
        tag.putString("CrimeType", crimeType.name());
        tag.putInt("LocationX", location.getX());
        tag.putInt("LocationY", location.getY());
        tag.putInt("LocationZ", location.getZ());
        tag.putLong("Timestamp", timestamp);
        tag.putLong("GameDay", gameDay);
        tag.putBoolean("Reported", reported);
        tag.putBoolean("Bribed", bribed);
        tag.putInt("BribeAmount", bribeAmount);
        if (victimUUID != null) {
            tag.putUUID("VictimUUID", victimUUID);
        }
        tag.putString("Details", details);
        tag.putFloat("WitnessCredibility", witnessCredibility);
        tag.putInt("PendingStars", pendingStars);
        tag.putBoolean("CarriesCrime", carriesCrime);
        tag.putBoolean("WillCall", willCall);
        tag.putInt("CallSecondsLeft", callSecondsLeft);
        return tag;
    }

    public static WitnessReport load(CompoundTag tag) {
        UUID criminalUUID = tag.getUUID("CriminalUUID");
        UUID witnessNPCUUID = tag.getUUID("WitnessNPCUUID");
        CrimeType crimeType = CrimeType.fromName(tag.getString("CrimeType"));
        BlockPos location = new BlockPos(
            tag.getInt("LocationX"),
            tag.getInt("LocationY"),
            tag.getInt("LocationZ")
        );
        long timestamp = tag.getLong("Timestamp");
        long gameDay = tag.getLong("GameDay");

        WitnessReport report = new WitnessReport(
            criminalUUID, witnessNPCUUID, crimeType, location, timestamp, gameDay
        );

        report.reported = tag.getBoolean("Reported");
        report.bribed = tag.getBoolean("Bribed");
        report.bribeAmount = tag.getInt("BribeAmount");
        if (tag.contains("VictimUUID")) {
            report.victimUUID = tag.getUUID("VictimUUID");
        }
        report.details = tag.getString("Details");
        report.witnessCredibility = tag.getFloat("WitnessCredibility");
        report.pendingStars = tag.getInt("PendingStars");
        report.carriesCrime = tag.getBoolean("CarriesCrime");
        report.willCall = tag.getBoolean("WillCall");
        // Ein laufender Anruf geht nach einem Neustart mit seiner Restzeit weiter
        if (report.willCall && !report.reported && !report.bribed) {
            int left = tag.contains("CallSecondsLeft") ? tag.getInt("CallSecondsLeft") : -1;
            report.callSecondsLeft = left >= 0 ? left : WitnessCallRules.MIN_SECONDS;
        }

        return report;
    }

    // ═══════════════════════════════════════════════════════════
    // Utility
    // ═══════════════════════════════════════════════════════════

    @Override
    public String toString() {
        return String.format("WitnessReport{%s, day=%d, reported=%s, bribed=%s}",
            crimeType.getDisplayName(), gameDay, reported, bribed);
    }

    public String getFullDescription() {
        StringBuilder sb = new StringBuilder();
        sb.append("=== Witness report ===\n");
        sb.append("Crime: ").append(crimeType.getDisplayName()).append('\n');
        sb.append("Location: ").append(location.toShortString()).append('\n');
        sb.append("Day: ").append(gameDay).append('\n');
        sb.append("Severity: ").append(crimeType.getSeverity()).append("/10\n");
        sb.append("Status: ").append(reported ? "Reported" : "Not reported");
        if (bribed) {
            sb.append(" (bribed: ").append(bribeAmount).append(')');
        }
        if (!details.isEmpty()) {
            sb.append("\nDetails: ").append(details);
        }
        return sb.toString();
    }
}
