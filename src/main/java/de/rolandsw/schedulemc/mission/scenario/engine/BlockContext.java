package de.rolandsw.schedulemc.mission.scenario.engine;

import de.rolandsw.schedulemc.economy.EconomyManager;
import de.rolandsw.schedulemc.economy.TransactionType;
import de.rolandsw.schedulemc.gang.scenario.ScenarioObjective;
import de.rolandsw.schedulemc.managers.NPCNameRegistry;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.region.PlotManager;
import de.rolandsw.schedulemc.region.PlotRegion;
import de.rolandsw.schedulemc.util.Tx;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Alles, was ein Baustein waehrend eines Schrittes braucht: Parameter, Teilnehmer,
 * Ziele und die Moeglichkeit, sich abzuschliessen oder die Mission scheitern zu lassen.
 */
public class BlockContext {

    public enum Result { NONE, DONE, FAIL, JUMP }

    public final MinecraftServer server;
    public final ScenarioRun run;
    public final ScenarioRun.BlockState state;
    public final ScenarioObjective block;
    public final List<ServerPlayer> players;

    Result result = Result.NONE;
    MutableComponent failReason;
    String jumpTarget;

    BlockContext(MinecraftServer server, ScenarioRun run, ScenarioRun.BlockState state,
                 ScenarioObjective block, List<ServerPlayer> players) {
        this.server = server;
        this.run = run;
        this.state = state;
        this.block = block;
        this.players = players;
    }

    // ═══════════════════════════════════════════════════════════
    // ERGEBNIS
    // ═══════════════════════════════════════════════════════════

    public void done() {
        if (result == Result.NONE) result = Result.DONE;
    }

    public void fail(String template, Object... args) {
        if (result == Result.NONE) {
            result = Result.FAIL;
            failReason = Tx.c(template, args);
        }
    }

    public void jump(String blockId) {
        if (result == Result.NONE) {
            result = Result.JUMP;
            jumpTarget = blockId;
        }
    }

    public boolean isOpen() {
        return result == Result.NONE;
    }

    // ═══════════════════════════════════════════════════════════
    // PARAMETER
    // ═══════════════════════════════════════════════════════════

    public String str(String key) {
        String value = block.getParam(key);
        return value == null ? "" : value.trim();
    }

    public String str(String key, String fallback) {
        String value = str(key);
        return value.isEmpty() ? fallback : value;
    }

    public int num(String key, int fallback) {
        String value = str(key);
        if (value.isEmpty()) return fallback;
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public int difficulty() {
        String value = str("difficulty", "2");
        // Das Dropdown liefert z.B. "3 - Medium"
        char first = value.charAt(0);
        return first >= '1' && first <= '5' ? first - '0' : 2;
    }

    /** Parameter in Sekunden als Ticks. */
    public int ticks(String key, int fallbackSeconds) {
        return Math.max(1, num(key, fallbackSeconds)) * 20;
    }

    // ═══════════════════════════════════════════════════════════
    // MELDUNGEN
    // ═══════════════════════════════════════════════════════════

    public void tell(String template, Object... args) {
        for (ServerPlayer player : players) {
            player.sendSystemMessage(Tx.c(template, args));
        }
    }

    public void actionBar(ServerPlayer player, String template, Object... args) {
        player.displayClientMessage(Tx.c(template, args), true);
    }

    /** Zeigt einen Fortschrittsbalken ueber der Werkzeugleiste. */
    public void progressBar(ServerPlayer player, int value, int needed) {
        int filled = needed <= 0 ? 20 : Math.min(20, value * 20 / needed);
        String bar = "§a" + "|".repeat(filled) + "§8" + "|".repeat(20 - filled);
        actionBar(player, "%s %s §f%s%%", Tx.c(block.getType().getRawDisplayName()), bar,
                needed <= 0 ? 100 : Math.min(100, value * 100 / needed));
    }

    /** Stellt allen Teilnehmern anklickbare Antworten zur Wahl. */
    public void offerChoices(MutableComponent question, List<MutableComponent> options) {
        state.data.put("choices", String.valueOf(options.size()));
        for (ServerPlayer player : players) {
            player.sendSystemMessage(question);
            for (int i = 0; i < options.size(); i++) {
                final int index = i + 1;
                player.sendSystemMessage(Tx.c("§b[%s] %s", index, options.get(i))
                        .withStyle(Style.EMPTY.withClickEvent(new ClickEvent(
                                ClickEvent.Action.RUN_COMMAND, "/mission choose " + index))));
            }
        }
    }

    // ═══════════════════════════════════════════════════════════
    // TEILNEHMER
    // ═══════════════════════════════════════════════════════════

    @Nullable
    public ServerPlayer leader() {
        return players.isEmpty() ? null : players.get(0);
    }

    // ═══════════════════════════════════════════════════════════
    // GRUNDSTUECKE
    // ═══════════════════════════════════════════════════════════

    @Nullable
    public PlotRegion plot(String key) {
        String id = str(key);
        return id.isEmpty() ? null : PlotManager.getPlot(id);
    }

    public boolean hasPlot(String key) {
        return !str(key).isEmpty();
    }

    /** Auf dem Grundstueck (oder bis {@code radius} um seine Mitte). Ohne Angabe: ueberall. */
    public boolean onPlot(Entity entity, String key, int radius) {
        if (!hasPlot(key)) return true;
        PlotRegion plot = plot(key);
        if (plot == null) return false;
        return plot.contains(entity.blockPosition())
                || horizontalDistanceSqr(entity.blockPosition(), plot.getCenter()) <= (double) radius * radius;
    }

    /** Wie {@link #onPlot}, ohne Angabe aber auf irgendeinem fremden Grundstueck (fuer Ueberfaelle). */
    public boolean onForeignPlot(ServerPlayer player, String key) {
        if (hasPlot(key)) return onPlot(player, key, 0);
        PlotRegion plot = PlotManager.getPlotAt(player.blockPosition());
        return plot != null && !plot.isOwnedBy(player.getUUID());
    }

    public Object plotName(String key) {
        PlotRegion plot = plot(key);
        if (plot == null) return hasPlot(key) ? str(key) : Tx.c("any place");
        String name = plot.getPlotName();
        return name == null || name.isEmpty() ? plot.getPlotId() : name;
    }

    public static double horizontalDistanceSqr(BlockPos a, BlockPos b) {
        double dx = a.getX() - b.getX();
        double dz = a.getZ() - b.getZ();
        return dx * dx + dz * dz;
    }

    /** Position aus den Parametern x/y/z. */
    public BlockPos pos() {
        return new BlockPos(num("x", 0), num("y", 64), num("z", 0));
    }

    public boolean near(Entity entity, BlockPos pos, int radius) {
        return horizontalDistanceSqr(entity.blockPosition(), pos) <= (double) radius * radius
                && Math.abs(entity.getY() - pos.getY()) <= Math.max(radius, 6);
    }

    // ═══════════════════════════════════════════════════════════
    // NPCS
    // ═══════════════════════════════════════════════════════════

    /** Ob dieser NPC zum Block passt: nach Name, sonst nach Beruf/Kategorie, sonst jeder. */
    public boolean matches(CustomNPCEntity npc, String nameKey) {
        String name = str(nameKey);
        if (!name.isEmpty()) return name.equalsIgnoreCase(npc.getNpcName());
        String type = str("npc_type");
        if (!type.isEmpty()) return npc.getNpcType().name().equalsIgnoreCase(type);
        String category = str("merchant_cat");
        if (!category.isEmpty()) {
            return npc.getMerchantCategory() != null && npc.getMerchantCategory().name().equalsIgnoreCase(category);
        }
        return true;
    }

    /** Der gesuchte NPC, falls er geladen ist (ohne Namen: der naechste passende beim ersten Teilnehmer). */
    @Nullable
    public CustomNPCEntity findNpc(String nameKey) {
        String name = str(nameKey);
        if (!name.isEmpty()) {
            Integer id = NPCNameRegistry.getEntityId(name);
            if (id == null) return null;
            for (ServerLevel level : server.getAllLevels()) {
                if (level.getEntity(id) instanceof CustomNPCEntity npc) return npc;
            }
            return null;
        }
        ServerPlayer player = leader();
        if (player == null) return null;
        CustomNPCEntity best = null;
        double bestDistance = Double.MAX_VALUE;
        AABB box = player.getBoundingBox().inflate(128);
        for (CustomNPCEntity npc : player.serverLevel().getEntitiesOfClass(CustomNPCEntity.class, box, n -> matches(n, nameKey))) {
            double distance = npc.distanceToSqr(player);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = npc;
            }
        }
        return best;
    }

    public Object npcName(String nameKey) {
        String name = str(nameKey);
        if (!name.isEmpty()) return name;
        String type = str("npc_type", str("merchant_cat"));
        return type.isEmpty() ? Tx.c("any NPC") : Tx.c("any NPC (%s)", Tx.c(type));
    }

    // ═══════════════════════════════════════════════════════════
    // ITEMS UND GELD
    // ═══════════════════════════════════════════════════════════

    @Nullable
    public static Item item(String id) {
        ResourceLocation location = ResourceLocation.tryParse(id.isEmpty() ? "minecraft:air" : id);
        if (location == null || !BuiltInRegistries.ITEM.containsKey(location)) return null;
        return BuiltInRegistries.ITEM.get(location);
    }

    public static int count(ServerPlayer player, Item item) {
        int total = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(item)) total += stack.getCount();
        }
        return total;
    }

    /** Nimmt {@code amount} Stueck aus dem Inventar. @return false, wenn nicht genug da ist. */
    public static boolean take(ServerPlayer player, Item item, int amount) {
        if (count(player, item) < amount) return false;
        int left = amount;
        for (int i = 0; i < player.getInventory().getContainerSize() && left > 0; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(item)) {
                int n = Math.min(left, stack.getCount());
                stack.shrink(n);
                left -= n;
            }
        }
        player.getInventory().setChanged();
        return true;
    }

    public static void give(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) player.drop(stack, false);
    }

    public boolean pay(ServerPlayer player, int amount) {
        if (amount <= 0) return true;
        if (!EconomyManager.withdraw(player.getUUID(), amount, TransactionType.OTHER, de.rolandsw.schedulemc.util.StoredText.of("transaction.mission"))) {
            player.sendSystemMessage(Tx.c("§cYou need %s for this.", de.rolandsw.schedulemc.util.MoneyText.of(amount, 0)));
            return false;
        }
        return true;
    }

    public void receive(ServerPlayer player, int amount) {
        if (amount <= 0) return;
        EconomyManager.deposit(player.getUUID(), amount, TransactionType.OTHER, de.rolandsw.schedulemc.util.StoredText.of("transaction.mission"));
        player.sendSystemMessage(Tx.c("§aYou received %s.", de.rolandsw.schedulemc.util.MoneyText.of(amount, 0)));
    }

    // ═══════════════════════════════════════════════════════════
    // GESPAWNTE GEGNER
    // ═══════════════════════════════════════════════════════════

    /** Wie viele fuer diesen Lauf gespawnte Entities noch leben. */
    public int aliveSpawned() {
        int alive = 0;
        for (String id : new ArrayList<>(run.spawned)) {
            for (ServerLevel level : server.getAllLevels()) {
                Entity entity = level.getEntity(UUID.fromString(id));
                if (entity != null && entity.isAlive()) alive++;
            }
        }
        return alive;
    }
}
