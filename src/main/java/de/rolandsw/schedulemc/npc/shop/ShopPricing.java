package de.rolandsw.schedulemc.npc.shop;

import de.rolandsw.schedulemc.economy.EconomyController;
import de.rolandsw.schedulemc.economy.ItemCategory;
import de.rolandsw.schedulemc.npc.data.MerchantCategory;
import de.rolandsw.schedulemc.npc.data.ShopEntry;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.npc.life.economy.NegotiatedDiscounts;
import de.rolandsw.schedulemc.npc.life.economy.PriceModifier;
import de.rolandsw.schedulemc.npc.life.world.WorldEventManager;
import de.rolandsw.schedulemc.npc.personality.NPCPersonalityTrait;
import de.rolandsw.schedulemc.npc.personality.NPCRelationshipManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

/**
 * Single source of truth for what a player pays at a merchant. Used by the shop GUI
 * ({@code OpenMerchantShopPacket}) and the purchase ({@code PurchaseItemPacket}), so the price shown
 * is exactly the price charged.
 */
public final class ShopPricing {

    /** Bounds for all stacked multipliers (personality, relationship, mood, faction, market, events). */
    public static final float MIN_TOTAL_PRICE_MODIFIER = 0.4f;
    public static final float MAX_TOTAL_PRICE_MODIFIER = 4.0f;

    private ShopPricing() {}

    /** Whether a negotiated discount applies at this merchant (not for fuel bills / vehicles). */
    public static boolean discountApplicable(CustomNPCEntity merchant) {
        return merchant.getNpcData() != null
            && merchant.getMerchantCategory() != MerchantCategory.GAS_STATION
            && merchant.getMerchantCategory() != MerchantCategory.CAR_DEALER;
    }

    /** Combined multiplier of all price influences, including a negotiated discount. */
    public static float priceModifier(CustomNPCEntity merchant, ServerPlayer player) {
        UUID merchantUUID = merchant.getNpcData() != null ? merchant.getNpcData().getNpcUUID() : null;
        float modifier = merchant.getPersonalPriceModifier();
        modifier *= (float) NPCRelationshipManager.getPriceModifier(merchantUUID, player.getUUID());
        modifier *= (float) NPCPersonalityTrait.forNpc(merchantUUID).getPriceMultiplier();
        if (player.level() instanceof ServerLevel level) {
            modifier *= PriceModifier.calculateModifier(merchant, player, level, true);
            modifier *= WorldEventManager.getManager(level).getCombinedPriceModifier(player.blockPosition());
        }
        modifier = Math.max(MIN_TOTAL_PRICE_MODIFIER, Math.min(MAX_TOTAL_PRICE_MODIFIER, modifier));
        if (merchantUUID != null && discountApplicable(merchant)) {
            modifier *= 1.0f - NegotiatedDiscounts.peek(merchantUUID, player.getUUID());
        }
        return modifier;
    }

    /** Price of one unit for this player (what the GUI shows and the purchase charges per piece). */
    public static int unitPrice(CustomNPCEntity merchant, ServerPlayer player, ShopEntry entry) {
        return unitPrice(merchant, entry, priceModifier(merchant, player));
    }

    /** Same as {@link #unitPrice(CustomNPCEntity, ServerPlayer, ShopEntry)} with a precomputed modifier. */
    public static int unitPrice(CustomNPCEntity merchant, ShopEntry entry, float modifier) {
        // Angestellte eines Spielerladens verlangen genau den Preis des Besitzers
        if (merchant.getNpcData() != null && merchant.getNpcData().getCustomData()
                .hasUUID(de.rolandsw.schedulemc.delivery.PlayerShopManager.EMPLOYER)) {
            return entry.getPrice();
        }
        // Invoices cost exactly what is owed
        if (entry.getItem().hasTag() && entry.getItem().getTag().contains("BillType")) {
            return entry.getPrice();
        }
        double dynamic;
        try {
            ItemCategory category = ItemCategory.fromMerchantCategory(merchant.getMerchantCategory());
            dynamic = EconomyController.getInstance()
                .getDynamicShopPrice(entry.getPrice(), category, 1, entry.getItem().getItem().getDescriptionId());
        } catch (Exception e) {
            dynamic = entry.getPrice();
        }
        long price = Math.round(Math.ceil(dynamic) * modifier);
        return (int) Math.max(0, Math.min(Integer.MAX_VALUE, price));
    }
}
