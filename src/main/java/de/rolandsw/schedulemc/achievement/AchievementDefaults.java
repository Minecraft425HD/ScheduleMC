package de.rolandsw.schedulemc.achievement;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Default unlock requirements of all achievements.
 * The effective values are configurable in the common config section {@code achievements}
 * (see ModConfigHandler) and in the in-game achievement config screen.
 */
public final class AchievementDefaults {

    private static final Map<String, Double> DEFAULTS;

    static {
        Map<String, Double> m = new LinkedHashMap<>();
        m.put("FIRST_EURO", 1.0D);
        m.put("RICH", 10000.0D);
        m.put("WEALTHY", 100000.0D);
        m.put("MILLIONAIRE", 1000000.0D);
        m.put("LOAN_MASTER", 10.0D);
        m.put("SAVINGS_KING", 50000.0D);
        m.put("BIG_SPENDER", 1000000.0D);
        m.put("FIRST_TRADE", 1.0D);
        m.put("FIRST_PROFIT", 1.0D);
        m.put("FIRST_LOSS", 1.0D);
        m.put("PROFIT_100", 100.0D);
        m.put("PROFIT_1K", 1000.0D);
        m.put("PROFIT_10K", 10000.0D);
        m.put("PROFIT_MASTER", 100000.0D);
        m.put("ACTIVE_TRADER", 50.0D);
        m.put("DAY_TRADER", 500.0D);
        m.put("WOLF_OF_MINECRAFT", 5000.0D);
        m.put("TRADING_GENIUS", 1.0D);
        m.put("BIG_LOSER", 5000.0D);
        m.put("PATIENT_INVESTOR", 100.0D);
        m.put("FIRST_CRIME", 1.0D);
        m.put("WANTED", 3.0D);
        m.put("MOST_WANTED", 5.0D);
        m.put("ESCAPE_ARTIST", 10.0D);
        m.put("PRISON_VETERAN", 10.0D);
        m.put("CLEAN_RECORD", 30.0D);
        m.put("HOBBYIST", 100.0D);
        m.put("FARMER", 100.0D);
        m.put("PRODUCER", 1000.0D);
        m.put("DRUG_LORD", 10000.0D);
        m.put("EMPIRE_BUILDER", 10.0D);
        m.put("FIRST_PLOT", 1.0D);
        m.put("PROPERTY_MOGUL", 5.0D);
        m.put("LANDLORD", 100000.0D);
        m.put("POPULAR", 50.0D);
        DEFAULTS = Collections.unmodifiableMap(m);
    }

    private AchievementDefaults() {}

    /** All achievement IDs with their default requirement, in registration order. */
    public static Map<String, Double> all() {
        return DEFAULTS;
    }

    public static double getDefault(String id) {
        return DEFAULTS.getOrDefault(id, 1.0D);
    }

    /** Maximum allowed value of the requirement in the config. */
    public static double getMax(String id) {
        return switch (id) {
            case "WANTED", "MOST_WANTED" -> 5.0D;
            case "TRADING_GENIUS" -> 100.0D;
            default -> 1_000_000_000_000.0D;
        };
    }

    /** Category of an achievement ID (matches the registration in AchievementManager). */
    public static AchievementCategory getCategory(String id) {
        return switch (id) {
            case "FIRST_CRIME", "WANTED", "MOST_WANTED", "ESCAPE_ARTIST", "PRISON_VETERAN", "CLEAN_RECORD" ->
                    AchievementCategory.CRIME;
            case "HOBBYIST", "FARMER", "PRODUCER", "DRUG_LORD", "EMPIRE_BUILDER" -> AchievementCategory.PRODUCTION;
            case "FIRST_PLOT", "PROPERTY_MOGUL", "LANDLORD", "POPULAR" -> AchievementCategory.SOCIAL;
            default -> AchievementCategory.ECONOMY;
        };
    }
}
