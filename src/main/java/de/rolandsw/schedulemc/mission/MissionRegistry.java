package de.rolandsw.schedulemc.mission;

import java.util.*;

/**
 * Statische Registry aller verfügbaren Missions-Definitionen.
 *
 * Hauptmissionen: Narrative Story-Aufgaben mit hoher Belohnung.
 * Nebenmissionen: Wiederholbare Aktivitäten mit kleinen Belohnungen.
 */
public class MissionRegistry {

    private static final Map<String, MissionDefinition> REGISTRY = new LinkedHashMap<>();

    /** IDs der dynamisch registrierten Missionen (aus Szenarien geladen). */
    private static final java.util.Set<String> DYNAMIC_IDS = new java.util.HashSet<>();

    static {
        // ── Hauptmissionen ──────────────────────────────────────────────

        register(new MissionDefinition(
            "main_first_contact",
            "First contact",
            "Meet the local merchant and build a business relationship.",
            MissionCategory.MAIN,
            500, 2000,
            1, "npc_interaction_dealer"
        ));

        register(new MissionDefinition(
            "main_delivery_01",
            "The first delivery",
            "Deliver 5 packages to the given addresses. Be discreet.",
            MissionCategory.MAIN,
            800, 5000,
            5, "package_delivered"
        ));

        register(new MissionDefinition(
            "main_territory",
            "Secure territory",
            "Control 3 areas of the city for at least one hour.",
            MissionCategory.MAIN,
            1200, 8000,
            3, "territory_captured"
        ));

        register(new MissionDefinition(
            "main_big_job",
            "The Big Job",
            "Complete 10 successful transactions to win the bosses' trust.",
            MissionCategory.MAIN,
            2000, 15000,
            10, "transaction_completed",
            Collections.singletonList("main_delivery_01"),
            null, ""
        ));

        register(new MissionDefinition(
            "main_underworld",
            "Deep in the underworld",
            "Sell 10 goods to underworld contacts and prove your worth.",
            MissionCategory.MAIN,
            1500, 10000,
            10, "item_sold_to_npc",
            Collections.singletonList("main_first_contact"),
            null, ""
        ));

        register(new MissionDefinition(
            "main_the_heist",
            "The heist",
            "Successfully complete 5 robberies and become a feared criminal.",
            MissionCategory.MAIN,
            2500, 20000,
            5, "robbery_completed",
            Collections.singletonList("main_big_job"),
            null, ""
        ));

        register(new MissionDefinition(
            "main_city_boss",
            "City boss",
            "Control 5 districts simultaneously and consolidate your rule.",
            MissionCategory.MAIN,
            3000, 30000,
            5, "territory_captured",
            Arrays.asList("main_territory", "main_the_heist"),
            null, ""
        ));

        register(new MissionDefinition(
            "main_money_king",
            "The Money King",
            "Earn a total of 50,000 coins and prove your economic influence.",
            MissionCategory.MAIN,
            2200, 25000,
            50000, "money_earned",
            Collections.singletonList("main_underworld"),
            null, ""
        ));

        // ── Nebenmissionen ───────────────────────────────────────────────

        register(new MissionDefinition(
            "side_vehicles_01",
            "City driver",
            "Drive 10 km through the city in vehicles.",
            MissionCategory.SIDE,
            200, 500,
            10, "km_driven"
        ));

        register(new MissionDefinition(
            "side_trade_01",
            "Small-time dealer",
            "Sell 20 goods to NPCs.",
            MissionCategory.SIDE,
            300, 800,
            20, "item_sold_to_npc"
        ));

        register(new MissionDefinition(
            "side_explorer",
            "City explorer",
            "Visit 5 different districts.",
            MissionCategory.SIDE,
            150, 400,
            5, "district_visited"
        ));

        register(new MissionDefinition(
            "side_saver",
            "Thrifty citizen",
            "Deposit money into your bank account 3 times.",
            MissionCategory.SIDE,
            250, 600,
            3, "bank_deposit"
        ));

        register(new MissionDefinition(
            "side_killer",
            "Street fighter",
            "Defeat 25 opponents in the city.",
            MissionCategory.SIDE,
            400, 1000,
            25, "enemy_killed"
        ));

        register(new MissionDefinition(
            "side_smuggler",
            "Courier service",
            "Deliver 10 packages to different addresses.",
            MissionCategory.SIDE,
            350, 900,
            10, "package_delivered"
        ));

        register(new MissionDefinition(
            "side_gang_missionary",
            "Gang missionary",
            "Successfully complete 5 gang missions.",
            MissionCategory.SIDE,
            500, 1500,
            5, "gang_mission_completed"
        ));

        register(new MissionDefinition(
            "side_millionaire",
            "On the way up",
            "Earn a total of 10,000 coins.",
            MissionCategory.SIDE,
            300, 1000,
            10000, "money_earned"
        ));

        register(new MissionDefinition(
            "side_craftsman",
            "Craftsman",
            "Craft 10 items.",
            MissionCategory.SIDE,
            200, 600,
            10, "item_crafted"
        ));

        register(new MissionDefinition(
            "side_traveler",
            "Frequent traveler",
            "Drive a total of 50 km in vehicles.",
            MissionCategory.SIDE,
            450, 1200,
            50, "km_driven"
        ));

        register(new MissionDefinition(
            "side_police_escape",
            "Escaped!",
            "Successfully escape the police 5 times.",
            MissionCategory.SIDE,
            380, 1100,
            5, "mission_completed"
        ));

        register(new MissionDefinition(
            "side_social",
            "Known around town",
            "Talk to 20 different NPCs.",
            MissionCategory.SIDE,
            180, 500,
            20, "npc_talked"
        ));

        register(new MissionDefinition(
            "side_money_launderer",
            "Money launderer",
            "Deposit money into your bank account 5 times.",
            MissionCategory.SIDE,
            280, 700,
            5, "bank_deposit"
        ));

        // ── Weitere Hauptmissionen (Story-Arc II) ──────────────────────
        register(new MissionDefinition(
            "main_witness_protection",
            "Protect the witness",
            "An important witness is in danger. Protect him and get him away safely.",
            MissionCategory.MAIN,
            1800, 12000,
            5, "enemy_killed",
            Collections.singletonList("main_first_contact"),
            null, ""
        ));

        register(new MissionDefinition(
            "main_corruption",
            "Expose corruption",
            "Collect 5 pieces of evidence against corrupt officials and hand them to your contact.",
            MissionCategory.MAIN,
            2400, 18000,
            5, "item_collected",
            Collections.singletonList("main_underworld"),
            null, ""
        ));

        register(new MissionDefinition(
            "main_crown_witness",
            "Crown witness",
            "Cooperate with 4 different informants and secure immunity.",
            MissionCategory.MAIN,
            2800, 22000,
            4, "npc_talked",
            Arrays.asList("main_corruption", "main_the_heist"),
            null, ""
        ));

        register(new MissionDefinition(
            "main_revenge",
            "The reckoning",
            "Take out your archenemy and end the feud once and for all.",
            MissionCategory.MAIN,
            3500, 35000,
            1, "enemy_killed",
            Arrays.asList("main_city_boss", "main_crown_witness"),
            null, ""
        ));

        register(new MissionDefinition(
            "main_mafia_king",
            "King of the Mafia",
            "Collect tribute from 10 NPCs and secure your rule over the city.",
            MissionCategory.MAIN,
            4000, 50000,
            10, "transaction_completed",
            Collections.singletonList("main_revenge"),
            null, ""
        ));

        // ── Weitere Nebenmissionen ───────────────────────────────────────
        register(new MissionDefinition(
            "side_safecracker",
            "Safecracker",
            "Successfully crack 3 safes.",
            MissionCategory.SIDE,
            420, 1200,
            3, "robbery_completed"
        ));

        register(new MissionDefinition(
            "side_spy",
            "Informant",
            "Obtain 8 secret pieces of information through NPC conversations.",
            MissionCategory.SIDE,
            320, 900,
            8, "npc_talked"
        ));

        register(new MissionDefinition(
            "side_area_control",
            "Territory control",
            "Secure 8 territories.",
            MissionCategory.SIDE,
            550, 1600,
            8, "territory_captured"
        ));

        register(new MissionDefinition(
            "side_traders",
            "Wholesaler",
            "Sell 50 goods to NPCs.",
            MissionCategory.SIDE,
            480, 1400,
            50, "item_sold_to_npc"
        ));

        register(new MissionDefinition(
            "side_gang_boss",
            "Gang leader",
            "Successfully complete 15 gang missions.",
            MissionCategory.SIDE,
            700, 2200,
            15, "gang_mission_completed"
        ));

        register(new MissionDefinition(
            "side_street_race",
            "Street racer",
            "Travel 100 km in vehicles.",
            MissionCategory.SIDE,
            600, 1800,
            100, "km_driven"
        ));

        register(new MissionDefinition(
            "side_banker",
            "Millionaire",
            "Earn a total of 100,000 coins.",
            MissionCategory.SIDE,
            900, 3000,
            100000, "money_earned"
        ));

        register(new MissionDefinition(
            "side_legend",
            "Living legend",
            "Complete 25 missions of any kind.",
            MissionCategory.SIDE,
            1000, 5000,
            25, "mission_completed"
        ));
    }

    private static void register(MissionDefinition definition) {
        REGISTRY.put(definition.getId(), definition);
    }

    /**
     * Registriert eine dynamisch geladene Mission (aus Szenario-Editor).
     * Dynamische Missionen koennen mit {@link #clearDynamic()} entfernt werden.
     */
    public static void registerDynamic(MissionDefinition definition) {
        synchronized (MissionRegistry.class) {
            REGISTRY.put(definition.getId(), definition);
            DYNAMIC_IDS.add(definition.getId());
        }
    }

    /**
     * Entfernt alle dynamisch registrierten Missionen.
     * Statisch (im static-Block) registrierte Missionen bleiben erhalten.
     */
    public static void clearDynamic() {
        synchronized (MissionRegistry.class) {
            for (String id : DYNAMIC_IDS) {
                REGISTRY.remove(id);
            }
            DYNAMIC_IDS.clear();
        }
    }

    public static MissionDefinition getById(String id) {
        return REGISTRY.get(id);
    }

    public static Collection<MissionDefinition> getAll() {
        return Collections.unmodifiableCollection(REGISTRY.values());
    }

    public static List<MissionDefinition> getByCategory(MissionCategory category) {
        List<MissionDefinition> result = new ArrayList<>();
        for (MissionDefinition def : REGISTRY.values()) {
            if (def.getCategory() == category) {
                result.add(def);
            }
        }
        return result;
    }

    public static boolean exists(String id) {
        return REGISTRY.containsKey(id);
    }
}
