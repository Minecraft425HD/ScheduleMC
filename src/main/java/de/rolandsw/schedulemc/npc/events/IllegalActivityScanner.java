package de.rolandsw.schedulemc.npc.events;

import de.rolandsw.schedulemc.config.ModConfigHandler;
import de.rolandsw.schedulemc.economy.items.CashItem;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.registries.BuiltInRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Scannt Umgebung nach illegalen Aktivitäten
 *
 * Illegale Items:
 * - Tabakpflanzen (alle Arten)
 * - Bargeld über 10.000€ (auf Boden/Tischen)
 * - Tabak-Verarbeitungsprodukte (feucht, getrocknet, fermentiert, verpackt)
 * - Gold/Diamant-Blöcke
 * - Waffen (vorbereitet für später)
 */
public class IllegalActivityScanner {

    /**
     * Ergebnis eines Scans
     */
    public static class ScanResult {
        public int illegalPlantCount = 0;
        /** Koka-/Mohnpflanzen (immer illegal). */
        public int hardPlantCount = 0;
        /** Cannabispflanzen (erst ab {@code DrugLaw.CANNABIS_PLANT_LIMIT} illegal). */
        public int cannabisPlantCount = 0;
        /** Zwischenprodukte im Inventar (bis {@code DrugLaw.INTERMEDIATE_LEGAL_LIMIT} legal). */
        public int intermediateCount = 0;
        private boolean cannabisPlantsReported = false;

        /** Leitet illegalPlantCount aus den Rohzaehlern ab; darf mehrfach aufgerufen werden. */
        public void applyPlantLaw() {
            boolean cannabisIllegal = de.rolandsw.schedulemc.production.core.DrugLaw.cannabisPlantsIllegal(cannabisPlantCount);
            illegalPlantCount = hardPlantCount + (cannabisIllegal ? cannabisPlantCount : 0);
            if (cannabisIllegal && !cannabisPlantsReported) {
                cannabisPlantsReported = true;
                foundIllegalItems.add(Component.translatable("police.scan.cannabis_plants",
                    String.valueOf(cannabisPlantCount)).getString());
            }
        }
        public double totalCashFound = 0.0;
        public int illegalItemCount = 0;
        public int illegalBlockCount = 0;
        public int weaponCount = 0;        // Feature 6: Waffen
        public int containerItemCount = 0;  // Feature 7: Items in Containern
        public List<String> foundIllegalItems = new ArrayList<>();
        /** Gesamtgramm je Droge aus verpackten Drogen (fuer DrugLaw). */
        public final java.util.EnumMap<de.rolandsw.schedulemc.production.core.DrugType, Double> drugGrams =
            new java.util.EnumMap<>(de.rolandsw.schedulemc.production.core.DrugType.class);
        /** Mindestens eine Droge liegt ueber der Grenze fuer grossen Handel. */
        public boolean largeDrugFound = false;

        public int calculateSeverity() {
            int severity = 0;

            // Pro Pflanze: +1
            severity += illegalPlantCount;

            // Pro 10.000€: +1
            severity += (int)(totalCashFound / 10000.0);

            // Illegale Items/Blöcke: +1
            severity += Math.min(illegalItemCount + illegalBlockCount, 3);

            // Max 10
            return Math.min(severity, 10);
        }

        public int calculateWantedIncrease() {
            int increase = 0;

            // Pro Pflanze: +1 Stern
            increase += illegalPlantCount;

            // Pro 10.000€: +1 Stern
            increase += (int)(totalCashFound / 10000.0);

            // Max +3 Sterne
            return Math.min(increase, 3);
        }

        public boolean hasIllegalActivity() {
            return illegalPlantCount > 0 || totalCashFound > 10000.0 ||
                   illegalItemCount > 0 || illegalBlockCount > 0 ||
                   weaponCount > 0 || containerItemCount > 0;
        }
    }

    /**
     * NEUE METHODE: Intelligenter Raum-basierter Scan
     * Scannt nur Räume, die die Polizei "gesehen" hat
     *
     * @param level Die Welt
     * @param arrestPos Position der Festnahme
     * @param player Der Spieler
     * @return ScanResult mit Fund-Informationen
     */
    public static ScanResult scanRoomBased(Level level, BlockPos arrestPos, ServerPlayer player) {
        ScanResult result = new ScanResult();

        // 1. Scanne den Raum, in dem die Festnahme stattfand
        RoomScanner.RoomScanResult initialRoom = RoomScanner.scanRoom(level, arrestPos);

        com.mojang.logging.LogUtils.getLogger().info(
            "[ROOM-SCAN] Scanning initial room for player {} - {} blocks found",
            player.getName().getString(),
            initialRoom.size()
        );

        // Scanne alle Blöcke im initialen Raum
        for (BlockPos pos : initialRoom.roomBlocks) {
            scanBlock(level, pos, result);
        }

        // Scanne Spieler-Inventar
        scanPlayerInventory(player, result);
        result.applyPlantLaw();

        // 2. Wenn illegale Aktivitäten gefunden wurden, scanne angrenzende Räume
        if (result.hasIllegalActivity()) {
            // Polizei darf weitere Räume durchsuchen, da Konterband gefunden wurde
            int maxAdditionalRooms = ModConfigHandler.COMMON.POLICE_ROOM_SCAN_MAX_ADDITIONAL_ROOMS.get();
            Set<BlockPos> connectedRooms = RoomScanner.scanConnectedRooms(level, initialRoom, maxAdditionalRooms);

            int additionalBlocks = connectedRooms.size() - initialRoom.size();

            com.mojang.logging.LogUtils.getLogger().info(
                "[ROOM-SCAN] Contraband found! Expanding search - {} additional blocks in adjacent rooms",
                additionalBlocks
            );

            // Scanne alle zusätzlichen Räume
            for (BlockPos pos : connectedRooms) {
                // Überspringe Blöcke, die bereits im ersten Raum gescannt wurden
                if (!initialRoom.roomBlocks.contains(pos)) {
                    scanBlock(level, pos, result);
                }
            }

            result.applyPlantLaw();

            // Füge Info hinzu, dass erweiterte Suche durchgeführt wurde
            result.foundIllegalItems.add(
                net.minecraft.network.chat.Component.translatable("police.search.extended",
                    String.valueOf(additionalBlocks)
                ).getString()
            );
        } else {
            com.mojang.logging.LogUtils.getLogger().info(
                "[ROOM-SCAN] No contraband found in initial room - search ended"
            );
        }

        return result;
    }

    // PERFORMANCE: Block-Referenzen cachen statt String-Vergleiche pro Block
    private static final Block GOLD_BLOCK = net.minecraft.world.level.block.Blocks.GOLD_BLOCK;
    private static final Block DIAMOND_BLOCK = net.minecraft.world.level.block.Blocks.DIAMOND_BLOCK;
    private static final String SCHEDULEMC_NAMESPACE = "schedulemc";

    /**
     * Scannt einen einzelnen Block.
     * PERFORMANCE: Nutzt direkte Block-Referenz-Vergleiche statt toString() + contains().
     * Vermeidet String-Allokation für jeden gescannten Block.
     */
    private static void scanBlock(Level level, BlockPos pos, ScanResult result) {
        BlockState state = level.getBlockState(pos);
        Block block = state.getBlock();

        // PERFORMANCE: Direkte Block-Referenz-Vergleiche statt String-Operationen
        if (block == GOLD_BLOCK) {
            result.illegalBlockCount++;
            result.foundIllegalItems.add(Component.translatable("police.scan.gold_block", pos.toShortString()).getString());
        } else if (block == DIAMOND_BLOCK) {
            result.illegalBlockCount++;
            result.foundIllegalItems.add(Component.translatable("police.scan.diamond_block", pos.toShortString()).getString());
        }

        // Pflanzen: nur Cannabis, Koka und Mohn sind illegal; Tabak und Kaffee sind legale Produktionen
        net.minecraft.resources.ResourceLocation blockKey = BuiltInRegistries.BLOCK.getKey(block);
        if (SCHEDULEMC_NAMESPACE.equals(blockKey.getNamespace())) {
            if (de.rolandsw.schedulemc.production.core.DrugLaw.isIllegalPlant(blockKey.getPath())) {
                result.hardPlantCount++;
                result.foundIllegalItems.add(Component.translatable("police.scan.illegal_plant", pos.toShortString()).getString());
            } else if (de.rolandsw.schedulemc.production.core.DrugLaw.isCannabisPlant(blockKey.getPath())) {
                result.cannabisPlantCount++;
            }
        }
    }


    /**
     * Scannt Spieler-Inventar
     */
    private static void scanPlayerInventory(ServerPlayer player, ScanResult result) {
        // Scanne Inventar
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.isEmpty()) {
                scanItemStack(stack, result);

                // Feature 6: Waffen-Scanning (Tag-basiert)
                if (stack.is(net.minecraft.tags.ItemTags.create(
                        net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("schedulemc", "illegal_weapons")))) {
                    result.weaponCount += stack.getCount();
                    result.foundIllegalItems.add(Component.translatable("police.scan.weapon",
                        String.valueOf(stack.getCount()), stack.getHoverName()).getString());
                }

                // Feature 7: Container-Scanning (Shulker-Boxen)
                scanContainerItem(stack, result, 0);
            }
        }

        evaluateDrugs(result);

        // Scanne Bargeld in Slot 9 (Wallet)
        ItemStack wallet = player.getInventory().getItem(8); // Slot 9 = Index 8
        if (wallet.getItem() instanceof CashItem) {
            double cashAmount = PoliceCash.cashOnHand(player.getUUID());
            if (cashAmount > ModConfigHandler.COMMON.POLICE_ILLEGAL_CASH_THRESHOLD.get()) {
                result.totalCashFound += cashAmount;
                result.foundIllegalItems.add(Component.translatable("police.scan.cash_found", String.valueOf(cashAmount)).getString());
            }
        }
    }

    /** Bewertet die gesammelten Gramm je Droge nach DrugLaw (Tabak ab 50 g, Cannabis ab 5 g, harte Drogen jede Menge). */
    static void evaluateDrugs(ScanResult result) {
        for (var entry : result.drugGrams.entrySet()) {
            var drug = entry.getKey();
            double grams = entry.getValue();
            if (!de.rolandsw.schedulemc.production.core.DrugLaw.isIllegal(drug, grams)) continue;
            result.illegalItemCount++;
            result.largeDrugFound |= de.rolandsw.schedulemc.production.core.DrugLaw.isLarge(drug, grams);
            result.foundIllegalItems.add(Component.translatable("police.scan.drugs",
                drug.name(), String.valueOf((long) grams)).getString());
        }
        result.drugGrams.clear();
        if (de.rolandsw.schedulemc.production.core.DrugLaw.intermediatesIllegal(result.intermediateCount)) {
            result.illegalItemCount++;
            result.foundIllegalItems.add(Component.translatable("police.scan.intermediates",
                String.valueOf(result.intermediateCount)).getString());
        }
        result.intermediateCount = 0;
    }

    /**
     * Feature 7: Scannt einen Container-Item (Shulker-Box) rekursiv
     *
     * @param stack Der ItemStack (moeglicherweise Container)
     * @param result ScanResult zum Befuellen
     * @param depth Aktuelle Rekursionstiefe
     */
    private static void scanContainerItem(ItemStack stack, ScanResult result, int depth) {
        // Maximale Tiefe aus der Config (Standard 2: Shulker in Shulker)
        if (depth >= ModConfigHandler.COMMON.POLICE_CONTAINER_SCAN_DEPTH.get()) return;

        // Pruefe ob es ein Shulker-Box Item ist
        if (stack.getItem() instanceof net.minecraft.world.item.BlockItem blockItem
                && blockItem.getBlock() instanceof net.minecraft.world.level.block.ShulkerBoxBlock) {

            // Lese Items aus NBT
            net.minecraft.nbt.CompoundTag tag = stack.getTag();
            if (tag != null && tag.contains("BlockEntityTag")) {
                net.minecraft.nbt.CompoundTag bet = tag.getCompound("BlockEntityTag");
                if (bet.contains("Items")) {
                    net.minecraft.nbt.ListTag items = bet.getList("Items", 10);
                    for (int i = 0; i < items.size(); i++) {
                        net.minecraft.nbt.CompoundTag itemTag = items.getCompound(i);
                        ItemStack containedStack = ItemStack.of(itemTag);
                        if (!containedStack.isEmpty()) {
                            scanItemStack(containedStack, result);
                            result.containerItemCount++;

                            // Waffen auch in Containern pruefen
                            if (containedStack.is(net.minecraft.tags.ItemTags.create(
                                    net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("schedulemc", "illegal_weapons")))) {
                                result.weaponCount += containedStack.getCount();
                                result.foundIllegalItems.add(Component.translatable("police.scan.container_weapon",
                                    String.valueOf(containedStack.getCount()), containedStack.getHoverName()).getString());
                            }

                            // Rekursiv in verschachtelte Container
                            scanContainerItem(containedStack, result, depth + 1);
                        }
                    }
                }
            }
        }
    }

    /**
     * Scannt einen ItemStack
     */
    private static void scanItemStack(ItemStack stack, ScanResult result) {
        Item item = stack.getItem();
        String itemName = BuiltInRegistries.ITEM.getKey(item).toString();

        if (!itemName.startsWith("schedulemc:")) return;
        String path = itemName.substring("schedulemc:".length());

        if (path.equals("license_plate") && de.rolandsw.schedulemc.vehicle.items.ItemLicensePlate.isFake(stack)) {
            result.illegalItemCount += stack.getCount();
            result.foundIllegalItems.add(Component.translatable("police.scan.forged_plate").getString());
        } else if (path.equals("packaged_drug")) {
            // Verpackte Drogen: Gramm je Droge sammeln, Bewertung nach DrugLaw am Ende des Inventar-Scans
            de.rolandsw.schedulemc.production.core.DrugType drug =
                de.rolandsw.schedulemc.production.items.PackagedDrugItem.getDrugType(stack);
            double grams = (double) de.rolandsw.schedulemc.production.items.PackagedDrugItem.getWeight(stack) * stack.getCount();
            result.drugGrams.merge(drug, grams, Double::sum);
        } else {
            // Fertige Einzel-Items (1 Stueck = 1 g) und Zwischenprodukte
            var raw = de.rolandsw.schedulemc.production.core.DrugLaw.rawProductDrug(path);
            if (raw != null) {
                result.drugGrams.merge(raw, (double) stack.getCount(), Double::sum);
            } else if (de.rolandsw.schedulemc.production.core.DrugLaw.isIntermediate(path)) {
                result.intermediateCount += stack.getCount();
            }
        }

        // Feature 6: Waffen werden jetzt per Tag-System in scanPlayerInventory gescannt
    }

}
