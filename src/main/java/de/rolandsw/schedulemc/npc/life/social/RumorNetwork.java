package de.rolandsw.schedulemc.npc.life.social;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;

import javax.annotation.Nullable;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * RumorNetwork - Globales Netzwerk für Gerüchte
 *
 * Verwaltet alle Gerüchte und deren Verbreitung zwischen NPCs.
 * Wird pro ServerLevel gespeichert.
 *
 * Thread-Safe: Nutzt ConcurrentHashMap für Multi-Level Support
 */
public class RumorNetwork {

    // ═══════════════════════════════════════════════════════════
    // SINGLETON-LIKE PER LEVEL
    // ═══════════════════════════════════════════════════════════

    private static final Map<ServerLevel, RumorNetwork> NETWORKS = new ConcurrentHashMap<>();

    public static void remove(ServerLevel level) {
        NETWORKS.remove(level);
    }

    public static RumorNetwork getNetwork(ServerLevel level) {
        return NETWORKS.computeIfAbsent(level, l -> new RumorNetwork());
    }

    // ═══════════════════════════════════════════════════════════
    // DATA
    // ═══════════════════════════════════════════════════════════

    /** Alle aktiven Gerüchte, nach Spieler-UUID gruppiert */
    private final Map<UUID, List<Rumor>> rumorsByPlayer = new ConcurrentHashMap<>();

    /** Welche NPCs kennen welche Gerüchte */
    private final Map<UUID, Set<String>> npcKnownRumors = new ConcurrentHashMap<>();

    /** Letzter bekannter Tag für Tageswechsel-Logik */
    private long lastKnownDay = -1;

    /** Maximum an Gerüchten pro Spieler */
    private static final int MAX_RUMORS_PER_PLAYER = 20;

    // PERFORMANCE: Globale Größenlimits verhindern unbegrenztes Wachstum bei langer Laufzeit
    private static final int MAX_TRACKED_PLAYERS = 5000;
    private static final int MAX_TRACKED_NPCS = 10000;

    // ═══════════════════════════════════════════════════════════
    // RUMOR MANAGEMENT
    // ═══════════════════════════════════════════════════════════

    /**
     * Fügt ein neues Gerücht hinzu
     */
    public void addRumor(Rumor rumor) {
        UUID subject = rumor.getSubjectUUID();

        // PERFORMANCE: Globales Limit prüfen - verhindert unbegrenztes Wachstum
        if (rumorsByPlayer.size() >= MAX_TRACKED_PLAYERS && !rumorsByPlayer.containsKey(subject)) {
            return; // Neue Spieler ablehnen wenn Limit erreicht
        }

        List<Rumor> playerRumors = rumorsByPlayer.computeIfAbsent(subject, k -> new ArrayList<>());

        // Prüfen ob gleiches Gerücht schon existiert
        Rumor existing = null;
        for (Rumor r : playerRumors) {
            if (r.getType() == rumor.getType()) {
                existing = r;
                break;
            }
        }

        if (existing != null) {
            // Verstärken statt duplizieren
            existing.reinforce(lastKnownDay);
        } else {
            // PERFORMANCE: Limit einhalten - sortiere einmal statt Stream pro Iteration
            // Vorher: Stream-Erstellung in While-Schleife (O(n) pro Iteration)
            // Nachher: Einmaliges Sortieren + removeRange-äquivalent (O(n log n) einmalig)
            if (playerRumors.size() >= MAX_RUMORS_PER_PLAYER) {
                playerRumors.sort(Comparator.comparingLong(Rumor::getCreatedDay));
                // Entferne die ältesten, bis Platz für das neue Gerücht ist
                while (playerRumors.size() >= MAX_RUMORS_PER_PLAYER) {
                    playerRumors.remove(0); // Ältestes Element (nach Sortierung vorne)
                }
            }
            playerRumors.add(rumor);
        }
    }

    /**
     * Erstellt ein neues Gerücht von einem NPC
     */
    public void createRumor(UUID subjectPlayer, RumorType type, String details,
                            long currentDay, @Nullable UUID sourceNPC) {
        Rumor rumor = new Rumor(subjectPlayer, type, details, currentDay);
        rumor.setSourceNPC(sourceNPC);
        addRumor(rumor);

        // Quell-NPC kennt das Gerücht
        if (sourceNPC != null) {
            markRumorKnown(sourceNPC, rumor);
        }
    }

    // ═══════════════════════════════════════════════════════════
    // NPC KNOWLEDGE
    // ═══════════════════════════════════════════════════════════

    /**
     * Markiert ein Gerücht als bekannt für einen NPC
     */
    public void markRumorKnown(UUID npcUUID, Rumor rumor) {
        // PERFORMANCE: Globales NPC-Limit prüfen
        if (npcKnownRumors.size() >= MAX_TRACKED_NPCS && !npcKnownRumors.containsKey(npcUUID)) {
            return;
        }
        String rumorKey = createRumorKey(rumor);
        npcKnownRumors.computeIfAbsent(npcUUID, k -> new HashSet<>()).add(rumorKey);
    }

    private String createRumorKey(Rumor rumor) {
        return rumor.getSubjectUUID().toString() + "_" + rumor.getType().name() + "_" + rumor.getCreatedDay();
    }

    // ═══════════════════════════════════════════════════════════
    // TICK / UPDATE
    // ═══════════════════════════════════════════════════════════

    /**
     * Wird täglich aufgerufen - entfernt abgelaufene Gerüchte
     */
    public void onDayChange(long currentDay) {
        lastKnownDay = currentDay;

        // Abgelaufene Gerüchte entfernen
        for (List<Rumor> rumors : rumorsByPlayer.values()) {
            rumors.removeIf(r -> r.isExpired(currentDay) || !r.isCredible());
        }

        // Leere Listen entfernen
        rumorsByPlayer.entrySet().removeIf(e -> e.getValue().isEmpty());

        // NPC-Known-Rumors aufräumen: Entferne NPCs die keine aktiven Gerüchte mehr referenzieren
        if (npcKnownRumors.size() > MAX_TRACKED_NPCS) {
            // Eviction: Entferne NPCs mit den wenigsten bekannten Gerüchten
            npcKnownRumors.entrySet().stream()
                .sorted(Comparator.comparingInt(e -> e.getValue().size()))
                .limit(npcKnownRumors.size() - MAX_TRACKED_NPCS)
                .map(Map.Entry::getKey)
                .toList()
                .forEach(npcKnownRumors::remove);
        }

        // Eviction fuer rumorsByPlayer wenn Limit ueberschritten
        if (rumorsByPlayer.size() > MAX_TRACKED_PLAYERS) {
            rumorsByPlayer.entrySet().stream()
                .sorted(Comparator.comparingInt(e -> e.getValue().size()))
                .limit(rumorsByPlayer.size() - MAX_TRACKED_PLAYERS)
                .map(Map.Entry::getKey)
                .toList()
                .forEach(rumorsByPlayer::remove);
        }
    }

    /**
     * Periodisches Update
     */
    public void tick() {
        // Täglich Gerüchte aufräumen
        // (wird durch onDayChange behandelt)
    }

    /**
     * Verbreitet ein Gerücht von einer Position aus zu nahegelegenen NPCs
     */
    public void spreadRumor(Rumor rumor, BlockPos sourcePos) {
        // Korrigiere expirationDay wenn nötig (für Factory-erstellte Gerüchte)
        if (rumor.needsExpirationCorrection()) {
            rumor.correctExpiration(Math.max(0, lastKnownDay));
        }
        addRumor(rumor);
        // Gerücht wird durch normale NPC-Interaktionen weiterverbreitet
    }

    // ═══════════════════════════════════════════════════════════
    // QUERIES
    // ═══════════════════════════════════════════════════════════

    // ═══════════════════════════════════════════════════════════
    // NBT SERIALIZATION
    // ═══════════════════════════════════════════════════════════

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putLong("LastKnownDay", lastKnownDay);

        // Gerüchte speichern
        ListTag rumorList = new ListTag();
        for (List<Rumor> rumors : rumorsByPlayer.values()) {
            for (Rumor rumor : rumors) {
                rumorList.add(rumor.save());
            }
        }
        tag.put("Rumors", rumorList);

        // NPC-Wissen speichern
        CompoundTag knowledgeTag = new CompoundTag();
        for (Map.Entry<UUID, Set<String>> entry : npcKnownRumors.entrySet()) {
            ListTag keyList = new ListTag();
            for (String key : entry.getValue()) {
                CompoundTag keyTag = new CompoundTag();
                keyTag.putString("Key", key);
                keyList.add(keyTag);
            }
            knowledgeTag.put(entry.getKey().toString(), keyList);
        }
        tag.put("NPCKnowledge", knowledgeTag);

        return tag;
    }

    public void load(CompoundTag tag) {
        lastKnownDay = tag.getLong("LastKnownDay");

        // Gerüchte laden
        rumorsByPlayer.clear();
        ListTag rumorList = tag.getList("Rumors", Tag.TAG_COMPOUND);
        for (int i = 0; i < rumorList.size(); i++) {
            Rumor rumor = Rumor.load(rumorList.getCompound(i));
            rumorsByPlayer.computeIfAbsent(rumor.getSubjectUUID(), k -> new ArrayList<>()).add(rumor);
        }

        // NPC-Wissen laden
        npcKnownRumors.clear();
        CompoundTag knowledgeTag = tag.getCompound("NPCKnowledge");
        for (String uuidStr : knowledgeTag.getAllKeys()) {
            UUID npcUUID = UUID.fromString(uuidStr);
            Set<String> keys = new HashSet<>();
            ListTag keyList = knowledgeTag.getList(uuidStr, Tag.TAG_COMPOUND);
            for (int i = 0; i < keyList.size(); i++) {
                keys.add(keyList.getCompound(i).getString("Key"));
            }
            npcKnownRumors.put(npcUUID, keys);
        }
    }

    // ═══════════════════════════════════════════════════════════
    // Utility
    // ═══════════════════════════════════════════════════════════

    @Override
    public String toString() {
        int totalRumors = 0;
        for (List<Rumor> rumors : rumorsByPlayer.values()) {
            totalRumors += rumors.size();
        }
        return String.format("RumorNetwork{totalRumors=%d, playersAffected=%d}",
            totalRumors, rumorsByPlayer.size());
    }
}
