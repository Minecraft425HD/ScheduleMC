package de.rolandsw.schedulemc.gang.scenario;

/**
 * Alle verfuegbaren Baustein-Typen fuer den Szenario-Editor.
 *
 * 147 Bloecke in 14 Kategorien.
 * Jeder Typ hat: Anzeigename, Symbol, Farbe, Kategorie, Parameter-Definitionen.
 * Jeder Parameter hat einen Widget-Typ der bestimmt wie er im Editor dargestellt wird.
 */
public enum ObjectiveType {

    // ═══════════════════════════════════════════════════════════
    // MOVEMENT (6)
    // ═══════════════════════════════════════════════════════════
    GOTO_LOCATION("Go to location", "G", 0xFF3498DB, Category.MOVEMENT,
            new ParamDef[]{
                    new ParamDef("x", "X", "0", ParamWidget.COORD),
                    new ParamDef("y", "Y", "64", ParamWidget.COORD),
                    new ParamDef("z", "Z", "0", ParamWidget.COORD),
                    new ParamDef("radius", "Radius", "5", ParamWidget.NUMBER)
            }),
    GOTO_NPC("Go to NPC", "N", 0xFF27AE60, Category.MOVEMENT,
            new ParamDef[]{
                    new ParamDef("npc_name", "NPC", "", ParamWidget.DROPDOWN_NPC_NAME),
                    new ParamDef("npc_type", "Profession", "MERCHANT", ParamWidget.DROPDOWN_NPC_TYPE)
            }),
    GOTO_PLOT("Go to plot", "P", 0xFF2980B9, Category.MOVEMENT,
            new ParamDef[]{
                    new ParamDef("plot_id", "Plot", "", ParamWidget.DROPDOWN_PLOT),
                    new ParamDef("radius", "Radius", "5", ParamWidget.NUMBER)
            }),
    FOLLOW_NPC("Follow NPC", "F", 0xFF1E8449, Category.MOVEMENT,
            new ParamDef[]{
                    new ParamDef("npc_name", "NPC", "", ParamWidget.DROPDOWN_NPC_NAME),
                    new ParamDef("duration", "Duration (s)", "60", ParamWidget.NUMBER)
            }),
    DRIVE_TO("Drive to destination", "A", 0xFF2E86C1, Category.MOVEMENT,
            new ParamDef[]{
                    new ParamDef("plot_id", "Destination", "", ParamWidget.DROPDOWN_PLOT),
                    new ParamDef("vehicle_type", "Vehicle", "CAR", ParamWidget.DROPDOWN_VEHICLE),
                    // Ohne Grundstueck kann auch ein Punkt angefahren werden
                    new ParamDef("x", "X", "0", ParamWidget.COORD),
                    new ParamDef("y", "Y", "64", ParamWidget.COORD),
                    new ParamDef("z", "Z", "0", ParamWidget.COORD),
                    new ParamDef("radius", "Radius", "8", ParamWidget.NUMBER)
            }),
    ENTER_BUILDING("Enter building", "E", 0xFF2471A3, Category.MOVEMENT,
            new ParamDef[]{
                    new ParamDef("plot_id", "Building", "", ParamWidget.DROPDOWN_PLOT)
            }),
    LEAVE_BUILDING("Leave building", "L", 0xFF1A6FAF, Category.MOVEMENT,
            new ParamDef[]{
                    new ParamDef("plot_id", "Building", "", ParamWidget.DROPDOWN_PLOT)
            }),
    MEET_AT_VEHICLE("Go to vehicle", "V", 0xFF1F618D, Category.MOVEMENT,
            new ParamDef[]{
                    new ParamDef("vehicle_type", "Vehicle", "CAR", ParamWidget.DROPDOWN_VEHICLE),
                    new ParamDef("plot_id", "Location", "", ParamWidget.DROPDOWN_PLOT)
            }),
    SWIM_TO("Swim to underwater location", "~", 0xFF117A65, Category.MOVEMENT,
            new ParamDef[]{
                    new ParamDef("x", "X", "0", ParamWidget.COORD),
                    new ParamDef("y", "Y", "40", ParamWidget.COORD),
                    new ParamDef("z", "Z", "0", ParamWidget.COORD),
                    new ParamDef("radius", "Radius", "5", ParamWidget.NUMBER)
            }),
    REACH_HEIGHT("Reach height", "^", 0xFF1A5276, Category.MOVEMENT,
            new ParamDef[]{
                    new ParamDef("min_y", "Min Y", "80", ParamWidget.NUMBER),
                    new ParamDef("plot_id", "Area (optional)", "", ParamWidget.DROPDOWN_PLOT)
            }),
    SPRINT_TO("Sprint to destination", "S", 0xFF154360, Category.MOVEMENT,
            new ParamDef[]{
                    new ParamDef("x", "X", "0", ParamWidget.COORD),
                    new ParamDef("y", "Y", "64", ParamWidget.COORD),
                    new ParamDef("z", "Z", "0", ParamWidget.COORD),
                    new ParamDef("radius", "Radius", "5", ParamWidget.NUMBER),
                    new ParamDef("time_limit", "Time limit (s)", "30", ParamWidget.NUMBER)
            }),

    // ═══════════════════════════════════════════════════════════
    // INTERACTION (12)
    // ═══════════════════════════════════════════════════════════
    TALK_TO_NPC("Talk to NPC", "I", 0xFFF1C40F, Category.INTERACTION,
            new ParamDef[]{
                    new ParamDef("npc_name", "NPC", "", ParamWidget.DROPDOWN_NPC_NAME),
                    new ParamDef("npc_type", "Profession", "MERCHANT", ParamWidget.DROPDOWN_NPC_TYPE),
                    new ParamDef("dialog_id", "Dialogue ID", "default", ParamWidget.TEXT)
            }),
    TRADE_NPC("Trade with NPC", "M", 0xFFE6A817, Category.INTERACTION,
            new ParamDef[]{
                    new ParamDef("npc_name", "NPC", "", ParamWidget.DROPDOWN_NPC_NAME),
                    new ParamDef("merchant_cat", "Category", "GROCERY", ParamWidget.DROPDOWN_MERCHANT_CAT)
            }),
    COLLECT_ITEMS("Collect items", "C", 0xFFE67E22, Category.INTERACTION,
            new ParamDef[]{
                    new ParamDef("item_id", "Item", "minecraft:diamond", ParamWidget.TEXT),
                    new ParamDef("amount", "Amount", "1", ParamWidget.NUMBER)
            }),
    DELIVER_ITEM("Deliver item", "D", 0xFF8B6914, Category.INTERACTION,
            new ParamDef[]{
                    new ParamDef("item_id", "Item", "minecraft:paper", ParamWidget.TEXT),
                    new ParamDef("amount", "Amount", "1", ParamWidget.NUMBER),
                    new ParamDef("plot_id", "Target plot", "", ParamWidget.DROPDOWN_PLOT)
            }),
    PICK_LOCK("Pick lock", "L", 0xFFCCA300, Category.INTERACTION,
            new ParamDef[]{
                    new ParamDef("difficulty", "Difficulty", "2", ParamWidget.DROPDOWN_DIFFICULTY),
                    new ParamDef("time_limit", "Time limit (s)", "30", ParamWidget.NUMBER)
            }),
    PLANT_ITEM("Place item", "P", 0xFFB7950B, Category.INTERACTION,
            new ParamDef[]{
                    new ParamDef("item_id", "Item", "minecraft:tnt", ParamWidget.TEXT),
                    new ParamDef("plot_id", "Place", "", ParamWidget.DROPDOWN_PLOT)
            }),
    USE_ITEM("Use item", "U", 0xFFD4AC0D, Category.INTERACTION,
            new ParamDef[]{
                    new ParamDef("item_id", "Item", "minecraft:ender_pearl", ParamWidget.TEXT)
            }),
    GIVE_ITEM_NPC("Give item to NPC", "G", 0xFFD68910, Category.INTERACTION,
            new ParamDef[]{
                    new ParamDef("npc_name", "NPC", "", ParamWidget.DROPDOWN_NPC_NAME),
                    new ParamDef("item_id", "Item", "minecraft:emerald", ParamWidget.TEXT),
                    new ParamDef("amount", "Amount", "1", ParamWidget.NUMBER)
            }),
    STEAL_ITEM("Steal item", "S", 0xFFA04000, Category.INTERACTION,
            new ParamDef[]{
                    new ParamDef("item_id", "Item", "minecraft:diamond", ParamWidget.TEXT),
                    new ParamDef("plot_id", "Place", "", ParamWidget.DROPDOWN_PLOT),
                    new ParamDef("difficulty", "Difficulty", "2", ParamWidget.DROPDOWN_DIFFICULTY)
            }),
    BUY_ITEM("Buy item", "K", 0xFFF0B27A, Category.INTERACTION,
            new ParamDef[]{
                    new ParamDef("npc_name", "Merchant", "", ParamWidget.DROPDOWN_NPC_NAME),
                    new ParamDef("merchant_cat", "Category", "GROCERY", ParamWidget.DROPDOWN_MERCHANT_CAT),
                    new ParamDef("item_id", "Item", "minecraft:bread", ParamWidget.TEXT),
                    new ParamDef("amount", "Amount", "1", ParamWidget.NUMBER)
            }),
    RECEIVE_KEY("Obtain key", "\uD83D\uDD11", 0xFF8E44AD, Category.INTERACTION,
            new ParamDef[]{
                    new ParamDef("lock_id", "Lock", "", ParamWidget.DROPDOWN_LOCK),
                    new ParamDef("npc_name", "From NPC", "", ParamWidget.DROPDOWN_NPC_NAME)
            }),
    RECEIVE_CODE("Obtain code", "\uD83D\uDD22", 0xFF9B59B6, Category.INTERACTION,
            new ParamDef[]{
                    new ParamDef("lock_id", "Lock", "", ParamWidget.DROPDOWN_LOCK),
                    new ParamDef("npc_name", "From NPC", "", ParamWidget.DROPDOWN_NPC_NAME)
            }),
    SEARCH_AREA("Search area", "?", 0xFFCA8A00, Category.INTERACTION,
            new ParamDef[]{
                    new ParamDef("plot_id", "Area", "", ParamWidget.DROPDOWN_PLOT),
                    new ParamDef("clue_count", "Find clues", "3", ParamWidget.NUMBER),
                    new ParamDef("time_limit", "Time limit (s)", "120", ParamWidget.NUMBER)
            }),
    PICK_POCKET("Pickpocketing", "\uD83D\uDC5C", 0xFFC07000, Category.INTERACTION,
            new ParamDef[]{
                    new ParamDef("npc_name", "Target NPC", "", ParamWidget.DROPDOWN_NPC_NAME),
                    new ParamDef("difficulty", "Difficulty", "2", ParamWidget.DROPDOWN_DIFFICULTY)
            }),
    CALL_NPC("Call NPC", "\uD83D\uDCF1", 0xFFE5A800, Category.INTERACTION,
            new ParamDef[]{
                    new ParamDef("npc_name", "NPC", "", ParamWidget.DROPDOWN_NPC_NAME),
                    new ParamDef("dialog_id", "Dialogue ID", "call_default", ParamWidget.TEXT)
            }),
    REPAIR_ITEM("Repair item", "\uD83D\uDD27", 0xFFB35A00, Category.INTERACTION,
            new ParamDef[]{
                    new ParamDef("item_id", "Item", "minecraft:iron_sword", ParamWidget.TEXT),
                    new ParamDef("plot_id", "Workshop", "", ParamWidget.DROPDOWN_PLOT)
            }),
    INSTALL_DEVICE("Install device", "\uD83D\uDCE1", 0xFF9E4B00, Category.INTERACTION,
            new ParamDef[]{
                    new ParamDef("device_type", "Type (WANZE/KAMERA/BOMBE)", "WANZE", ParamWidget.TEXT),
                    new ParamDef("plot_id", "Target location", "", ParamWidget.DROPDOWN_PLOT),
                    new ParamDef("difficulty", "Difficulty", "2", ParamWidget.DROPDOWN_DIFFICULTY)
            }),

    // ═══════════════════════════════════════════════════════════
    // ROBBERY (11)
    // ═══════════════════════════════════════════════════════════
    ROB_STORE("Rob store", "!", 0xFFE74C3C, Category.ROBBERY,
            new ParamDef[]{
                    new ParamDef("plot_id", "Store", "", ParamWidget.DROPDOWN_PLOT),
                    new ParamDef("difficulty", "Difficulty", "1", ParamWidget.DROPDOWN_DIFFICULTY),
                    new ParamDef("time_limit", "Time limit (s)", "120", ParamWidget.NUMBER)
            }),
    ROB_BANK("Rob bank", "B", 0xFFC0392B, Category.ROBBERY,
            new ParamDef[]{
                    new ParamDef("plot_id", "Bank", "", ParamWidget.DROPDOWN_PLOT),
                    new ParamDef("difficulty", "Difficulty", "3", ParamWidget.DROPDOWN_DIFFICULTY),
                    new ParamDef("time_limit", "Time limit (s)", "180", ParamWidget.NUMBER)
            }),
    ROB_JEWELRY("Rob jeweler", "J", 0xFFAF7AC5, Category.ROBBERY,
            new ParamDef[]{
                    new ParamDef("plot_id", "Jeweler", "", ParamWidget.DROPDOWN_PLOT),
                    new ParamDef("difficulty", "Difficulty", "2", ParamWidget.DROPDOWN_DIFFICULTY),
                    new ParamDef("time_limit", "Time limit (s)", "150", ParamWidget.NUMBER)
            }),
    ROB_GAS_STATION("Rob gas station", "T", 0xFFD35400, Category.ROBBERY,
            new ParamDef[]{
                    new ParamDef("plot_id", "Gas station", "", ParamWidget.DROPDOWN_PLOT),
                    new ParamDef("difficulty", "Difficulty", "1", ParamWidget.DROPDOWN_DIFFICULTY),
                    new ParamDef("time_limit", "Time limit (s)", "90", ParamWidget.NUMBER)
            }),
    ROB_PLOT("Raid plot", "R", 0xFFB03A2E, Category.ROBBERY,
            new ParamDef[]{
                    new ParamDef("plot_id", "Plot", "", ParamWidget.DROPDOWN_PLOT),
                    new ParamDef("difficulty", "Difficulty", "2", ParamWidget.DROPDOWN_DIFFICULTY),
                    new ParamDef("time_limit", "Time limit (s)", "120", ParamWidget.NUMBER)
            }),
    CRACK_SAFE("Crack safe", "K", 0xFF7F8C8D, Category.ROBBERY,
            new ParamDef[]{
                    new ParamDef("difficulty", "Difficulty", "2", ParamWidget.DROPDOWN_DIFFICULTY),
                    new ParamDef("time_limit", "Time limit (s)", "60", ParamWidget.NUMBER)
            }),
    HACK_SYSTEM("Hack system", "H", 0xFF2C3E50, Category.ROBBERY,
            new ParamDef[]{
                    new ParamDef("difficulty", "Difficulty", "2", ParamWidget.DROPDOWN_DIFFICULTY)
            }),
    ROB_NPC("Rob NPC", "N", 0xFFCB4335, Category.ROBBERY,
            new ParamDef[]{
                    new ParamDef("npc_name", "NPC", "", ParamWidget.DROPDOWN_NPC_NAME),
                    new ParamDef("difficulty", "Difficulty", "2", ParamWidget.DROPDOWN_DIFFICULTY)
            }),
    PLANT_BOMB("Plant bomb", "Q", 0xFFB71C1C, Category.ROBBERY,
            new ParamDef[]{
                    new ParamDef("plot_id", "Plot", "", ParamWidget.DROPDOWN_PLOT),
                    new ParamDef("timer", "Timer (s)", "30", ParamWidget.NUMBER)
            }),
    KIDNAP_NPC("Kidnap NPC", "E", 0xFF922B21, Category.ROBBERY,
            new ParamDef[]{
                    new ParamDef("npc_name", "NPC", "", ParamWidget.DROPDOWN_NPC_NAME),
                    new ParamDef("plot_id", "Target hideout", "", ParamWidget.DROPDOWN_PLOT)
            }),
    SABOTAGE("Sabotage", "S", 0xFF943126, Category.ROBBERY,
            new ParamDef[]{
                    new ParamDef("plot_id", "Plot", "", ParamWidget.DROPDOWN_PLOT),
                    new ParamDef("difficulty", "Difficulty", "2", ParamWidget.DROPDOWN_DIFFICULTY)
            }),
    ROB_CASINO("Rob casino", "\u265E", 0xFF7B241C, Category.ROBBERY,
            new ParamDef[]{
                    new ParamDef("plot_id", "Casino", "", ParamWidget.DROPDOWN_PLOT),
                    new ParamDef("difficulty", "Difficulty", "4", ParamWidget.DROPDOWN_DIFFICULTY),
                    new ParamDef("time_limit", "Time limit (s)", "300", ParamWidget.NUMBER)
            }),
    ROB_ARMORED_CAR("Rob armored truck", "\u26A0", 0xFF6E2C0A, Category.ROBBERY,
            new ParamDef[]{
                    new ParamDef("vehicle_type", "Truck type", "TRUCK", ParamWidget.DROPDOWN_VEHICLE),
                    new ParamDef("difficulty", "Difficulty", "4", ParamWidget.DROPDOWN_DIFFICULTY)
            }),
    ROB_PHARMACY("Rob pharmacy", "+", 0xFF78281F, Category.ROBBERY,
            new ParamDef[]{
                    new ParamDef("plot_id", "Pharmacy", "", ParamWidget.DROPDOWN_PLOT),
                    new ParamDef("difficulty", "Difficulty", "2", ParamWidget.DROPDOWN_DIFFICULTY),
                    new ParamDef("time_limit", "Time limit (s)", "90", ParamWidget.NUMBER)
            }),
    TAKE_HOSTAGE("Take hostage", "\u2620", 0xFF641E16, Category.ROBBERY,
            new ParamDef[]{
                    new ParamDef("npc_name", "Hostage NPC", "", ParamWidget.DROPDOWN_NPC_NAME),
                    new ParamDef("ransom", "Ransom", "10000", ParamWidget.NUMBER)
            }),
    BLOW_WALL("Blast wall", "\uD83D\uDCA5", 0xFF4A235A, Category.ROBBERY,
            new ParamDef[]{
                    new ParamDef("plot_id", "Destination", "", ParamWidget.DROPDOWN_PLOT),
                    new ParamDef("explosive_amount", "Explosive amount", "1", ParamWidget.NUMBER)
            }),

    // ═══════════════════════════════════════════════════════════
    // SURVIVAL (5)
    // ═══════════════════════════════════════════════════════════
    SURVIVE_TIME("Survive for time", "Z", 0xFF9B59B6, Category.SURVIVAL,
            new ParamDef[]{
                    new ParamDef("duration", "Duration (s)", "60", ParamWidget.NUMBER)
            }),
    ESCAPE_ZONE("Escape zone", "F", 0xFF8E44AD, Category.SURVIVAL,
            new ParamDef[]{
                    new ParamDef("plot_id", "Escape area", "", ParamWidget.DROPDOWN_PLOT),
                    new ParamDef("radius", "Radius", "50", ParamWidget.NUMBER)
            }),
    EVADE_POLICE("Evade police", "P", 0xFF1ABC9C, Category.SURVIVAL,
            new ParamDef[]{
                    new ParamDef("wanted_level", "Wanted level", "2", ParamWidget.NUMBER),
                    new ParamDef("duration", "Duration (s)", "120", ParamWidget.NUMBER)
            }),
    HIDE_FROM_POLICE("Hide from police", "H", 0xFF7D3C98, Category.SURVIVAL,
            new ParamDef[]{
                    new ParamDef("duration", "Duration (s)", "90", ParamWidget.NUMBER),
                    new ParamDef("plot_id", "Hiding area", "", ParamWidget.DROPDOWN_PLOT)
            }),
    LOSE_WANTED("Lose wanted level", "W", 0xFF6C3483, Category.SURVIVAL,
            new ParamDef[]{
                    new ParamDef("target_level", "Target level", "0", ParamWidget.NUMBER)
            }),
    HEAL_TO_FULL("Heal fully", "+", 0xFF8E44AD, Category.SURVIVAL,
            new ParamDef[]{
                    new ParamDef("min_hearts", "Min. hearts", "10", ParamWidget.NUMBER)
            }),
    AVOID_DETECTION("Stay undetected", "\uD83D\uDC41", 0xFF6C3483, Category.SURVIVAL,
            new ParamDef[]{
                    new ParamDef("duration", "Duration (s)", "60", ParamWidget.NUMBER),
                    new ParamDef("plot_id", "Area", "", ParamWidget.DROPDOWN_PLOT)
            }),
    SURVIVE_WITH_HP("Survive with HP", "\u2665", 0xFF5B2C6F, Category.SURVIVAL,
            new ParamDef[]{
                    new ParamDef("min_hp_percent", "Min. HP (%)", "50", ParamWidget.NUMBER),
                    new ParamDef("duration", "Duration (s)", "120", ParamWidget.NUMBER)
            }),
    TAKE_COVER("Take cover", "\u26F4", 0xFF4A235A, Category.SURVIVAL,
            new ParamDef[]{
                    new ParamDef("plot_id", "Cover location", "", ParamWidget.DROPDOWN_PLOT),
                    new ParamDef("duration", "Duration (s)", "30", ParamWidget.NUMBER)
            }),
    OUTRUN_VEHICLE("Shake off pursuers", "\uD83C\uDFC3", 0xFF76448A, Category.SURVIVAL,
            new ParamDef[]{
                    new ParamDef("vehicle_type", "Pursuer type", "CAR", ParamWidget.DROPDOWN_VEHICLE),
                    new ParamDef("time_limit", "Time limit (s)", "90", ParamWidget.NUMBER)
            }),

    // ═══════════════════════════════════════════════════════════
    // COMBAT (6)
    // ═══════════════════════════════════════════════════════════
    KILL_MOBS("Defeat enemies", "X", 0xFF34495E, Category.COMBAT,
            new ParamDef[]{
                    new ParamDef("entity_type", "Enemy type", "zombie", ParamWidget.DROPDOWN_ENTITY),
                    new ParamDef("count", "Count", "5", ParamWidget.NUMBER)
            }),
    DEFEND_AREA("Defend area", "V", 0xFF196F3D, Category.COMBAT,
            new ParamDef[]{
                    new ParamDef("plot_id", "Area", "", ParamWidget.DROPDOWN_PLOT),
                    new ParamDef("duration", "Duration (s)", "180", ParamWidget.NUMBER)
            }),
    FIGHT_NPC("Defeat NPC", "F", 0xFF2C3E50, Category.COMBAT,
            new ParamDef[]{
                    new ParamDef("npc_name", "NPC", "", ParamWidget.DROPDOWN_NPC_NAME),
                    new ParamDef("difficulty", "Difficulty", "2", ParamWidget.DROPDOWN_DIFFICULTY)
            }),
    PROTECT_NPC("Protect NPC", "B", 0xFF1A5276, Category.COMBAT,
            new ParamDef[]{
                    new ParamDef("npc_name", "NPC", "", ParamWidget.DROPDOWN_NPC_NAME),
                    new ParamDef("duration", "Duration (s)", "120", ParamWidget.NUMBER)
            }),
    AMBUSH("Ambush", "A", 0xFF283747, Category.COMBAT,
            new ParamDef[]{
                    new ParamDef("plot_id", "Place", "", ParamWidget.DROPDOWN_PLOT),
                    new ParamDef("entity_type", "Enemy type", "zombie", ParamWidget.DROPDOWN_ENTITY),
                    new ParamDef("count", "Count", "3", ParamWidget.NUMBER)
            }),
    GANG_FIGHT("Gang fight", "G", 0xFF1B2631, Category.COMBAT,
            new ParamDef[]{
                    new ParamDef("plot_id", "Area", "", ParamWidget.DROPDOWN_PLOT),
                    new ParamDef("duration", "Duration (s)", "300", ParamWidget.NUMBER),
                    new ParamDef("difficulty", "Difficulty", "3", ParamWidget.DROPDOWN_DIFFICULTY)
            }),
    KILL_WITH_WEAPON("Kill with weapon", "W", 0xFF273746, Category.COMBAT,
            new ParamDef[]{
                    new ParamDef("weapon_id", "Weapon (item ID)", "schedulemc:pistol", ParamWidget.TEXT),
                    new ParamDef("count", "Count", "5", ParamWidget.NUMBER)
            }),
    HEADSHOT("Score headshots", "\uD83C\uDFAF", 0xFF212F3D, Category.COMBAT,
            new ParamDef[]{
                    new ParamDef("count", "Count", "3", ParamWidget.NUMBER)
            }),
    MELEE_FIGHT("Win melee fight", "\u2694", 0xFF1C2833, Category.COMBAT,
            new ParamDef[]{
                    new ParamDef("entity_type", "Enemy type", "zombie", ParamWidget.DROPDOWN_ENTITY),
                    new ParamDef("count", "Count", "5", ParamWidget.NUMBER)
            }),
    SUPPRESS_AREA("Suppress area with gunfire", "~", 0xFF17202A, Category.COMBAT,
            new ParamDef[]{
                    new ParamDef("plot_id", "Area", "", ParamWidget.DROPDOWN_PLOT),
                    new ParamDef("duration", "Duration (s)", "60", ParamWidget.NUMBER)
            }),
    CAPTURE_ENEMY("Capture enemies", "\u26D3", 0xFF1A252F, Category.COMBAT,
            new ParamDef[]{
                    new ParamDef("npc_name", "Target NPC", "", ParamWidget.DROPDOWN_NPC_NAME),
                    new ParamDef("difficulty", "Difficulty", "3", ParamWidget.DROPDOWN_DIFFICULTY)
            }),

    // ═══════════════════════════════════════════════════════════
    // ECONOMY (6)
    // ═══════════════════════════════════════════════════════════
    EARN_MONEY("Earn money", "$", 0xFFD4AC0D, Category.ECONOMY,
            new ParamDef[]{
                    new ParamDef("amount", "Amount", "1000", ParamWidget.NUMBER)
            }),
    SELL_ITEMS("Sell items", "W", 0xFF17A589, Category.ECONOMY,
            new ParamDef[]{
                    new ParamDef("item_id", "Item", "minecraft:diamond", ParamWidget.TEXT),
                    new ParamDef("amount", "Amount", "10", ParamWidget.NUMBER)
            }),
    LAUNDER_MONEY("Money laundering", "L", 0xFFB8860B, Category.ECONOMY,
            new ParamDef[]{
                    new ParamDef("amount", "Amount", "5000", ParamWidget.NUMBER),
                    new ParamDef("plot_id", "Place", "", ParamWidget.DROPDOWN_PLOT),
                    new ParamDef("fee_percent", "Fee (%)", "10", ParamWidget.NUMBER)
            }),
    COLLECT_DEBT("Collect debt", "S", 0xFFAA8800, Category.ECONOMY,
            new ParamDef[]{
                    new ParamDef("npc_name", "Debtor", "", ParamWidget.DROPDOWN_NPC_NAME),
                    new ParamDef("amount", "Amount", "2000", ParamWidget.NUMBER)
            }),
    BUY_PROPERTY("Buy plot", "H", 0xFF9A7D0A, Category.ECONOMY,
            new ParamDef[]{
                    new ParamDef("plot_id", "Plot", "", ParamWidget.DROPDOWN_PLOT)
            }),
    PAY_NPC("Pay NPC", "B", 0xFF7D6608, Category.ECONOMY,
            new ParamDef[]{
                    new ParamDef("npc_name", "NPC", "", ParamWidget.DROPDOWN_NPC_NAME),
                    new ParamDef("amount", "Amount", "500", ParamWidget.NUMBER)
            }),
    INVEST_MONEY("Invest money", "\u25B2", 0xFFB7950B, Category.ECONOMY,
            new ParamDef[]{
                    new ParamDef("plot_id", "Business", "", ParamWidget.DROPDOWN_PLOT),
                    new ParamDef("amount", "Investment", "5000", ParamWidget.NUMBER)
            }),
    COLLECT_RENT("Collect rent", "\uD83C\uDFE0", 0xFFA0840A, Category.ECONOMY,
            new ParamDef[]{
                    new ParamDef("plot_id", "Property", "", ParamWidget.DROPDOWN_PLOT),
                    new ParamDef("expected_amount", "Expected amount", "1000", ParamWidget.NUMBER)
            }),
    BRIBE_NPC("Bribe NPC", "\uD83D\uDCB0", 0xFF8A7308, Category.ECONOMY,
            new ParamDef[]{
                    new ParamDef("npc_name", "NPC", "", ParamWidget.DROPDOWN_NPC_NAME),
                    new ParamDef("bribe_amount", "Bribe", "2000", ParamWidget.NUMBER)
            }),
    NEGOTIATE("Negotiate", "\uD83E\uDD1D", 0xFF756207, Category.ECONOMY,
            new ParamDef[]{
                    new ParamDef("npc_name", "Negotiation partner", "", ParamWidget.DROPDOWN_NPC_NAME),
                    new ParamDef("target_price", "Target price", "5000", ParamWidget.NUMBER),
                    new ParamDef("difficulty", "Difficulty", "2", ParamWidget.DROPDOWN_DIFFICULTY)
            }),
    EXTORT_BUSINESS("Extort business", "\u2762", 0xFF5E5005, Category.ECONOMY,
            new ParamDef[]{
                    new ParamDef("plot_id", "Business", "", ParamWidget.DROPDOWN_PLOT),
                    new ParamDef("demand_amount", "Demand", "3000", ParamWidget.NUMBER),
                    new ParamDef("difficulty", "Difficulty", "2", ParamWidget.DROPDOWN_DIFFICULTY)
            }),

    // ═══════════════════════════════════════════════════════════
    // MISC (9)
    // ═══════════════════════════════════════════════════════════
    WAIT_TIME("Wait", ".", 0xFF95A5A6, Category.MISC,
            new ParamDef[]{
                    new ParamDef("duration", "Duration (s)", "30", ParamWidget.NUMBER)
            }),
    PATROL_ROUTE("Patrol", "L", 0xFF5D6D7E, Category.MISC,
            new ParamDef[]{
                    new ParamDef("plot_from", "From", "", ParamWidget.DROPDOWN_PLOT),
                    new ParamDef("plot_to", "To", "", ParamWidget.DROPDOWN_PLOT),
                    new ParamDef("duration", "Duration (s)", "120", ParamWidget.NUMBER)
            }),
    CHECKPOINT("Checkpoint", "C", 0xFF7F8C8D, Category.MISC,
            new ParamDef[]{}),
    RANDOM_EVENT("Random event", "?", 0xFF839192, Category.MISC,
            new ParamDef[]{
                    new ParamDef("chance", "Chance (%)", "50", ParamWidget.NUMBER),
                    new ParamDef("event_type", "Event", "POLICE_CHECK", ParamWidget.DROPDOWN_EVENT)
            }),
    SEND_MESSAGE("Send message", "N", 0xFFAAB7B8, Category.MISC,
            new ParamDef[]{
                    new ParamDef("text", "Text", "Mission objective!", ParamWidget.TEXT),
                    new ParamDef("color", "Color", "YELLOW", ParamWidget.DROPDOWN_COLOR)
            }),
    PLAY_SOUND("Play sound", "S", 0xFF85929E, Category.MISC,
            new ParamDef[]{
                    new ParamDef("sound_id", "Sound", "minecraft:entity.experience_orb.pickup", ParamWidget.TEXT)
            }),
    SPAWN_ENTITY("Spawn entity", "E", 0xFF717D7E, Category.MISC,
            new ParamDef[]{
                    new ParamDef("entity_type", "Entity type", "zombie", ParamWidget.DROPDOWN_ENTITY),
                    new ParamDef("count", "Count", "3", ParamWidget.NUMBER),
                    new ParamDef("plot_id", "Place", "", ParamWidget.DROPDOWN_PLOT)
            }),
    TELEPORT("Teleport", "T", 0xFF566573, Category.MISC,
            new ParamDef[]{
                    new ParamDef("x", "X", "0", ParamWidget.COORD),
                    new ParamDef("y", "Y", "64", ParamWidget.COORD),
                    new ParamDef("z", "Z", "0", ParamWidget.COORD)
            }),
    SET_WAYPOINT("Set waypoint", "W", 0xFF626567, Category.MISC,
            new ParamDef[]{
                    new ParamDef("name", "Name", "Destination", ParamWidget.TEXT),
                    new ParamDef("x", "X", "0", ParamWidget.COORD),
                    new ParamDef("y", "Y", "64", ParamWidget.COORD),
                    new ParamDef("z", "Z", "0", ParamWidget.COORD)
            }),
    SET_FLAG("Set mission flag", "\u2691", 0xFF7B7D7D, Category.MISC,
            new ParamDef[]{
                    new ParamDef("flag_key", "Flag name", "custom_flag", ParamWidget.TEXT),
                    new ParamDef("flag_value", "Value", "1", ParamWidget.TEXT)
            }),
    RADIO_CALL("Radio call", "\uD83D\uDCFB", 0xFF717D7E, Category.MISC,
            new ParamDef[]{
                    new ParamDef("caller", "Caller name", "Boss", ParamWidget.TEXT),
                    new ParamDef("message", "Message", "Well done.", ParamWidget.TEXT)
            }),
    TAKE_PHOTO("Take photo", "\uD83D\uDCF7", 0xFF616A6B, Category.MISC,
            new ParamDef[]{
                    new ParamDef("target", "Target (NPC/plot/text)", "", ParamWidget.TEXT),
                    new ParamDef("radius", "Maximum distance", "10", ParamWidget.NUMBER)
            }),
    TRIGGER_ALARM("Trigger alarm", "\uD83D\uDEA8", 0xFF515A5A, Category.MISC,
            new ParamDef[]{
                    new ParamDef("plot_id", "Building", "", ParamWidget.DROPDOWN_PLOT),
                    new ParamDef("alarm_type", "Type (POLICE/PRIVAT/BRAND)", "POLICE", ParamWidget.TEXT)
            }),
    UNLOCK_DOOR("Open door", "\uD83D\uDEAA", 0xFF424949, Category.MISC,
            new ParamDef[]{
                    new ParamDef("lock_id", "Lock", "", ParamWidget.DROPDOWN_LOCK),
                    new ParamDef("method", "Method (CODE/SCHLUESSEL/HACK)", "CODE", ParamWidget.TEXT)
            }),
    SECRET_BLOCK_LIST("Choose secret block", "\uD83D\uDD10", 0xFF37474F, Category.MISC,
            new ParamDef[]{
                    new ParamDef("lock_id", "Secret Door/Hatch/Switch", "", ParamWidget.DROPDOWN_LOCK)
            }),

    // ═══════════════════════════════════════════════════════════
    // VEHICLE (3)
    // ═══════════════════════════════════════════════════════════
    CHASE_VEHICLE("Chase vehicle", "V", 0xFF1565C0, Category.VEHICLE,
            new ParamDef[]{
                    new ParamDef("vehicle_type", "Vehicle", "CAR", ParamWidget.DROPDOWN_VEHICLE),
                    new ParamDef("duration", "Duration (s)", "120", ParamWidget.NUMBER)
            }),
    RACE("Drive race", "R", 0xFF1976D2, Category.VEHICLE,
            new ParamDef[]{
                    new ParamDef("plot_from", "Start", "", ParamWidget.DROPDOWN_PLOT),
                    new ParamDef("plot_to", "Destination", "", ParamWidget.DROPDOWN_PLOT)
            }),
    VEHICLE_DELIVERY("Deliver vehicle", "D", 0xFF1E88E5, Category.VEHICLE,
            new ParamDef[]{
                    new ParamDef("vehicle_type", "Vehicle", "CAR", ParamWidget.DROPDOWN_VEHICLE),
                    new ParamDef("plot_id", "Destination", "", ParamWidget.DROPDOWN_PLOT)
            }),
    ESCAPE_IN_VEHICLE("Flee in vehicle", "\uD83D\uDE97", 0xFF1565C0, Category.VEHICLE,
            new ParamDef[]{
                    new ParamDef("vehicle_type", "Vehicle", "CAR", ParamWidget.DROPDOWN_VEHICLE),
                    new ParamDef("plot_id", "Escape location", "", ParamWidget.DROPDOWN_PLOT)
            }),
    PARK_VEHICLE("Park vehicle", "P", 0xFF1451A8, Category.VEHICLE,
            new ParamDef[]{
                    new ParamDef("vehicle_type", "Vehicle", "CAR", ParamWidget.DROPDOWN_VEHICLE),
                    new ParamDef("plot_id", "Parking spot", "", ParamWidget.DROPDOWN_PLOT),
                    new ParamDef("radius", "Radius", "5", ParamWidget.NUMBER)
            }),
    HIJACK_VEHICLE("Hijack vehicle", "H", 0xFF123E88, Category.VEHICLE,
            new ParamDef[]{
                    new ParamDef("vehicle_type", "Vehicle", "CAR", ParamWidget.DROPDOWN_VEHICLE),
                    new ParamDef("difficulty", "Difficulty", "2", ParamWidget.DROPDOWN_DIFFICULTY)
            }),
    REPAIR_VEHICLE("Repair vehicle", "\uD83D\uDD27", 0xFF0F3470, Category.VEHICLE,
            new ParamDef[]{
                    new ParamDef("vehicle_type", "Vehicle", "CAR", ParamWidget.DROPDOWN_VEHICLE),
                    new ParamDef("plot_id", "Workshop", "", ParamWidget.DROPDOWN_PLOT)
            }),
    FUEL_VEHICLE("Refuel vehicle", "\u26FD", 0xFF0D2A58, Category.VEHICLE,
            new ParamDef[]{
                    new ParamDef("vehicle_type", "Vehicle", "CAR", ParamWidget.DROPDOWN_VEHICLE),
                    new ParamDef("plot_id", "Gas station", "", ParamWidget.DROPDOWN_PLOT)
            }),

    // ═══════════════════════════════════════════════════════════
    // STEALTH (3)
    // ═══════════════════════════════════════════════════════════
    SNEAK_PAST("Sneak past", "S", 0xFF546E7A, Category.STEALTH,
            new ParamDef[]{
                    new ParamDef("plot_id", "Area", "", ParamWidget.DROPDOWN_PLOT),
                    new ParamDef("difficulty", "Difficulty", "2", ParamWidget.DROPDOWN_DIFFICULTY)
            }),
    DISGUISE("Disguise", "V", 0xFF607D8B, Category.STEALTH,
            new ParamDef[]{
                    new ParamDef("outfit", "Outfit", "POLICE_OFFICER", ParamWidget.DROPDOWN_OUTFIT)
            }),
    DISTRACT_NPC("Distract NPC", "A", 0xFF78909C, Category.STEALTH,
            new ParamDef[]{
                    new ParamDef("npc_name", "NPC", "", ParamWidget.DROPDOWN_NPC_NAME),
                    new ParamDef("method", "Method", "DISTRACTION", ParamWidget.DROPDOWN_METHOD)
            }),
    TAIL_NPC("Tail NPC", "\uD83D\uDC64", 0xFF4D6570, Category.STEALTH,
            new ParamDef[]{
                    new ParamDef("npc_name", "Target NPC", "", ParamWidget.DROPDOWN_NPC_NAME),
                    new ParamDef("duration", "Duration (s)", "120", ParamWidget.NUMBER),
                    new ParamDef("max_distance", "Max. distance", "15", ParamWidget.NUMBER)
            }),
    HACK_CAMERA("Hack security camera", "\uD83D\uDCF9", 0xFF415A65, Category.STEALTH,
            new ParamDef[]{
                    new ParamDef("plot_id", "Building", "", ParamWidget.DROPDOWN_PLOT),
                    new ParamDef("difficulty", "Difficulty", "2", ParamWidget.DROPDOWN_DIFFICULTY)
            }),
    PLANT_BUG("Plant bug", "\uD83D\uDC1B", 0xFF364F58, Category.STEALTH,
            new ParamDef[]{
                    new ParamDef("plot_id", "Target room", "", ParamWidget.DROPDOWN_PLOT),
                    new ParamDef("difficulty", "Difficulty", "2", ParamWidget.DROPDOWN_DIFFICULTY)
            }),
    AVOID_GUARDS("Bypass guards", "\uD83D\uDEAB", 0xFF293F4A, Category.STEALTH,
            new ParamDef[]{
                    new ParamDef("plot_id", "Area", "", ParamWidget.DROPDOWN_PLOT),
                    new ParamDef("guard_count", "Guard count", "3", ParamWidget.NUMBER)
            }),
    SILENTLY_ELIMINATE("Take out silently", "\uD83E\uDD35", 0xFF1C2A33, Category.STEALTH,
            new ParamDef[]{
                    new ParamDef("npc_name", "Target NPC", "", ParamWidget.DROPDOWN_NPC_NAME),
                    new ParamDef("method", "Method", "DISTRACTION", ParamWidget.DROPDOWN_METHOD)
            }),

    // ═══════════════════════════════════════════════════════════
    // SPECIAL (nicht in Palette, automatisch im Editor)
    // ═══════════════════════════════════════════════════════════
    START("Start", "\u25B6", 0xFF2ECC71, Category.SPECIAL, new ParamDef[]{}),
    REWARD("Reward", "\u2605", 0xFFFFD700, Category.SPECIAL,
            new ParamDef[]{
                    new ParamDef("xp", "XP", "100", ParamWidget.NUMBER),
                    new ParamDef("money", "Money", "5000", ParamWidget.NUMBER)
            }),

    // ═══════════════════════════════════════════════════════════
    // STORY / SPIELER-MISSIONEN (7 Bloecke)
    // Konfigurationsbausteine fuer Spieler-Missionen (MAIN/SIDE).
    // Werden im Editor als normale Bloecke verwendet; beim Speichern
    // extrahiert der Server die Parameter in eine MissionDefinition.
    // ═══════════════════════════════════════════════════════════
    MISSION_INFO("Mission info", "\u24D8", 0xFF00BCD4, Category.STORY,
            new ParamDef[]{
                    new ParamDef("description", "Description", "Description here...", ParamWidget.TEXT),
                    new ParamDef("npc_giver", "Quest giver NPC", "", ParamWidget.DROPDOWN_NPC_NAME)
            }),
    MISSION_PREREQ("Prerequisite", "\u2934", 0xFF009688, Category.STORY,
            new ParamDef[]{
                    new ParamDef("prereq_id", "Mission ID", "", ParamWidget.TEXT)
            }),
    MISSION_TRACKING("Tracking event", "\u2197", 0xFF4CAF50, Category.STORY,
            new ParamDef[]{
                    new ParamDef("tracking_key", "Tracking key", "item_collected", ParamWidget.DROPDOWN_TRACKING_KEY),
                    new ParamDef("target_amount", "Target amount", "1", ParamWidget.NUMBER)
            }),
    NPC_GIVE_MISSION("Accept job", "\uD83D\uDCCB", 0xFF26C6DA, Category.STORY,
            new ParamDef[]{
                    new ParamDef("npc_name", "NPC", "", ParamWidget.DROPDOWN_NPC_NAME),
                    new ParamDef("dialog_id", "Dialogue ID", "give_mission", ParamWidget.TEXT),
                    new ParamDef("dialog", "What the NPC says", "", ParamWidget.TEXT)
            }),
    NPC_COMPLETE_MISSION("Turn in job", "\u2714", 0xFF00ACC1, Category.STORY,
            new ParamDef[]{
                    new ParamDef("npc_name", "NPC", "", ParamWidget.DROPDOWN_NPC_NAME),
                    new ParamDef("dialog_id", "Dialogue ID", "complete_mission", ParamWidget.TEXT),
                    new ParamDef("dialog", "What the NPC says", "", ParamWidget.TEXT)
            }),
    MISSION_FAIL_COND("Abort condition", "\u2715", 0xFFEF5350, Category.STORY,
            new ParamDef[]{
                    new ParamDef("condition_key", "Condition", "player_died", ParamWidget.DROPDOWN_TRACKING_KEY),
                    new ParamDef("threshold", "Threshold", "1", ParamWidget.NUMBER),
                    new ParamDef("fail_message", "Error message", "", ParamWidget.TEXT)
            }),
    PLAYER_NOTIFY("Show hint", "\uD83D\uDCAC", 0xFF80DEEA, Category.STORY,
            new ParamDef[]{
                    new ParamDef("text", "Text", "Hint...", ParamWidget.TEXT),
                    new ParamDef("color", "Color", "YELLOW", ParamWidget.DROPDOWN_COLOR),
                    new ParamDef("persistent", "Permanent (0/1)", "0", ParamWidget.NUMBER)
            }),
    MISSION_TIMER("Timer", "\u23F1", 0xFF006064, Category.STORY,
            new ParamDef[]{
                    new ParamDef("time_limit", "Time limit (s)", "300", ParamWidget.NUMBER),
                    new ParamDef("fail_message", "Error message", "Time's up!", ParamWidget.TEXT)
            }),
    DIALOG_CHOICE("Dialogue choice", "\uD83D\uDCAC", 0xFF00838F, Category.STORY,
            new ParamDef[]{
                    new ParamDef("npc_name", "NPC", "", ParamWidget.DROPDOWN_NPC_NAME),
                    new ParamDef("question", "Question", "What do you want to do?", ParamWidget.TEXT),
                    new ParamDef("choice_a", "Option A", "Accept", ParamWidget.TEXT),
                    new ParamDef("choice_b", "Option B", "Decline", ParamWidget.TEXT)
            }),
    MISSION_STAGE("Mission section", "\u25B6\u25B6", 0xFF0097A7, Category.STORY,
            new ParamDef[]{
                    new ParamDef("stage_name", "Section name", "Part 2", ParamWidget.TEXT),
                    new ParamDef("notify_player", "Notify player (0/1)", "1", ParamWidget.NUMBER)
            }),
    GRANT_ITEM("Give item", "\uD83C\uDF81", 0xFF00ACC1, Category.STORY,
            new ParamDef[]{
                    new ParamDef("item_id", "Item ID", "minecraft:diamond", ParamWidget.TEXT),
                    new ParamDef("amount", "Amount", "1", ParamWidget.NUMBER),
                    new ParamDef("message", "Notification", "You received something!", ParamWidget.TEXT)
            }),
    SET_OBJECTIVE_TEXT("Set objective text", "\u270F", 0xFF26C6DA, Category.STORY,
            new ParamDef[]{
                    new ParamDef("objective_text", "Task text", "Go to the next objective.", ParamWidget.TEXT)
            }),

    // ═══════════════════════════════════════════════════════════
    // MAFIA (8) – Unterwelt-Hierarchie & Organisationsaufgaben
    // ═══════════════════════════════════════════════════════════
    CONTACT_BOSS("Contact boss", "\uD83D\uDC51", 0xFFAD1457, Category.MAFIA,
            new ParamDef[]{
                    new ParamDef("npc_name", "Boss NPC", "", ParamWidget.DROPDOWN_NPC_NAME),
                    new ParamDef("dialog_id", "Dialogue ID", "orders", ParamWidget.TEXT)
            }),
    GANG_MEETING("Gang meeting", "\uD83E\uDD1C", 0xFF9C1151, Category.MAFIA,
            new ParamDef[]{
                    new ParamDef("plot_id", "Meeting point", "", ParamWidget.DROPDOWN_PLOT),
                    new ParamDef("attendees", "Min. participants", "3", ParamWidget.NUMBER)
            }),
    TERRITORY_CLAIM("Claim territory", "\uD83C\uDFF4", 0xFF880E4F, Category.MAFIA,
            new ParamDef[]{
                    new ParamDef("plot_id", "Area", "", ParamWidget.DROPDOWN_PLOT),
                    new ParamDef("hold_time", "Hold time (s)", "300", ParamWidget.NUMBER)
            }),
    SEND_SOLDIER("Dispatch soldiers", "\uD83D\uDC82", 0xFF6A1140, Category.MAFIA,
            new ParamDef[]{
                    new ParamDef("npc_name", "Soldier NPC", "", ParamWidget.DROPDOWN_NPC_NAME),
                    new ParamDef("target_plot", "Destination", "", ParamWidget.DROPDOWN_PLOT),
                    new ParamDef("task", "Task", "Guard", ParamWidget.TEXT)
            }),
    ELIMINATE_RIVAL("Eliminate rivals", "\u2620", 0xFF4A0E2E, Category.MAFIA,
            new ParamDef[]{
                    new ParamDef("npc_name", "Target NPC", "", ParamWidget.DROPDOWN_NPC_NAME),
                    new ParamDef("difficulty", "Difficulty", "3", ParamWidget.DROPDOWN_DIFFICULTY)
            }),
    BRIBE_OFFICIAL("Bribe official", "\uD83D\uDD25", 0xFF880E4F, Category.MAFIA,
            new ParamDef[]{
                    new ParamDef("npc_name", "Official NPC", "", ParamWidget.DROPDOWN_NPC_NAME),
                    new ParamDef("bribe_amount", "Bribe", "5000", ParamWidget.NUMBER),
                    new ParamDef("favor", "Favor in return", "wanted_reduce", ParamWidget.TEXT)
            }),
    COLLECT_TRIBUTE("Collect tribute", "\uD83D\uDCB4", 0xFF9C1151, Category.MAFIA,
            new ParamDef[]{
                    new ParamDef("npc_name", "Tribute payer NPC", "", ParamWidget.DROPDOWN_NPC_NAME),
                    new ParamDef("amount", "Amount", "3000", ParamWidget.NUMBER)
            }),
    MAFIA_TRIAL("Mafia tribunal", "\u2696", 0xFFAD1457, Category.MAFIA,
            new ParamDef[]{
                    new ParamDef("plot_id", "Tribunal location", "", ParamWidget.DROPDOWN_PLOT),
                    new ParamDef("verdict", "Verdict (acquittal/penalty/death)", "STRAFE", ParamWidget.TEXT)
            }),

    // ═══════════════════════════════════════════════════════════
    // TECHNOLOGY (8) – Digital-Kriminalitaet & Ueberwachung
    // ═══════════════════════════════════════════════════════════
    HACK_NETWORK("Hack network", "\uD83D\uDD78", 0xFF006064, Category.TECHNOLOGY,
            new ParamDef[]{
                    new ParamDef("target_system", "Target system", "police_db", ParamWidget.TEXT),
                    new ParamDef("difficulty", "Difficulty", "3", ParamWidget.DROPDOWN_DIFFICULTY),
                    new ParamDef("time_limit", "Time limit (s)", "120", ParamWidget.NUMBER)
            }),
    CLONE_PHONE("Clone phone", "\uD83D\uDCF2", 0xFF00575B, Category.TECHNOLOGY,
            new ParamDef[]{
                    new ParamDef("npc_name", "Target NPC", "", ParamWidget.DROPDOWN_NPC_NAME),
                    new ParamDef("difficulty", "Difficulty", "2", ParamWidget.DROPDOWN_DIFFICULTY)
            }),
    TRACK_DEVICE("Set up tracking", "\uD83D\uDCE1", 0xFF004D55, Category.TECHNOLOGY,
            new ParamDef[]{
                    new ParamDef("target", "Target (NPC/vehicle)", "", ParamWidget.TEXT),
                    new ParamDef("duration", "Tracking duration (s)", "600", ParamWidget.NUMBER)
            }),
    INTERCEPT_CALL("Eavesdrop on communication", "\uD83D\uDCDE", 0xFF00434E, Category.TECHNOLOGY,
            new ParamDef[]{
                    new ParamDef("npc_name", "Target NPC", "", ParamWidget.DROPDOWN_NPC_NAME),
                    new ParamDef("info_type", "Sought information", "meeting_location", ParamWidget.TEXT)
            }),
    DECRYPT_FILE("Decrypt file", "\uD83D\uDD13", 0xFF00575B, Category.TECHNOLOGY,
            new ParamDef[]{
                    new ParamDef("file_id", "File ID", "encrypted_data", ParamWidget.TEXT),
                    new ParamDef("difficulty", "Difficulty", "4", ParamWidget.DROPDOWN_DIFFICULTY)
            }),
    INSTALL_MALWARE("Install malware", "\uD83D\uDDA5", 0xFF006064, Category.TECHNOLOGY,
            new ParamDef[]{
                    new ParamDef("plot_id", "Target system location", "", ParamWidget.DROPDOWN_PLOT),
                    new ParamDef("malware_type", "Type (SPYWARE/RANSOMWARE/BACKDOOR)", "BACKDOOR", ParamWidget.TEXT)
            }),
    DISABLE_SECURITY("Disable security system", "\uD83D\uDEAB", 0xFF004D55, Category.TECHNOLOGY,
            new ParamDef[]{
                    new ParamDef("plot_id", "Building", "", ParamWidget.DROPDOWN_PLOT),
                    new ParamDef("duration", "Disable duration (s)", "120", ParamWidget.NUMBER)
            }),
    DRONE_RECON("Drone reconnaissance", "\uD83D\uDE81", 0xFF00696E, Category.TECHNOLOGY,
            new ParamDef[]{
                    new ParamDef("plot_id", "Reconnaissance area", "", ParamWidget.DROPDOWN_PLOT),
                    new ParamDef("scan_time", "Scan duration (s)", "60", ParamWidget.NUMBER)
            }),

    // ═══════════════════════════════════════════════════════════
    // SOCIAL (8) – Manipulation, Ruf & Beziehungen
    // ═══════════════════════════════════════════════════════════
    INTIMIDATE_NPC("Intimidate NPC", "\uD83D\uDCAA", 0xFF4527A0, Category.SOCIAL,
            new ParamDef[]{
                    new ParamDef("npc_name", "Target NPC", "", ParamWidget.DROPDOWN_NPC_NAME),
                    new ParamDef("method", "Method", "DISTRACTION", ParamWidget.DROPDOWN_METHOD),
                    new ParamDef("goal", "Goal (SCHWEIGEN/KOOPERATION/FLUCHT)", "KOOPERATION", ParamWidget.TEXT)
            }),
    BEFRIEND_NPC("Befriend NPC", "\uD83E\uDD1D", 0xFF3D1A91, Category.SOCIAL,
            new ParamDef[]{
                    new ParamDef("npc_name", "NPC", "", ParamWidget.DROPDOWN_NPC_NAME),
                    new ParamDef("interactions", "Required interactions", "5", ParamWidget.NUMBER)
            }),
    SPREAD_RUMOR("Spread rumor", "\uD83D\uDDE3", 0xFF311782, Category.SOCIAL,
            new ParamDef[]{
                    new ParamDef("target_npc", "Target (about whom)", "", ParamWidget.DROPDOWN_NPC_NAME),
                    new ParamDef("rumor_type", "Type (VERRAT/SCHWAECHE/DIEBSTAHL)", "VERRAT", ParamWidget.TEXT),
                    new ParamDef("spread_count", "Number of NPCs to inform", "3", ParamWidget.NUMBER)
            }),
    BUILD_REPUTATION("Build reputation", "\u2B50", 0xFF4527A0, Category.SOCIAL,
            new ParamDef[]{
                    new ParamDef("plot_id", "Area", "", ParamWidget.DROPDOWN_PLOT),
                    new ParamDef("rep_type", "Reputation type (RESPEKT/ANGST/BELIEBT)", "RESPEKT", ParamWidget.TEXT),
                    new ParamDef("target_points", "Target points", "100", ParamWidget.NUMBER)
            }),
    BLACKMAIL_NPC("Blackmail NPC", "\uD83D\uDD0D", 0xFF37219A, Category.SOCIAL,
            new ParamDef[]{
                    new ParamDef("npc_name", "Target NPC", "", ParamWidget.DROPDOWN_NPC_NAME),
                    new ParamDef("leverage", "Leverage (INFO/FOTO/ZEUGE)", "INFO", ParamWidget.TEXT),
                    new ParamDef("demand", "Demand", "5000", ParamWidget.TEXT)
            }),
    RECRUIT_NPC("Recruit NPC", "\uD83D\uDC65", 0xFF3D1A91, Category.SOCIAL,
            new ParamDef[]{
                    new ParamDef("npc_name", "Candidate NPC", "", ParamWidget.DROPDOWN_NPC_NAME),
                    new ParamDef("offer", "Offer (money/protection/status)", "Money", ParamWidget.TEXT)
            }),
    CONVINCE_NPC("Persuade NPC", "\uD83D\uDCAC", 0xFF311782, Category.SOCIAL,
            new ParamDef[]{
                    new ParamDef("npc_name", "NPC", "", ParamWidget.DROPDOWN_NPC_NAME),
                    new ParamDef("argument", "Argument", "Cooperation pays off.", ParamWidget.TEXT),
                    new ParamDef("difficulty", "Difficulty", "2", ParamWidget.DROPDOWN_DIFFICULTY)
            }),
    WIN_TRUST("Gain trust", "\uD83E\uDD1C", 0xFF4527A0, Category.SOCIAL,
            new ParamDef[]{
                    new ParamDef("npc_name", "NPC/group", "", ParamWidget.DROPDOWN_NPC_NAME),
                    new ParamDef("tasks_needed", "Required tasks", "3", ParamWidget.NUMBER)
            }),

    // ═══════════════════════════════════════════════════════════
    // LOGIC (5) – Editor-Steuerung & Ablauf-Kontrolle
    // ═══════════════════════════════════════════════════════════
    COMMENT("Comment", "#", 0xFF546E7A, Category.LOGIC,
            new ParamDef[]{
                    new ParamDef("note", "Note", "Something happens here...", ParamWidget.TEXT)
            }),
    CONDITION_BRANCH("Conditional branch", "\u2194", 0xFF37474F, Category.LOGIC,
            new ParamDef[]{
                    new ParamDef("condition_key", "Condition", "player_died", ParamWidget.DROPDOWN_TRACKING_KEY),
                    new ParamDef("threshold", "Threshold", "1", ParamWidget.NUMBER),
                    new ParamDef("next_if_true", "Next ID (true)", "", ParamWidget.TEXT),
                    new ParamDef("next_if_false", "Next ID (false)", "", ParamWidget.TEXT)
            }),
    LOOP_REPEAT("Repeat loop", "\u21BA", 0xFF2E3F4A, Category.LOGIC,
            new ParamDef[]{
                    new ParamDef("target_id", "Repeat from block ID", "", ParamWidget.TEXT),
                    new ParamDef("count", "Repetitions", "3", ParamWidget.NUMBER)
            }),
    PARALLEL_HINT("Parallel task", "\u2551", 0xFF263238, Category.LOGIC,
            new ParamDef[]{
                    new ParamDef("parallel_ids", "Block IDs (comma-separated)", "", ParamWidget.TEXT),
                    new ParamDef("wait_all", "Wait for all (0/1)", "1", ParamWidget.NUMBER)
            }),
    SAVE_CHECKPOINT("Save point", "\uD83D\uDCBE", 0xFF455A64, Category.LOGIC,
            new ParamDef[]{
                    new ParamDef("checkpoint_id", "Checkpoint ID", "cp1", ParamWidget.TEXT)
            });

    private final String displayName;
    private final String icon;
    private final int color;
    private final Category category;
    private final ParamDef[] paramDefs;

    ObjectiveType(String displayName, String icon, int color, Category category, ParamDef[] paramDefs) {
        this.displayName = displayName;
        this.icon = icon;
        this.color = color;
        this.category = category;
        this.paramDefs = paramDefs;
    }

    public String getDisplayName() { return de.rolandsw.schedulemc.util.Tx.s(displayName); }

    /** Uebersetzbar: der Spieler sieht den Text in seiner Sprache. */
    public net.minecraft.network.chat.Component displayName() { return de.rolandsw.schedulemc.util.Tx.c(displayName); }
    /** Untranslated English source text (for server-side per-player translation). */
    public String getRawDisplayName() { return displayName; }
    public String getIcon() { return icon; }
    public int getColor() { return color; }
    public Category getCategory() { return category; }
    public ParamDef[] getParamDefs() { return paramDefs != null ? paramDefs.clone() : null; }

    public int getDarkerColor() {
        int r = Math.max(0, ((color >> 16) & 0xFF) - 40);
        int g = Math.max(0, ((color >> 8) & 0xFF) - 40);
        int b = Math.max(0, (color & 0xFF) - 40);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    // ═══════════════════════════════════════════════════════════
    // WIDGET-TYP (bestimmt Darstellung im Properties-Panel)
    // ═══════════════════════════════════════════════════════════

    public enum ParamWidget {
        TEXT,                    // Freitextfeld
        NUMBER,                  // Zahlenfeld mit +/- Buttons
        COORD,                   // Koordinate (farbig: X=rot, Y=gruen, Z=blau)
        DROPDOWN_NPC_NAME,       // NPC-Name aus Server-Daten
        DROPDOWN_NPC_TYPE,       // NPCType Enum
        DROPDOWN_MERCHANT_CAT,   // MerchantCategory Enum
        DROPDOWN_BANK_CAT,       // BankCategory Enum
        DROPDOWN_SERVICE_CAT,    // ServiceCategory Enum
        DROPDOWN_PLOT,           // Grundstueck aus Server-Daten
        DROPDOWN_PLOT_TYPE,      // PlotType Enum
        DROPDOWN_DIFFICULTY,     // Schwierigkeit 1-5
        DROPDOWN_ENTITY,         // Gegner-/Entity-Typ
        DROPDOWN_VEHICLE,        // Fahrzeugtyp
        DROPDOWN_OUTFIT,         // Verkleidungs-Outfit
        DROPDOWN_METHOD,         // Ablenkungs-Methode
        DROPDOWN_EVENT,          // Zufallsereignis-Typ
        DROPDOWN_COLOR,          // Nachrichtenfarbe
        DROPDOWN_LOCK,           // Tuer-Schloss aus Server-Daten (Lock-ID + Position)
        DROPDOWN_TRACKING_KEY    // Tracking-Schluessel fuer Spieler-Missionen
    }

    // ═══════════════════════════════════════════════════════════
    // KATEGORIE
    // ═══════════════════════════════════════════════════════════

    public enum Category {
        MOVEMENT("Movement", 0xFF3498DB),
        INTERACTION("Interaction", 0xFFF39C12),
        ROBBERY("Heist", 0xFFE74C3C),
        SURVIVAL("Survival", 0xFF9B59B6),
        COMBAT("Combat", 0xFF34495E),
        ECONOMY("Economy", 0xFFD4AC0D),
        MISC("Misc", 0xFF95A5A6),
        VEHICLE("Vehicle", 0xFF2196F3),
        STEALTH("Stealth", 0xFF607D8B),
        SPECIAL("Special", 0xFF2ECC71),
        STORY("Story / player missions", 0xFF00BCD4),
        MAFIA("Mafia / organization", 0xFFAD1457),
        TECHNOLOGY("Technology", 0xFF006064),
        SOCIAL("Social & manipulation", 0xFF4527A0),
        LOGIC("Logic / editor control", 0xFF37474F);

        private final String displayName;
        private final int color;

        Category(String displayName, int color) {
            this.displayName = displayName;
            this.color = color;
        }

        public String getDisplayName() { return de.rolandsw.schedulemc.util.Tx.s(displayName); }

        /** Uebersetzbar: der Spieler sieht den Text in seiner Sprache. */
        public net.minecraft.network.chat.Component displayName() { return de.rolandsw.schedulemc.util.Tx.c(displayName); }
        public int getColor() { return color; }
    }

    // ═══════════════════════════════════════════════════════════
    // PARAMETER-DEFINITION
    // ═══════════════════════════════════════════════════════════

    public record ParamDef(String key, String label, String defaultValue, ParamWidget widget) {
        @Override public String label() { return de.rolandsw.schedulemc.util.Tx.s(label); }
    }
}
