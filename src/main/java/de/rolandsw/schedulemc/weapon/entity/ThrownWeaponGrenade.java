package de.rolandsw.schedulemc.weapon.entity;

import de.rolandsw.schedulemc.util.SmokeEmitter;
import de.rolandsw.schedulemc.weapon.grenade.GrenadeType;
import de.rolandsw.schedulemc.weapon.item.WeaponItems;
import de.rolandsw.schedulemc.weapon.sound.WeaponSounds;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.network.NetworkHooks;

public class ThrownWeaponGrenade extends ThrowableItemProjectile {
    private static final EntityDataAccessor<Integer> GRENADE_TYPE =
            SynchedEntityData.defineId(ThrownWeaponGrenade.class, EntityDataSerializers.INT);

    // Smoke-Granate: Partikel werden gestaffelt über SMOKE_BATCHES Ticks emittiert,
    // um den Spawn-Spike zu vermeiden. smokeBatch = -1 bedeutet inaktiv.
    private int    smokeBatch   = -1;
    private double smokeOriginX, smokeOriginY, smokeOriginZ;

    public ThrownWeaponGrenade(EntityType<? extends ThrowableItemProjectile> type, Level level) {
        super(type, level);
    }

    public ThrownWeaponGrenade(Level level, LivingEntity thrower, GrenadeType type) {
        super(WeaponEntities.THROWN_WEAPON_GRENADE.get(), thrower, level);
        this.entityData.set(GRENADE_TYPE, type.ordinal());
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(GRENADE_TYPE, 0);
    }

    private GrenadeType getGrenadeType() {
        GrenadeType[] values = GrenadeType.values();
        int index = Mth.clamp(entityData.get(GRENADE_TYPE), 0, values.length - 1);
        return values[index];
    }

    @Override
    protected Item getDefaultItem() {
        return switch (getGrenadeType()) {
            case FRAG -> WeaponItems.FRAG_GRENADE.get();
            case SMOKE -> WeaponItems.SMOKE_GRENADE.get();
            case FLASH -> WeaponItems.FLASH_GRENADE.get();
        };
    }

    @Override
    public void tick() {
        super.tick();
        // Gestaffelte Rauch-Emission: pro Tick ein Batch, nach SMOKE_BATCHES Ticks discard.
        if (smokeBatch >= 0 && !this.level().isClientSide
                && this.level() instanceof ServerLevel server) {
            SmokeEmitter.emitGrenadeSmokeBatch(server, smokeOriginX, smokeOriginY, smokeOriginZ, smokeBatch);
            smokeBatch++;
            if (smokeBatch >= SmokeEmitter.SMOKE_BATCHES) {
                this.discard();
            }
        }
    }

    @Override
    protected void onHit(HitResult result) {
        // eine liegende Rauchgranate trifft in jedem Tick erneut auf den Boden
        if (smokeBatch >= 0) return;
        super.onHit(result);
        if (!this.level().isClientSide) {
            GrenadeType type = getGrenadeType();
            var sound = switch (type) {
                case FRAG -> WeaponSounds.GRENADE_FRAG.get();
                case SMOKE -> WeaponSounds.GRENADE_SMOKE.get();
                case FLASH -> WeaponSounds.GRENADE_FLASH.get();
            };
            WeaponSounds.play(this.level(), this, sound, net.minecraft.sounds.SoundSource.PLAYERS,
                    type == GrenadeType.SMOKE ? 1.5F : 4.0F);
            switch (type) {
                case FRAG -> { explode(); this.discard(); }
                case SMOKE -> beginSmokeEmission();   // kein discard — tick() übernimmt das
                case FLASH -> { flash();   this.discard(); }
            }
        }
    }

    /**
     * Startet die gestaffelte Rauch-Emission.
     * Speichert die Aufschlagposition und aktiviert den Tick-Zähler.
     * onHit() gibt danach die Kontrolle ab — tick() emittiert Batch für Batch.
     */
    private void beginSmokeEmission() {
        if (smokeBatch >= 0) return;  // Doppel-Aufruf verhindern
        smokeOriginX = this.getX();
        smokeOriginY = this.getY();
        smokeOriginZ = this.getZ();
        smokeBatch = 0;
        // Granate einfrieren — keine weitere Bewegung nach Aufprall
        this.setDeltaMovement(0, 0, 0);
        this.setNoGravity(true);
    }

    private static final de.rolandsw.schedulemc.npc.crime.CrimeThrottle TERROR_THROTTLE =
        new de.rolandsw.schedulemc.npc.crime.CrimeThrottle();
    private static final long TERROR_COOLDOWN_TICKS = 60 * 20L;
    private static final double TERROR_NPC_RADIUS = 12.0;

    private void explode() {
        this.level().explode(this, this.getX(), this.getY(), this.getZ(), 3.0F, true, Level.ExplosionInteraction.MOB);
        if (this.level() instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            de.rolandsw.schedulemc.npc.life.witness.PerceptionService.noise(serverLevel, this.position(),
                de.rolandsw.schedulemc.npc.life.witness.PerceptionRules.Noise.EXPLOSION, this);
        }
        reportTerrorism();
    }

    /** Splittergranate bei NPCs oder auf einem Plot = Terrorismus (Cooldown gegen Mehrfachmeldung). */
    private void reportTerrorism() {
        if (!(this.getOwner() instanceof net.minecraft.server.level.ServerPlayer thrower)) return;
        net.minecraft.core.BlockPos pos = this.blockPosition();
        boolean onPlot = de.rolandsw.schedulemc.region.PlotManager.getPlotAt(pos) != null;
        boolean npcNear = !this.level().getEntitiesOfClass(de.rolandsw.schedulemc.npc.entity.CustomNPCEntity.class,
            this.getBoundingBox().inflate(TERROR_NPC_RADIUS)).isEmpty();
        if (!onPlot && !npcNear) return;
        if (!TERROR_THROTTLE.tryAcquire("terror:" + thrower.getUUID(), this.level().getGameTime(), TERROR_COOLDOWN_TICKS)) return;
        de.rolandsw.schedulemc.npc.life.witness.CrimeReporter.commitKnown(thrower,
            de.rolandsw.schedulemc.npc.life.witness.CrimeType.TERRORISM, pos, null);
    }

    private void flash() {
        if (this.level() instanceof ServerLevel server) {
            server.sendParticles(net.minecraft.core.particles.ParticleTypes.FLASH,
                    this.getX(), this.getY() + 0.5, this.getZ(), 6, 0.4, 0.3, 0.4, 0);
            server.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD,
                    this.getX(), this.getY() + 0.3, this.getZ(), 50, 0.1, 0.1, 0.1, 0.25);
        }
        AABB aabb = this.getBoundingBox().inflate(8);
        for (var entity : this.level().getEntities(this, aabb)) {
            if (entity instanceof LivingEntity living) {
                living.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 0));
                living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2));
            }
        }
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("GrenadeType", entityData.get(GRENADE_TYPE));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(GRENADE_TYPE, tag.getInt("GrenadeType"));
    }
}
