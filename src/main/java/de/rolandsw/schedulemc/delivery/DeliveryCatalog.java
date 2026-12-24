package de.rolandsw.schedulemc.delivery;

import de.rolandsw.schedulemc.config.DeliveryPriceConfig;
import de.rolandsw.schedulemc.config.ModConfigHandler;
import de.rolandsw.schedulemc.npc.data.MerchantCategory;
import de.rolandsw.schedulemc.npc.data.MerchantShopDefaults;
import de.rolandsw.schedulemc.npc.data.NPCData;
import de.rolandsw.schedulemc.npc.data.ShopEntry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Was sich bestellen laesst: das Sortiment der legalen Haendler (ohne Fahrzeuge).
 * Einzelhandelspreis = guenstigster Haendlerpreis, Grosshandelspreis = 60 % davon
 * (mindestens der Lieferpreis aus der Konfiguration).
 */
public final class DeliveryCatalog {

    /** Ein Paket, wie es der Haendler verkauft. */
    public record Offer(Item item, int count, int price, int requiredLevel) {
        public String id() {
            return String.valueOf(BuiltInRegistries.ITEM.getKey(item));
        }

        public int unitPrice() {
            return Math.max(1, (int) Math.ceil(price / (double) count));
        }
    }

    private static final MerchantCategory[] CATEGORIES = {MerchantCategory.GROCERY, MerchantCategory.HARDWARE_STORE,
            MerchantCategory.STAFF_MANAGEMENT, MerchantCategory.GAS_STATION, MerchantCategory.WEAPONS_DEALER};

    private static Map<Item, Offer> offers;

    private DeliveryCatalog() {
    }

    private static synchronized Map<Item, Offer> offers() {
        if (offers == null) {
            Map<Item, Offer> map = new LinkedHashMap<>();
            for (MerchantCategory category : CATEGORIES) {
                NPCData data = new NPCData();
                MerchantShopDefaults.setupShopItems(data, category);
                for (ShopEntry entry : data.getShopData().getBuyShop().getEntries()) {
                    ItemStack stack = entry.getItem();
                    if (stack.isEmpty() || stack.hasTag() || entry.getPrice() <= 0) continue;
                    Offer offer = new Offer(stack.getItem(), stack.getCount(), entry.getPrice(),
                            entry.getRequiredLevel());
                    Offer known = map.get(stack.getItem());
                    if (known == null || offer.unitPrice() < known.unitPrice()) map.put(stack.getItem(), offer);
                }
            }
            offers = map;
        }
        return offers;
    }

    public static List<Offer> all() {
        return new ArrayList<>(offers().values());
    }

    @Nullable
    public static Offer get(Item item) {
        return offers().get(item);
    }

    /** Einkaufspreis eines Stuecks fuer Ladenbesitzer (netto). */
    public static double wholesale(Item item) {
        Offer offer = offers().get(item);
        double base = DeliveryPriceConfig.getBasePrice(item);
        return offer == null ? base : Math.max(offer.price() * 0.6 / offer.count(), Math.min(base, offer.unitPrice()));
    }

    public static double vatRate() {
        return ModConfigHandler.COMMON.TAX_SALES_RATE.get();
    }

    /** Bruttobetrag inklusive MwSt, aufgerundet. */
    public static int gross(double net) {
        return (int) Math.ceil(net * (1 + vatRate()) - 1e-9);
    }
}
