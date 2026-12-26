package de.rolandsw.schedulemc.npc.events;

import de.rolandsw.schedulemc.production.core.DrugLaw;
import de.rolandsw.schedulemc.production.core.DrugType;
import de.rolandsw.schedulemc.production.items.PackagedDrugItem;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.EnumMap;
import java.util.Map;

/** Einziehen von Waffen, Munition und illegalen Drogen im Inventar des Spielers. */
public final class PoliceConfiscation {

    private static final TagKey<Item> ILLEGAL_WEAPONS =
        ItemTags.create(ResourceLocation.fromNamespaceAndPath("schedulemc", "illegal_weapons"));

    /** @param weaponStacks eingezogene Waffen- und Munitionsstapel; @param drugStacks eingezogene Drogenstapel */
    public record Result(int weaponStacks, int drugStacks) {
        public boolean any() {
            return weaponStacks > 0 || drugStacks > 0;
        }
    }

    private PoliceConfiscation() {
    }

    /** Waffen (Tag {@code illegal_weapons}: Schusswaffen, Messer, Granaten ...) und Munition. */
    public static int confiscateWeapons(ServerPlayer player) {
        int removed = 0;
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (stack.isEmpty()) continue;
            String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
            boolean mod = BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().equals("schedulemc");
            if (stack.is(ILLEGAL_WEAPONS) || (mod && ConfiscationRules.isAmmoPath(path))) {
                inv.setItem(i, ItemStack.EMPTY);
                removed++;
            } else if (mod && path.equals("license_plate") && de.rolandsw.schedulemc.vehicle.items.ItemLicensePlate.isFake(stack)) {
                // forged plates are taken too (they are no weapons, so they are not counted)
                inv.setItem(i, ItemStack.EMPTY);
            }
        }
        return removed;
    }

    /**
     * Illegale Drogen und Zwischenprodukte (nach {@link DrugLaw}: Mengen je Droge gezaehlt, nur was ueber
     * der Grenze liegt, wird eingezogen; legale Mengen bleiben).
     */
    public static int confiscateDrugs(ServerPlayer player) {
        var inv = player.getInventory();
        Map<DrugType, Double> grams = new EnumMap<>(DrugType.class);
        int intermediates = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (stack.isEmpty()) continue;
            Entry e = classify(stack);
            if (e == null) continue;
            if (e.drug() != null) {
                grams.merge(e.drug(), e.grams(), Double::sum);
            } else {
                intermediates += stack.getCount();
            }
        }
        boolean intermediatesIllegal = DrugLaw.intermediatesIllegal(intermediates);
        int removed = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (stack.isEmpty()) continue;
            Entry e = classify(stack);
            if (e == null) continue;
            boolean illegal = e.drug() != null
                ? DrugLaw.isIllegal(e.drug(), grams.getOrDefault(e.drug(), 0.0))
                : intermediatesIllegal;
            if (illegal) {
                inv.setItem(i, ItemStack.EMPTY);
                removed++;
            }
        }
        return removed;
    }

    private record Entry(DrugType drug, double grams) {
    }

    /** Drogenanteil eines Stapels (drug != null) oder Zwischenprodukt (drug == null); sonst null. */
    private static Entry classify(ItemStack stack) {
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (!key.getNamespace().equals("schedulemc")) return null;
        String path = key.getPath();
        if (path.equals("packaged_drug")) {
            DrugType drug = PackagedDrugItem.getDrugType(stack);
            return new Entry(drug, (double) PackagedDrugItem.getWeight(stack) * stack.getCount());
        }
        DrugType raw = DrugLaw.rawProductDrug(path);
        if (raw != null) return new Entry(raw, stack.getCount());
        return DrugLaw.isIntermediate(path) ? new Entry(null, 0.0) : null;
    }
}
