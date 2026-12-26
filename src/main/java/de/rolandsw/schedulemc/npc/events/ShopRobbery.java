package de.rolandsw.schedulemc.npc.events;

import de.rolandsw.schedulemc.economy.WalletManager;
import de.rolandsw.schedulemc.economy.EconomyManager;
import de.rolandsw.schedulemc.economy.network.EconomyNetworkHandler;
import de.rolandsw.schedulemc.economy.network.SyncATMDataPacket;
import de.rolandsw.schedulemc.npc.crime.ShopRobberyRules;
import de.rolandsw.schedulemc.npc.data.NPCType;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.npc.life.core.EmotionState;
import de.rolandsw.schedulemc.npc.life.core.MemoryType;
import de.rolandsw.schedulemc.npc.life.witness.CrimeReporter;
import de.rolandsw.schedulemc.npc.life.witness.CrimeType;
import de.rolandsw.schedulemc.util.Tx;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.PacketDistributor;

/**
 * Ladenueberfall: Mit einer Waffe in der Hand auf einen Haendler (Schleichen + Rechtsklick) leert der Verkaeufer
 * die Kasse. Die Kasse ({@code TillCash}) fuellt sich nur aus echten Verkaeufen (siehe {@link ShopRobberyRules}).
 * Der Ueberfall ist ein ROBBERY mit sofortiger Fahndung; der Haendler hat Angst und handelt eine Weile nicht.
 */
public final class ShopRobbery {

    private static final String TILL_KEY = "TillCash";
    private static final String LAST_ROBBERY_DAY_KEY = "LastRobberyDay";
    private static final String PLAYER_LAST_ROBBERY_KEY = "LastShopRobberyTick";
    /** Der Haendler hat 10 Minuten Angst und handelt nicht. */
    private static final int FEAR_TICKS = 12000;

    private ShopRobbery() {
    }

    public static boolean isArmed(ServerPlayer player) {
        ItemStack held = player.getMainHandItem();
        return NPCKnockoutHandler.isHoldingWeapon(player)
            || held.is(net.minecraft.tags.ItemTags.create(
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("schedulemc", "illegal_weapons")));
    }

    public static boolean isRobbable(CustomNPCEntity npc) {
        return npc.getNpcType() == NPCType.MERCHANT && npc.getNpcData() != null
            && npc.getNpcData().getShopData().getBuyShop() != null;
    }

    /** Ein Verkauf fuellt die Kasse des Haendlers. */
    public static void addToTill(CustomNPCEntity merchant, int price) {
        CompoundTag data = merchant.getNpcData().getCustomData();
        data.putInt(TILL_KEY, ShopRobberyRules.tillAfterSale(data.getInt(TILL_KEY), price));
    }

    /** Fuehrt den Ueberfall durch. Der Aufrufer prueft {@link #isArmed} und {@link #isRobbable}. */
    public static void rob(ServerPlayer player, CustomNPCEntity merchant) {
        long now = player.level().getGameTime();
        long today = player.level().getDayTime() / 24000L;
        CompoundTag shopData = merchant.getNpcData().getCustomData();
        CompoundTag playerData = player.getPersistentData();

        if (!merchant.getNpcData().getScheduleData().isWithinWorkingHours(player.level())) {
            player.displayClientMessage(Tx.c("The shop is closed."), true);
            return;
        }
        long lastShop = shopData.contains(LAST_ROBBERY_DAY_KEY) ? shopData.getLong(LAST_ROBBERY_DAY_KEY) : -1;
        if (!ShopRobberyRules.shopReady(lastShop, today)) {
            player.displayClientMessage(Tx.c("This shop was already robbed today."), true);
            return;
        }
        if (!ShopRobberyRules.playerReady(playerData.getLong(PLAYER_LAST_ROBBERY_KEY), now)) {
            player.displayClientMessage(Tx.c("Lay low for a few minutes before the next robbery."), true);
            return;
        }

        int loot = ShopRobberyRules.loot(shopData.getInt(TILL_KEY));
        if (loot <= 0) {
            player.displayClientMessage(Tx.c("The register is empty."), true);
            return;
        }

        shopData.putInt(TILL_KEY, 0);
        shopData.putLong(LAST_ROBBERY_DAY_KEY, today);
        playerData.putLong(PLAYER_LAST_ROBBERY_KEY, now);

        WalletManager.addMoney(player.getUUID(), loot);
        WalletManager.save();
        EconomyNetworkHandler.INSTANCE.send(PacketDistributor.PLAYER.with(() -> player),
            new SyncATMDataPacket(EconomyManager.getBalance(player.getUUID()),
                WalletManager.getBalance(player.getUUID()), true, ""));

        // The clerk calls the police right away: record, stars, witnesses, evidence
        CrimeReporter.commit(player, CrimeType.ROBBERY, merchant.blockPosition(), merchant.getNpcData().getNpcUUID());

        if (merchant.getLifeData() != null) {
            merchant.getLifeData().getEmotions().trigger(EmotionState.FEARFUL, 90f, FEAR_TICKS);
            merchant.getLifeData().getMemory().addMemory(player.getUUID(), MemoryType.CRIME_VICTIM,
                "Robbed the register for " + loot, 10);
        }
        player.sendSystemMessage(Tx.c("§c§lRobbery! §fThe clerk hands over §6%s §fand calls the police.", de.rolandsw.schedulemc.util.MoneyText.of(loot, 0)));
        de.rolandsw.schedulemc.npc.overhead.NPCOverhead.say(merchant, "overhead.merchant.robbed", de.rolandsw.schedulemc.npc.overhead.OverheadStatus.Style.ALERT);
        de.rolandsw.schedulemc.npc.overhead.NPCOverhead.status(merchant, de.rolandsw.schedulemc.npc.overhead.OverheadStatus.CALLING_POLICE);
    }
}
