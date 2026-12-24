package de.rolandsw.schedulemc.weapon.gun;

import de.rolandsw.schedulemc.weapon.attachment.Attachment;
import de.rolandsw.schedulemc.weapon.attachment.BaseAttachmentItem;
import de.rolandsw.schedulemc.weapon.attachment.WeaponAttachments;
import de.rolandsw.schedulemc.weapon.entity.WeaponBulletEntity;
import de.rolandsw.schedulemc.weapon.item.WeaponItems;
import de.rolandsw.schedulemc.weapon.sound.WeaponSounds;
import de.rolandsw.schedulemc.weapon.upgrade.BaseFireModeUpgradeItem;
import de.rolandsw.schedulemc.weapon.upgrade.FireModeUpgradeType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public abstract class GunItem extends Item {
    protected final GunProperties properties;

    private static final String TAG_AMMO = "CurrentAmmo";
    private static final String TAG_FIRE_MODE = "FireMode";
    private static final String TAG_LAST_SHOT_TIME = "LastShotTime";
    private static final String TAG_SHOTS_FIRED = "ShotsFired";
    private static final String TAG_ATTACHMENT_1 = "Attachment1";
    private static final String TAG_ATTACHMENT_2 = "Attachment2";
    private static final String TAG_AMMO_TYPE = "AmmoType";
    private static final String TAG_UNLOCKED_MODES = "UnlockedModes";
    private static final String TAG_SINGLE_PRECISION = "SinglePrecisionUpgrade";
    private static final String TAG_LAST_FIRE_TIME = "LastFireTime";

    public GunItem(GunProperties properties) {
        super(new Item.Properties().stacksTo(1).durability(properties.getDurability()));
        this.properties = properties;
    }

    protected int getConfigRange() {
        return properties.getRange();
    }

    public int getCurrentAmmo(ItemStack stack) {
        return stack.getOrCreateTag().getInt(TAG_AMMO);
    }

    public void setCurrentAmmo(ItemStack stack, int ammo) {
        stack.getOrCreateTag().putInt(TAG_AMMO, Math.max(0, Math.min(ammo, properties.getMaxAmmo())));
    }

    public int getFireMode(ItemStack stack) {
        return stack.getOrCreateTag().getInt(TAG_FIRE_MODE);
    }

    public int getUnlockedModes(ItemStack stack) {
        CompoundTag tag = stack.getOrCreateTag();
        if (!tag.contains(TAG_UNLOCKED_MODES)) return 1;
        return tag.getInt(TAG_UNLOCKED_MODES);
    }

    public void setUnlockedModes(ItemStack stack, int bitmask) {
        stack.getOrCreateTag().putInt(TAG_UNLOCKED_MODES, bitmask);
    }

    public Set<Integer> getCompatibleFireModes() {
        return Set.of(0);
    }

    private static String modeName(int mode) {
        return net.minecraft.network.chat.Component.translatable("enum.fire_mode." + mode).getString();
    }

    private static String attachmentName(Attachment.Type type) {
        return net.minecraft.network.chat.Component
            .translatable("enum.attachment." + type.name().toLowerCase(java.util.Locale.ROOT)).getString();
    }

    public void cycleFireMode(ItemStack stack, Player player) {
        int current = getFireMode(stack);
        int unlocked = getUnlockedModes(stack);

        for (int i = 1; i <= 2; i++) {
            int next = (current + i) % 3;
            if ((unlocked & (1 << next)) != 0) {
                stack.getOrCreateTag().putInt(TAG_FIRE_MODE, next);
                String modeName = switch (next) {
                    case 0 -> "§a" + modeName(0);
                    case 1 -> "§e" + modeName(1);
                    case 2 -> "§c" + modeName(2);
                    default -> "";
                };
                player.displayClientMessage(de.rolandsw.schedulemc.util.Tx.c("Fire mode: %s", modeName), true);
                player.playSound(WeaponSounds.CLICK.get(), 0.5F, 1.0F);
                return;
            }
        }
        player.displayClientMessage(de.rolandsw.schedulemc.util.Tx.c("§7No further modes unlocked."), true);
    }

    public boolean addAttachment(ItemStack gunStack, Attachment attachment) {
        if (hasAttachmentType(gunStack, attachment.getType())) return false;
        CompoundTag tag = gunStack.getOrCreateTag();
        if (!tag.contains(TAG_ATTACHMENT_1)) {
            tag.putString(TAG_ATTACHMENT_1, attachment.getType().name());
            return true;
        }
        if (!tag.contains(TAG_ATTACHMENT_2)) {
            tag.putString(TAG_ATTACHMENT_2, attachment.getType().name());
            return true;
        }
        return false;
    }

    public boolean hasAttachmentType(ItemStack gunStack, Attachment.Type type) {
        if (!gunStack.hasTag()) return false;
        String name = type.name();
        CompoundTag tag = gunStack.getTag();
        return name.equals(tag.getString(TAG_ATTACHMENT_1)) || name.equals(tag.getString(TAG_ATTACHMENT_2));
    }

    public List<Attachment> getAttachments(ItemStack gunStack) {
        List<Attachment> result = new ArrayList<>();
        if (!gunStack.hasTag()) return result;
        CompoundTag tag = gunStack.getTag();
        if (tag.contains(TAG_ATTACHMENT_1)) {
            Attachment a = WeaponAttachments.getByType(tag.getString(TAG_ATTACHMENT_1));
            if (a != null) result.add(a);
        }
        if (tag.contains(TAG_ATTACHMENT_2)) {
            Attachment a = WeaponAttachments.getByType(tag.getString(TAG_ATTACHMENT_2));
            if (a != null) result.add(a);
        }
        return result;
    }

    @Override
    public boolean overrideOtherStackedOnMe(ItemStack thisStack, ItemStack other, Slot slot,
                                             ClickAction action, Player player, SlotAccess access) {
        if (action != ClickAction.SECONDARY) return false;

        if (other.getItem() instanceof BaseFireModeUpgradeItem upgradeItem) {
            FireModeUpgradeType upgradeType = upgradeItem.getUpgradeType();
            int requiredMode = upgradeType.getModeIndex();

            if (requiredMode != -1 && !getCompatibleFireModes().contains(requiredMode)) {
                if (!player.level().isClientSide) {
                    player.displayClientMessage(
                        de.rolandsw.schedulemc.util.Tx.c("§cThis weapon does not support this fire mode!"), true);
                }
                return true;
            }

            if (requiredMode != -1) {
                int unlocked = getUnlockedModes(thisStack);
                if ((unlocked & (1 << requiredMode)) != 0) {
                    if (!player.level().isClientSide) {
                        player.displayClientMessage(
                            de.rolandsw.schedulemc.util.Tx.c("§cThis mode is already unlocked!"), true);
                    }
                    return true;
                }
            } else {
                if (thisStack.getOrCreateTag().getBoolean(TAG_SINGLE_PRECISION)) {
                    if (!player.level().isClientSide) {
                        player.displayClientMessage(
                            de.rolandsw.schedulemc.util.Tx.c("§cPrecision upgrade already mounted!"), true);
                    }
                    return true;
                }
            }

            if (requiredMode != -1) {
                int unlocked = getUnlockedModes(thisStack);
                setUnlockedModes(thisStack, unlocked | (1 << requiredMode));
            } else {
                thisStack.getOrCreateTag().putBoolean(TAG_SINGLE_PRECISION, true);
            }
            other.shrink(1);
            if (!player.level().isClientSide) {
                player.displayClientMessage(
                    de.rolandsw.schedulemc.util.Tx.c("§a%s applied!", upgradeType.getDisplayName()), true);
            }
            return true;
        }

        if (!(other.getItem() instanceof BaseAttachmentItem attachmentItem)) return false;

        Attachment attachment = attachmentItem.getModAttachment();
        if (hasAttachmentType(thisStack, attachment.getType())) {
            if (!player.level().isClientSide) {
                player.displayClientMessage(
                    de.rolandsw.schedulemc.util.Tx.c("§cThis attachment is already mounted!"), true);
            }
            return true;
        }
        if (!addAttachment(thisStack, attachment)) {
            if (!player.level().isClientSide) {
                player.displayClientMessage(
                    de.rolandsw.schedulemc.util.Tx.c("§cAt most 2 attachments per weapon!"), true);
            }
            return true;
        }
        other.shrink(1);
        if (!player.level().isClientSide) {
            String name = switch (attachment.getType()) {
                case SCOPE -> attachmentName(Attachment.Type.SCOPE);
                case SILENCER -> attachmentName(Attachment.Type.SILENCER);
            };
            player.displayClientMessage(de.rolandsw.schedulemc.util.Tx.c("§a%s mounted!", name), true);
        }
        return true;
    }

    public Item getLoadedAmmoType(ItemStack gunStack) {
        if (!gunStack.hasTag() || !gunStack.getTag().contains(TAG_AMMO_TYPE))
            return WeaponItems.AMMO_STANDARD.get();
        String ammoKey = gunStack.getTag().getString(TAG_AMMO_TYPE);
        Item found = ForgeRegistries.ITEMS.getValue(new ResourceLocation(ammoKey));
        return found != null ? found : WeaponItems.AMMO_STANDARD.get();
    }

    public void setLoadedAmmoType(ItemStack gunStack, Item ammoItem) {
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(ammoItem);
        if (key != null) {
            gunStack.getOrCreateTag().putString(TAG_AMMO_TYPE, key.toString());
        }
    }

    /** Ob beide Haende die Waffe halten. */
    public boolean isTwoHanded() {
        return true;
    }

    @Override
    public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
        // Schon hier anlegen (beim Erzeugen des Gegenstands): eine Armhaltung, die erst nach dem ersten Zeichnen
        // eines Spielers entsteht, laesst HumanoidModel abstuerzen
        var pose = isTwoHanded() ? de.rolandsw.schedulemc.weapon.client.WeaponArmPoses.TWO_HANDED
                : de.rolandsw.schedulemc.weapon.client.WeaponArmPoses.ONE_HANDED;
        consumer.accept(new net.minecraftforge.client.extensions.common.IClientItemExtensions() {
            @Override
            public net.minecraft.client.model.HumanoidModel.ArmPose getArmPose(
                    net.minecraft.world.entity.LivingEntity entity, InteractionHand hand, ItemStack stack) {
                return pose;
            }
        });
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack gunStack = player.getItemInHand(hand);

        if (player.isShiftKeyDown()) {
            if (!level.isClientSide) {
                cycleFireMode(gunStack, player);
            }
            return InteractionResultHolder.success(gunStack);
        }

        return InteractionResultHolder.pass(gunStack);
    }

    public boolean isOnCooldown(ItemStack stack, Level level) {
        long lastFire = stack.getOrCreateTag().getLong(TAG_LAST_FIRE_TIME);
        return level.getGameTime() - lastFire < getCurrentCooldown(stack);
    }

    public void performShots(Level level, Player player, ItemStack gunStack, int count) {
        if (isOnCooldown(gunStack, level)) return;
        for (int i = 0; i < count; i++) {
            if (!canShoot(gunStack, player)) break;
            if (!player.isCreative()) {
                int currentAmmo = getCurrentAmmo(gunStack);
                if (currentAmmo <= 0) break;
                setCurrentAmmo(gunStack, currentAmmo - 1);
            }
            shootProjectile(level, player, gunStack);
            addShotHistory(gunStack, level);
        }
        gunStack.getOrCreateTag().putLong(TAG_LAST_FIRE_TIME, level.getGameTime());
    }

    public void shootProjectile(Level level, Player player, ItemStack gunStack) {
        Item ammoType = getLoadedAmmoType(gunStack);
        List<Attachment> attachments = getAttachments(gunStack);

        float baseDamage = properties.getBaseDamage();
        if (ammoType == WeaponItems.AMMO_AP.get()) baseDamage *= 0.8;
        // Gummimunition: die Daempfung (x0,3) und die Effekte setzt das Geschoss (WeaponBulletEntity) - hier nicht doppelt
        for (Attachment a : attachments) baseDamage *= a.getDamageMultiplier();

        Attachment firstAttachment = attachments.isEmpty() ? null : attachments.get(0);
        WeaponBulletEntity bullet = new WeaponBulletEntity(level, player, baseDamage, ammoType, firstAttachment, getConfigRange());
        double accuracy = getCurrentAccuracy(gunStack, level);
        double spread;
        if (getFireMode(gunStack) == 0) {
            spread = (1.0 - accuracy) * 0.1;
        } else {
            int shotsFired = getShotsFired(gunStack);
            spread = (1.0 - accuracy) * 0.1 * (1 + shotsFired * 0.1);
        }

        Vec3 lookVec = player.getLookAngle();
        bullet.shoot(
                lookVec.x + (level.random.nextDouble() - 0.5) * spread,
                lookVec.y + (level.random.nextDouble() - 0.5) * spread,
                lookVec.z + (level.random.nextDouble() - 0.5) * spread,
                3.0F, 0F
        );

        if (EnchantmentHelper.getItemEnchantmentLevel(Enchantments.FLAMING_ARROWS, gunStack) > 0) {
            bullet.setSecondsOnFire(100);
        }

        level.addFreshEntity(bullet);

        float volume = 1.0f;
        for (Attachment a : attachments) volume *= a.getSoundMultiplier();
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                WeaponSounds.GUN_SHOT.get(), SoundSource.PLAYERS, volume, 1.0F);

        if (level instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            boolean silenced = false;
            for (Attachment a : attachments) {
                if (a.getType() == Attachment.Type.SILENCER) silenced = true;
            }
            de.rolandsw.schedulemc.npc.life.witness.PerceptionService.noise(serverLevel, player.position(),
                silenced ? de.rolandsw.schedulemc.npc.life.witness.PerceptionRules.Noise.SILENCED_SHOT
                         : de.rolandsw.schedulemc.npc.life.witness.PerceptionRules.Noise.GUNSHOT, player);
        }

        // Muzzle flash particles disabled
    }

    /** Anzahl Projektile pro Schuss (Schrotflinte: 5). */
    public int pelletsPerShot() {
        return 1;
    }

    /**
     * Schuss durch ein beliebiges Lebewesen (z. B. Polizei-NPC): gleiche Geschosse, Reichweite und Basisschaden
     * wie bei Spielern, aber ohne Magazin und Aufsaetze.
     *
     * @param aim              Zielrichtung (normiert)
     * @param damageMultiplier Faktor auf den Basisschaden der Waffe
     * @param spread           Streuung je Achse (0 = perfekt)
     */
    public void shootAs(Level level, net.minecraft.world.entity.LivingEntity shooter, Vec3 aim, Item ammoType,
                        float damageMultiplier, double spread) {
        for (int i = 0; i < pelletsPerShot(); i++) {
            WeaponBulletEntity bullet = new WeaponBulletEntity(level, shooter,
                    properties.getBaseDamage() * damageMultiplier, ammoType, null, getConfigRange());
            bullet.shoot(
                    aim.x + (level.random.nextDouble() - 0.5) * spread,
                    aim.y + (level.random.nextDouble() - 0.5) * spread,
                    aim.z + (level.random.nextDouble() - 0.5) * spread,
                    3.0F, 0F);
            level.addFreshEntity(bullet);
        }
        level.playSound(null, shooter.getX(), shooter.getY(), shooter.getZ(),
                WeaponSounds.GUN_SHOT.get(), SoundSource.HOSTILE, 1.0F, 1.0F);
    }

    public boolean canShoot(ItemStack stack, Player player) {
        if (player.isCreative()) return true;
        if (properties.usesMagazines()) {
            return getCurrentAmmo(stack) > 0;
        } else {
            return hasAmmo(player);
        }
    }

    private boolean hasAmmo(Player player) {
        for (ItemStack stack : player.getInventory().items) {
            if (stack.getItem() == properties.getAmmoType()) return true;
        }
        return false;
    }

    public void reload(Player player, ItemStack gunStack) {
        if (getCurrentAmmo(gunStack) >= properties.getMaxAmmo()) return;
        if (player.isCreative()) {
            setCurrentAmmo(gunStack, properties.getMaxAmmo());
            return;
        }
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.getItem() == properties.getAmmoType()) {
                stack.shrink(1);
                setCurrentAmmo(gunStack, properties.getMaxAmmo());
                player.playSound(WeaponSounds.RELOAD.get(), 1.0F, 1.0F);
                return;
            }
        }
        player.displayClientMessage(de.rolandsw.schedulemc.util.Tx.c("§cNo magazine found!"), true);
    }

    private int getShotsFired(ItemStack stack) {
        return stack.getOrCreateTag().getInt(TAG_SHOTS_FIRED);
    }

    public void addShotHistory(ItemStack stack, Level level) {
        CompoundTag tag = stack.getOrCreateTag();
        int shots = Math.min(tag.getInt(TAG_SHOTS_FIRED) + 1, 1000);
        tag.putInt(TAG_SHOTS_FIRED, shots);
        tag.putLong(TAG_LAST_SHOT_TIME, level.getGameTime());
    }

    public void resetShotHistory(ItemStack stack) {
        stack.getOrCreateTag().putInt(TAG_SHOTS_FIRED, 0);
    }

    protected double getCurrentAccuracy(ItemStack stack, Level level) {
        double accuracy = properties.getBaseAccuracy();
        for (Attachment a : getAttachments(stack)) accuracy *= a.getAccuracyMultiplier();
        int shots = getShotsFired(stack);
        long last = stack.getOrCreateTag().getLong(TAG_LAST_SHOT_TIME);
        long now = level.getGameTime();
        long elapsed = now - last;
        if (elapsed < 0 || elapsed > 40) {
            resetShotHistory(stack);
        } else {
            accuracy *= Math.max(0.5, 1.0 - shots * 0.05);
        }
        if (getFireMode(stack) == 0 && stack.getOrCreateTag().getBoolean(TAG_SINGLE_PRECISION)) {
            accuracy = Math.min(1.0, accuracy * 1.1);
        }
        return accuracy;
    }

    public int getCurrentCooldown(ItemStack stack) {
        int cd = properties.getBaseCooldown();
        for (Attachment a : getAttachments(stack)) {
            if (a.getType() == Attachment.Type.SILENCER) {
                cd = (int) (cd * 1.2f);
            }
        }
        return cd;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        int ammo = getCurrentAmmo(stack);
        tooltip.add(de.rolandsw.schedulemc.util.Tx.c("§7Ammo: §a%s/%s", ammo, properties.getMaxAmmo()));
        int mode = getFireMode(stack);
                tooltip.add(de.rolandsw.schedulemc.util.Tx.c("§7Mode: §e%s", modeName(mode)));
        List<Attachment> atts = getAttachments(stack);
        if (!atts.isEmpty()) {
            String names = atts.stream()
                .map(a -> switch (a.getType()) {
                    case SCOPE -> attachmentName(Attachment.Type.SCOPE);
                    case SILENCER -> attachmentName(Attachment.Type.SILENCER);
                })
                .collect(Collectors.joining(", "));
            tooltip.add(de.rolandsw.schedulemc.util.Tx.c("§7Attachments: §d%s", names));
        }
        if (stack.hasTag()) {
            int unlocked = getUnlockedModes(stack);
            List<String> modeNames = new ArrayList<>();
            if ((unlocked & 2) != 0) modeNames.add(modeName(1));
            if ((unlocked & 4) != 0) modeNames.add(modeName(2));
            if (!modeNames.isEmpty()) {
                tooltip.add(de.rolandsw.schedulemc.util.Tx.c("§7Unlocked modes: §e%s", String.join(", ", modeNames)));
            }
            if (stack.getTag().getBoolean(TAG_SINGLE_PRECISION)) {
                tooltip.add(de.rolandsw.schedulemc.util.Tx.c("§7Upgrade: §aPrecision improvement (+10%%)"));
            }
        }
        Item ammoType = getLoadedAmmoType(stack);
        tooltip.add(de.rolandsw.schedulemc.util.Tx.c("§7Loaded ammo: §b%s", ammoType.getDescription().getString()));
    }

    public GunProperties getProperties() { return properties; }
}
