package com.schoolescape;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public abstract class SchoolNpc extends PathfinderMob {
    private static final EntityDataAccessor<Integer> SKIN = SynchedEntityData.defineId(SchoolNpc.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> PERSONALITY = SynchedEntityData.defineId(SchoolNpc.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> SITTING = SynchedEntityData.defineId(SchoolNpc.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> TALKING = SynchedEntityData.defineId(SchoolNpc.class, EntityDataSerializers.BOOLEAN);
    private int talkTicks;

    protected SchoolNpc(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(SKIN, 0);
        entityData.define(PERSONALITY, 0);
        entityData.define(SITTING, false);
        entityData.define(TALKING, false);
    }

    public abstract void initIdentity(RandomSource r);
    protected abstract void reactToAttack(ServerPlayer p);

    public int getSkin() { return entityData.get(SKIN); }
    public void setSkin(int s) { entityData.set(SKIN, s); }
    public int getPersonality() { return entityData.get(PERSONALITY); }
    public void setPersonality(int p) { entityData.set(PERSONALITY, p); }
    public boolean isSitting() { return entityData.get(SITTING); }
    public boolean isTalking() { return entityData.get(TALKING); }
    public SchoolSchedule.Phase phase() { return SchoolSchedule.at(level()); }

    public void talkFor(int ticks) { talkTicks = ticks; entityData.set(TALKING, true); }

    public void sit(Vec3 seat) {
        entityData.set(SITTING, true);
        setNoGravity(true);
        getNavigation().stop();
        setDeltaMovement(Vec3.ZERO);
        setPos(seat.x, seat.y, seat.z);
        setYRot(180F); yBodyRot = 180F; yHeadRot = 180F;
    }

    public void stand() {
        if (isSitting()) {
            entityData.set(SITTING, false);
            setNoGravity(false);
            setPos(getX(), getY() + 0.6, getZ());
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide && talkTicks > 0 && --talkTicks == 0) entityData.set(TALKING, false);
        if (isSitting()) setDeltaMovement(Vec3.ZERO);
    }

    @Override
    public boolean isPushable() { return !isSitting() && super.isPushable(); }

    @Override
    public boolean hurt(DamageSource src, float amount) {
        if (src.getEntity() instanceof Player pl) {
            if (!level().isClientSide && pl instanceof ServerPlayer sp && !sp.isCreative()) reactToAttack(sp);
            return false;
        }
        return super.hurt(src, amount);
    }

    @Override
    protected SoundEvent getAmbientSound() { return isSitting() ? null : SoundEvents.VILLAGER_AMBIENT; }
    @Override
    protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.VILLAGER_HURT; }

    @Override
    public void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t);
        t.putInt("NpcSkin", getSkin());
        t.putInt("NpcPersonality", getPersonality());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        if (t.contains("NpcSkin")) setSkin(t.getInt("NpcSkin"));
        if (t.contains("NpcPersonality")) setPersonality(t.getInt("NpcPersonality"));
    }

    @Override
    public net.minecraft.world.entity.SpawnGroupData finalizeSpawn(net.minecraft.world.level.ServerLevelAccessor lvl,
            net.minecraft.world.DifficultyInstance diff, net.minecraft.world.entity.MobSpawnType type,
            @javax.annotation.Nullable net.minecraft.world.entity.SpawnGroupData data,
            @javax.annotation.Nullable CompoundTag tag) {
        data = super.finalizeSpawn(lvl, diff, type, data, tag);
        initIdentity(lvl.getRandom());
        return data;
    }
}
