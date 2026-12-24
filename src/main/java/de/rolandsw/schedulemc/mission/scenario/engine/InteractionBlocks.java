package de.rolandsw.schedulemc.mission.scenario.engine;

import de.rolandsw.schedulemc.gang.scenario.ObjectiveType;
import de.rolandsw.schedulemc.lock.LockData;
import de.rolandsw.schedulemc.lock.LockManager;
import de.rolandsw.schedulemc.lock.LockType;
import de.rolandsw.schedulemc.lock.items.KeyItem;
import de.rolandsw.schedulemc.lock.items.LockItems;
import de.rolandsw.schedulemc.lock.items.LockPickItem;
import de.rolandsw.schedulemc.util.Tx;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.Map;

/** Reden, Sammeln, Liefern, Werkzeuge. */
final class InteractionBlocks {

    private InteractionBlocks() {
    }

    static void register(Map<ObjectiveType, BlockHandler> map) {
        map.put(ObjectiveType.TALK_TO_NPC, Step
                .of(c -> Tx.c("Talk to %s (right-click).", c.npcName("npc_name")))
                .onStart(c -> TravelBlocks.waypointNpc(c, "npc_name"))
                .talk("npc_name", (c, p, npc) -> {
                    p.sendSystemMessage(Tx.c("§e%s: §fGood that you came. Let's talk.", npc.getNpcName()));
                    return true;
                }));

        map.put(ObjectiveType.TRADE_NPC, Step
                .of(c -> Tx.c("Buy or sell something at %s.", c.npcName("npc_name")))
                .onStart(c -> TravelBlocks.waypointNpc(c, "npc_name"))
                .onEvent((c, p, key, amount, detail) -> {
                    if ((key.equals("purchase") || key.equals("sale")) && npcDetail(c, detail)) c.done();
                }));

        map.put(ObjectiveType.BUY_ITEM, Step
                .of(c -> Tx.c("Buy %s x %s from %s.", c.num("amount", 1), itemName(c.str("item_id")),
                        c.npcName("npc_name")))
                .onStart(c -> TravelBlocks.waypointNpc(c, "npc_name"))
                .onEvent((c, p, key, amount, detail) -> {
                    if (key.equals("purchase") && detail.startsWith(c.str("item_id") + "|") && npcDetail(c, detail)) {
                        c.state.progress += amount;
                        if (c.state.progress >= c.num("amount", 1)) c.done();
                    }
                }));

        map.put(ObjectiveType.COLLECT_ITEMS, Step
                .of(c -> Tx.c("Have %s x %s in your inventory.", c.num("amount", 1), itemName(c.str("item_id"))))
                .onStart(c -> requireItem(c, "item_id"))
                .onTick(c -> {
                    Item item = BlockContext.item(c.str("item_id"));
                    int total = 0;
                    for (ServerPlayer p : c.players) total += BlockContext.count(p, item);
                    if (total >= c.num("amount", 1)) c.done();
                }));

        map.put(ObjectiveType.DELIVER_ITEM, Step
                .of(c -> Tx.c("Bring %s x %s to %s.", c.num("amount", 1), itemName(c.str("item_id")),
                        c.plotName("plot_id")))
                .onStart(c -> {
                    requireItem(c, "item_id");
                    TravelBlocks.waypointPlot(c, "plot_id");
                })
                .until((c, p) -> {
                    Item item = BlockContext.item(c.str("item_id"));
                    if (!c.onPlot(p, "plot_id", 4) || !BlockContext.take(p, item, c.num("amount", 1))) return false;
                    de.rolandsw.schedulemc.mission.MissionEventBridge.firePackageDelivered(p);
                    return true;
                }));

        map.put(ObjectiveType.GIVE_ITEM_NPC, Step
                .of(c -> Tx.c("Give %s x %s to %s (right-click).", c.num("amount", 1), itemName(c.str("item_id")),
                        c.npcName("npc_name")))
                .onStart(c -> {
                    requireItem(c, "item_id");
                    TravelBlocks.waypointNpc(c, "npc_name");
                })
                .talk("npc_name", (c, p, npc) -> {
                    int amount = c.num("amount", 1);
                    if (!BlockContext.take(p, BlockContext.item(c.str("item_id")), amount)) {
                        p.sendSystemMessage(Tx.c("§c%s: §fYou don't have enough with you.", npc.getNpcName()));
                        return false;
                    }
                    p.sendSystemMessage(Tx.c("§e%s: §fThank you.", npc.getNpcName()));
                    return true;
                }));

        map.put(ObjectiveType.PLANT_ITEM, Step
                .of(c -> Tx.c("Sneak at %s to place %s.", c.plotName("plot_id"), itemName(c.str("item_id"))))
                .onStart(c -> {
                    requireItem(c, "item_id");
                    TravelBlocks.waypointPlot(c, "plot_id");
                })
                .sneak(c -> 60, (c, p) -> c.onPlot(p, "plot_id", 4)
                                && BlockContext.count(p, BlockContext.item(c.str("item_id"))) > 0,
                        (c, p) -> BlockContext.take(p, BlockContext.item(c.str("item_id")), 1)));

        map.put(ObjectiveType.USE_ITEM, Step
                .of(c -> Tx.c("Use %s (right-click with it).", itemName(c.str("item_id"))))
                .onStart(c -> requireItem(c, "item_id"))
                .onEvent((c, p, key, amount, detail) -> {
                    if (key.equals("use_item") && detail.equals(c.str("item_id"))) c.done();
                }));

        map.put(ObjectiveType.STEAL_ITEM, Step
                .of(c -> Tx.c("Sneak at %s to steal %s.", c.plotName("plot_id"), itemName(c.str("item_id"))))
                .onStart(c -> {
                    requireItem(c, "item_id");
                    TravelBlocks.waypointPlot(c, "plot_id");
                })
                .sneak(Step::byDifficulty, (c, p) -> c.onForeignPlot(p, "plot_id"), (c, p) -> {
                    BlockContext.give(p, new ItemStack(BlockContext.item(c.str("item_id"))));
                    CrimeBlocks.wanted(c, p, 1);
                }));

        map.put(ObjectiveType.PICK_LOCK, Step
                .of(c -> Tx.c("Hold a lock pick and sneak to pick the lock."))
                .sneak(Step::byDifficulty, (c, p) -> p.getMainHandItem().getItem() instanceof LockPickItem,
                        (c, p) -> c.tell("§aThe lock is open.")));

        map.put(ObjectiveType.RECEIVE_KEY, Step
                .of(c -> Tx.c("Get the key from %s (right-click).", c.npcName("npc_name")))
                .onStart(c -> TravelBlocks.waypointNpc(c, "npc_name"))
                .talk("npc_name", (c, p, npc) -> {
                    LockData lock = lock(c.str("lock_id"));
                    if (lock == null) {
                        p.sendSystemMessage(Tx.c("§7The lock %s no longer exists.", c.str("lock_id")));
                        return true;
                    }
                    ItemStack blank = new ItemStack(switch (lock.getType().getRequiredBlankTier()) {
                        case 2 -> LockItems.KEY_BLANK_NETHERITE.get();
                        case 1 -> LockItems.KEY_BLANK_IRON.get();
                        default -> LockItems.KEY_BLANK_COPPER.get();
                    });
                    BlockContext.give(p, KeyItem.createKey(blank, lock, LockType.KeyOrigin.STOLEN));
                    p.sendSystemMessage(Tx.c("§e%s: §fHere is the key. Don't lose it.", npc.getNpcName()));
                    return true;
                }));

        map.put(ObjectiveType.RECEIVE_CODE, Step
                .of(c -> Tx.c("Get the code from %s (right-click).", c.npcName("npc_name")))
                .onStart(c -> TravelBlocks.waypointNpc(c, "npc_name"))
                .talk("npc_name", (c, p, npc) -> {
                    LockData lock = lock(c.str("lock_id"));
                    if (lock == null || lock.getCode() == null) {
                        p.sendSystemMessage(Tx.c("§7The lock %s no longer exists.", c.str("lock_id")));
                        return true;
                    }
                    p.sendSystemMessage(Tx.c("§e%s: §fThe code is §b%s§f.", npc.getNpcName(), lock.getCode()));
                    return true;
                }));

        // Hinweise an verschiedenen Stellen suchen
        map.put(ObjectiveType.SEARCH_AREA, Step
                .of(c -> Tx.c("Search %s: sneak at %s different spots.", c.plotName("plot_id"),
                        c.num("clue_count", 3)))
                .onStart(c -> TravelBlocks.waypointPlot(c, "plot_id"))
                .onTick(c -> {
                    if (c.state.progress > 0 || c.state.data.containsKey("clock")) {
                        c.state.elapsed += ScenarioEngine.STEP_TICKS;
                        if (c.state.elapsed > c.ticks("time_limit", 120)) {
                            c.fail("Time is up!");
                            return;
                        }
                    }
                    for (ServerPlayer p : c.players) {
                        if (!p.isShiftKeyDown() || !c.onPlot(p, "plot_id", 8) || searched(c, p.blockPosition())) continue;
                        c.state.data.put("clock", "1");
                        int looking = Integer.parseInt(c.state.data.getOrDefault("looking", "0"))
                                + ScenarioEngine.STEP_TICKS;
                        c.progressBar(p, looking, 40);
                        if (looking >= 40) {
                            looking = 0;
                            c.state.progress++;
                            c.state.data.put("spot" + c.state.progress, String.valueOf(p.blockPosition().asLong()));
                            c.tell("§aClue %s of %s found.", c.state.progress, c.num("clue_count", 3));
                            if (c.state.progress >= c.num("clue_count", 3)) c.done();
                        }
                        c.state.data.put("looking", String.valueOf(looking));
                        return;
                    }
                }));

        map.put(ObjectiveType.PICK_POCKET, Step
                .of(c -> Tx.c("Pickpocket %s successfully (sneak + right-click).", c.npcName("npc_name")))
                .onStart(c -> TravelBlocks.waypointNpc(c, "npc_name"))
                .onEvent((c, p, key, amount, detail) -> {
                    if (key.equals("theft") && npcDetail(c, detail)) c.done();
                }));

        map.put(ObjectiveType.CALL_NPC, Step
                .of(c -> Tx.c("Send %s a message with your phone.", c.npcName("npc_name")))
                .onEvent((c, p, key, amount, detail) -> {
                    if (key.equals("phone_message")
                            && (c.str("npc_name").isEmpty() || c.str("npc_name").equalsIgnoreCase(detail))) {
                        p.sendSystemMessage(Tx.c("§e%s: §fGot your message.", detail));
                        c.done();
                    }
                }));

        map.put(ObjectiveType.REPAIR_ITEM, Step
                .of(c -> Tx.c("Sneak at %s with %s to repair it.", c.plotName("plot_id"), itemName(c.str("item_id"))))
                .onStart(c -> {
                    requireItem(c, "item_id");
                    TravelBlocks.waypointPlot(c, "plot_id");
                })
                .sneak(c -> 100, (c, p) -> c.onPlot(p, "plot_id", 4)
                        && BlockContext.count(p, BlockContext.item(c.str("item_id"))) > 0, (c, p) -> {
                    Item item = BlockContext.item(c.str("item_id"));
                    for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
                        ItemStack stack = p.getInventory().getItem(i);
                        if (stack.is(item) && stack.isDamageableItem()) stack.setDamageValue(0);
                    }
                    c.tell("§aRepaired.");
                }));

        map.put(ObjectiveType.INSTALL_DEVICE, Step
                .of(c -> Tx.c("Sneak at %s to install the device (%s).", c.plotName("plot_id"), c.str("device_type")))
                .onStart(c -> TravelBlocks.waypointPlot(c, "plot_id"))
                .sneak(Step::byDifficulty, (c, p) -> c.onPlot(p, "plot_id", 4),
                        (c, p) -> c.tell("§aDevice installed.")));
    }

    static Object itemName(String id) {
        Item item = BlockContext.item(id);
        return item == null ? id : new ItemStack(item).getHoverName();
    }

    /** Unbekannte Items machen den Block unerfuellbar: ueberspringen und melden. */
    static void requireItem(BlockContext c, String key) {
        if (BlockContext.item(c.str(key)) == null) {
            c.tell("§cThe item %s does not exist. This step is skipped.", c.str(key));
            c.done();
        }
    }

    /** Detail eines Handels-/Diebstahlereignisses ist "item|npcName". */
    static boolean npcDetail(BlockContext c, String detail) {
        String name = c.str("npc_name");
        if (!name.isEmpty()) return detail.endsWith("|" + name);
        String category = c.str("merchant_cat");
        if (category.isEmpty()) return true;
        String npcName = detail.substring(detail.indexOf('|') + 1);
        var npc = c.leader() == null ? null : de.rolandsw.schedulemc.managers.NPCNameRegistry
                .findNPCByName(npcName, c.leader().serverLevel());
        return npc != null && npc.getMerchantCategory() != null && npc.getMerchantCategory().name().equals(category);
    }

    @Nullable
    static LockData lock(String lockId) {
        LockManager manager = LockManager.getInstance();
        return manager == null || lockId.isEmpty() ? null : manager.findByLockId(lockId);
    }

    private static boolean searched(BlockContext c, BlockPos pos) {
        for (int i = 1; i <= c.state.progress; i++) {
            String spot = c.state.data.get("spot" + i);
            if (spot != null && BlockPos.of(Long.parseLong(spot)).distSqr(pos) < 16) return true;
        }
        return false;
    }
}
