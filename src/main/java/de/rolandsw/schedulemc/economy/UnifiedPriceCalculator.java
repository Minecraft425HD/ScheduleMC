package de.rolandsw.schedulemc.economy;

import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

/**
 * EINHEITLICHE Preisberechnung für ALLE Produkte im gesamten Mod.
 *
 * Ersetzt die bisherigen zwei inkonsistenten Formeln:
 * - getBasePrice() = seedPrice / 10-20 (viel zu niedrig)
 * - calculatePrice() = seedPrice × 2.0-3.5 × quality × amount (zu hoch)
 *
 * NEUE EINHEITLICHE FORMEL:
 * finalPrice = referencePrice × qualityMultiplier × supplyDemandMultiplier
 *              × riskPremium × economyCycleMultiplier × eventMultiplier
 *
 * Der referencePrice wird aus dem Rohstoff-Invest + Arbeit + Marge berechnet
 * und ist so kalibriert, dass:
 * - Anfänger (Level 1-5) mit einfachen Produkten 50-80€/Tag verdienen
 * - Fortgeschrittene (Level 10-20) 150-300€/Tag
 * - Experten (Level 25-30) 400-800€/Tag
 * - Passive Einnahmen (Daily Reward, Gehalt) NICHT dominieren
 */
public class UnifiedPriceCalculator {

    private static final Logger LOGGER = LogUtils.getLogger();

    private UnifiedPriceCalculator() {
        // Utility class
    }

    // ═══════════════════════════════════════════════════════════
    // REFERENZ-PREISE (kalibriert auf Tagesgehalt-Basis)
    // ═══════════════════════════════════════════════════════════

    // ═══════════════════════════════════════════════════════════
    // MAIN-PREISBERECHNUNG
    // ═══════════════════════════════════════════════════════════

    /**
     * Berechnet den vereinheitlichten Verkaufspreis für ein Produkt.
     *
     * @param referencePrice          Basis-Referenzpreis des Produkts (aus Typ-Enum)
     * @param qualityMultiplier       Qualitäts-Multiplikator (aus Quality-Enum)
     * @param supplyDemandMultiplier  Angebot/Nachfrage-Multiplikator (aus MarketData)
     * @param riskMultiplier          Risiko-Aufschlag (aus RiskPremium, 1.0 für legal)
     * @param cycleMultiplier         Wirtschaftszyklus-Multiplikator (aus EconomyCycle)
     * @param eventMultiplier         Event-Multiplikator (aus PriceManager)
     * @param category                Item-Kategorie (für Preis-Grenzen)
     * @param amount                  Anzahl der Items
     * @return Finaler Preis (begrenzt durch PriceBounds)
     */
    public static double calculatePrice(double referencePrice, double qualityMultiplier,
                                         double supplyDemandMultiplier, double riskMultiplier,
                                         double cycleMultiplier, double eventMultiplier,
                                         ItemCategory category, int amount) {

        // Schritt 1: Basis-Preis mit Qualität
        double baseWithQuality = referencePrice * qualityMultiplier;

        // Schritt 2: Dynamische Multiplikatoren anwenden
        double dynamicPrice = baseWithQuality * supplyDemandMultiplier * cycleMultiplier * eventMultiplier;

        // Schritt 3: Risiko-Aufschlag (nur für illegale Produkte)
        double withRisk = dynamicPrice * riskMultiplier;

        // Schritt 4: Preis-Grenzen anwenden (pro Einheit)
        double clampedUnitPrice = PriceBounds.clamp(withRisk, referencePrice, category);

        // Schritt 5: Auf Menge multiplizieren
        double totalPrice = clampedUnitPrice * amount;

        LOGGER.debug("Price calc: ref={} × q={} × sd={} × risk={} × cycle={} × event={} = {} (×{} = {})",
                referencePrice, qualityMultiplier, supplyDemandMultiplier,
                riskMultiplier, cycleMultiplier, eventMultiplier,
                clampedUnitPrice, amount, totalPrice);

        return Math.max(ABSOLUTE_MIN_TOTAL, totalPrice);
    }

    // ═══════════════════════════════════════════════════════════
    // REFERENZ-PREIS-BERECHNUNG
    // ═══════════════════════════════════════════════════════════

    // ═══════════════════════════════════════════════════════════
    // EINKAUFS-PREIS (was Spieler für Rohstoffe zahlen)
    // ═══════════════════════════════════════════════════════════

    /**
     * Berechnet den Einkaufspreis für Samen/Rohstoffe/Maschinen.
     * Einkaufspreise haben weniger Volatilität als Verkaufspreise.
     *
     * @param baseShopPrice          Basis-Shop-Preis
     * @param supplyDemandMultiplier S&D Multiplikator (gedämpft)
     * @param cycleMultiplier        Wirtschaftszyklus
     * @param category               Item-Kategorie
     * @return Einkaufspreis
     */
    public static double calculateBuyPrice(double baseShopPrice, double supplyDemandMultiplier,
                                            double cycleMultiplier, ItemCategory category) {
        // Einkaufspreise sind weniger volatil (50% der S&D-Auswirkung)
        double dampedSD = 1.0 + (supplyDemandMultiplier - 1.0) * 0.5;
        double dampedCycle = 1.0 + (cycleMultiplier - 1.0) * 0.5;

        double price = baseShopPrice * dampedSD * dampedCycle;

        // Konfiszierungs-Risiko auf illegale Maschinen
        price *= RiskPremium.getConfiscationRiskMultiplier(category);

        return PriceBounds.clamp(price, baseShopPrice, category);
    }

    // ═══════════════════════════════════════════════════════════
    // GEHALT-BERECHNUNG (Harmonisiert mit Produktpreisen)
    // ═══════════════════════════════════════════════════════════

    /**
     * Berechnet den harmonisierten Daily Reward.
     * Passive Einkommen werden reduziert wenn Produktion profitabel ist.
     *
     * @param baseReward      Basis Daily Reward
     * @param cycleMultiplier Wirtschaftszyklus
     * @return Angepasster Daily Reward
     */
    public static double calculateDailyReward(double baseReward, double cycleMultiplier) {
        // Passive Belohnungen schwanken nur minimal (20% der Zyklusstärke)
        double dampedCycle = 1.0 + (cycleMultiplier - 1.0) * 0.2;
        return Math.max(1.0, baseReward * dampedCycle);
    }

    // ═══════════════════════════════════════════════════════════
    // PROFIT-BERECHNUNG (für Spieler-Info)
    // ═══════════════════════════════════════════════════════════

    // ═══════════════════════════════════════════════════════════
    // KONSTANTEN
    // ═══════════════════════════════════════════════════════════

    /**
     * Absoluter Mindestpreis für jede Transaktion
     */
    private static final double ABSOLUTE_MIN_TOTAL = 0.01;

    /**
     * Gibt den passenden Steuersatz für eine Kategorie zurück.
     */
    public static double getTaxRate(ItemCategory category) {
        return category.getTaxRate();
    }
}
