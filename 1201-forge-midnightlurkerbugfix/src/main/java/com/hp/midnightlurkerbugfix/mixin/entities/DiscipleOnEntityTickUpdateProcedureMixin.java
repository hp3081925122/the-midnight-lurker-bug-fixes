package com.hp.midnightlurkerbugfix.mixin.entities;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.helper.EntityFixHelper;
import net.mcreator.midnightlurker.entity.DiscipleEntity;
import net.mcreator.midnightlurker.entity.MidnightLurkerBossEntity;
import net.mcreator.midnightlurker.entity.MidnightLurkerBossFinalFormEntity;
import net.mcreator.midnightlurker.init.MidnightlurkerModEntities;
import net.mcreator.midnightlurker.network.MidnightlurkerModVariables;
import net.mcreator.midnightlurker.procedures.DiscipleOnEntityTickUpdateProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.UUID;

/**
 * 修复 DiscipleOnEntityTickUpdateProcedure：
 * 1. 修复 getValue != 0.13 却写 setBaseValue(0.15) 导致的每 tick 属性同步死循环；
 * 2. 缓存随机召唤数量（修复 MCR-54）并施加 MAX_NEARBY_SUMMONED_ENTITIES 密度上限；
 * 3. 限制仆从寻主 400 格全实体扫描为限域节流定向查询，并移除客户端类引用（MCR-03）。
 */
@Mixin(DiscipleOnEntityTickUpdateProcedure.class)
public abstract class DiscipleOnEntityTickUpdateProcedureMixin {
    @Unique
    private static final UUID DISCIPLE_AGGRO_FLY_UUID = UUID.fromString("8a9e41d2-6b7c-4f21-9c12-104e2a000011");
    @Unique
    private static final ResourceLocation SOUND_BREATH = new ResourceLocation("midnightlurker", "entity.disciple.breath");
    @Unique
    private static final ResourceLocation SOUND_SCREECH = new ResourceLocation("midnightlurker", "entity.disciple.screech");
    @Unique
    private static final ResourceLocation SOUND_MINION_SPAWN = new ResourceLocation("midnightlurker", "entity.lurker_missile_projectile.spawn");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void midnightlurkerbugfix$fixDiscipleTick(
            LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci
    ) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITIES_AI_AND_PROJECTILES, true)) {
            return;
        }
        ci.cancel();
        if (!(world instanceof ServerLevel serverLevel) || !(entity instanceof DiscipleEntity disciple)) {
            return;
        }

        // 用瞬时 AttributeModifier 控制激怒飞行加速，避免每 tick setBaseValue 同步风暴
        int aggro = disciple.getEntityData().get(DiscipleEntity.DATA_IsAggressive);
        AttributeInstance flySpeed = disciple.getAttribute(Attributes.FLYING_SPEED);
        if (flySpeed != null) {
            if (aggro > 0) {
                if (flySpeed.getModifier(DISCIPLE_AGGRO_FLY_UUID) == null) {
                    flySpeed.addTransientModifier(new AttributeModifier(
                            DISCIPLE_AGGRO_FLY_UUID, "disciple_aggro_fly", 0.05, AttributeModifier.Operation.ADDITION
                    ));
                }
            } else if (flySpeed.getModifier(DISCIPLE_AGGRO_FLY_UUID) != null) {
                flySpeed.removeModifier(DISCIPLE_AGGRO_FLY_UUID);
            }
        }

        int attackAnim = disciple.getEntityData().get(DiscipleEntity.DATA_AttackAnimTime);
        if (attackAnim > 0) {
            disciple.getEntityData().set(DiscipleEntity.DATA_AttackAnimTime, attackAnim - 1);
        }
        if (disciple.isPassenger()) {
            disciple.stopRiding();
        }

        LivingEntity target = disciple.getTarget();
        if (target != null && target.isAlive() && (!(target instanceof Player) || EntityFixHelper.isSurvivalOrAdventure(target)) && aggro < 6) {
            aggro += 10;
            disciple.getEntityData().set(DiscipleEntity.DATA_IsAggressive, aggro);
        }
        if (aggro > 0) {
            aggro--;
            disciple.getEntityData().set(DiscipleEntity.DATA_IsAggressive, aggro);
        }

        int waitAfterSpawn = disciple.getEntityData().get(DiscipleEntity.DATA_WaitAfterSpawn);
        if (waitAfterSpawn < 5) {
            waitAfterSpawn++;
            disciple.getEntityData().set(DiscipleEntity.DATA_WaitAfterSpawn, waitAfterSpawn);
        }

        boolean isMinion = disciple.getEntityData().get(DiscipleEntity.DATA_IsMinion);
        if (!isMinion && waitAfterSpawn >= 5) {
            int screechTimer = disciple.getEntityData().get(DiscipleEntity.DATA_ScreechTimer);
            MidnightlurkerModVariables.WorldVariables worldVars = MidnightlurkerModVariables.WorldVariables.get(serverLevel);
            if (screechTimer == 0
                    && worldVars.DiscipleScreechCooldown == 0.0
                    && Math.random() > 0.6
                    && aggro > 0
                    && serverLevel.dayTime() % 200L == 199L) {
                worldVars.DiscipleScreechCooldown = Mth.nextInt(serverLevel.getRandom(), 143, 1243);
                worldVars.markSyncDirty();
                screechTimer = 1;
                disciple.getEntityData().set(DiscipleEntity.DATA_ScreechTimer, 1);
            }
            if (screechTimer > 0 && screechTimer < 43) {
                disciple.setDeltaMovement(Vec3.ZERO);
                double soundY = y + disciple.getBbHeight() * 0.75;
                if (screechTimer == 3) {
                    EntityFixHelper.playSoundAt(serverLevel, x, soundY, z, SOUND_BREATH, SoundSource.HOSTILE, 1.5F, 1.0F);
                } else if (screechTimer == 14) {
                    EntityFixHelper.playSoundAt(serverLevel, x, soundY, z, SOUND_SCREECH, SoundSource.HOSTILE, 1.5F, 1.0F);
                }
                screechTimer++;
                disciple.getEntityData().set(DiscipleEntity.DATA_ScreechTimer, screechTimer);
            }
            if (screechTimer >= 43) {
                disciple.getEntityData().set(DiscipleEntity.DATA_ScreechTimer, 0);
                int maxNearby = EntityFixHelper.getMaxNearbySummoned();
                int existing = EntityFixHelper.countNearbyEntities(serverLevel, DiscipleEntity.class, x, y, z, 64.0);
                int canSpawn = Math.max(0, maxNearby - existing);
                RandomSource rand = serverLevel.getRandom();
                int summonCount = Math.min(canSpawn, Mth.nextInt(rand, 3, 6));
                int ownerId = disciple.getEntityData().get(DiscipleEntity.DATA_MainDisid);

                for (int i = 0; i < summonCount; i++) {
                    int mx = Mth.floor(x) + Mth.nextInt(rand, -20, 20);
                    int mz = Mth.floor(z) + Mth.nextInt(rand, -20, 20);
                    BlockPos spawnPos = midnightlurkerbugfix$pickMinionPos(serverLevel, x, y, z, mx, mz);
                    Entity spawned = MidnightlurkerModEntities.DISCIPLE.get().spawn(serverLevel, spawnPos, MobSpawnType.MOB_SUMMONED);
                    if (spawned instanceof DiscipleEntity minion) {
                        minion.setDeltaMovement(Vec3.ZERO);
                        minion.getEntityData().set(DiscipleEntity.DATA_IsMinion, true);
                        minion.getEntityData().set(DiscipleEntity.DATA_OwnerDisid, ownerId);
                        serverLevel.sendParticles(
                                ParticleTypes.LARGE_SMOKE,
                                minion.getX(), minion.getY() + minion.getBbHeight() * 0.5, minion.getZ(),
                                20, 0.2, 0.3, 0.2, 0.001
                        );
                        EntityFixHelper.playSoundAt(
                                serverLevel, minion.getX(), minion.getY() + minion.getBbHeight() * 0.75, minion.getZ(),
                                SOUND_MINION_SPAWN, SoundSource.HOSTILE, 1.0F, 0.8F
                        );
                    }
                }
            }
        }

        if (isMinion && waitAfterSpawn >= 5) {
            AttributeInstance maxHp = disciple.getAttribute(Attributes.MAX_HEALTH);
            if (maxHp != null && maxHp.getBaseValue() > 16.0) {
                maxHp.setBaseValue(16.0);
                if (disciple.getHealth() > 16.0F) {
                    disciple.setHealth(16.0F);
                }
            }
            if (!EntityFixHelper.shouldRunThrottledTick(disciple, EntityFixHelper.getScanThrottleTicks())) {
                return;
            }
            double scanRadius = EntityFixHelper.clampScanRadius(96.0);
            int ownerId = disciple.getEntityData().get(DiscipleEntity.DATA_OwnerDisid);
            if (ownerId != 0) {
                Vec3 center = new Vec3(x, y, z);
                List<DiscipleEntity> nearbyDisciples = serverLevel.getEntitiesOfClass(
                        DiscipleEntity.class, new AABB(center, center).inflate(scanRadius), e -> e != disciple && e.isAlive()
                );
                for (DiscipleEntity other : nearbyDisciples) {
                    if (other.getEntityData().get(DiscipleEntity.DATA_MainDisid) == ownerId) {
                        LivingEntity ownerTarget = other.getTarget();
                        if (ownerTarget != null && ownerTarget.isAlive() && ownerTarget != other
                                && (!(ownerTarget instanceof Player) || EntityFixHelper.isSurvivalOrAdventure(ownerTarget))) {
                            disciple.setTarget(ownerTarget);
                        }
                        break;
                    }
                }
            } else {
                boolean hasBoss = EntityFixHelper.countNearbyEntities(serverLevel, MidnightLurkerBossEntity.class, x, y, z, scanRadius) > 0
                        || EntityFixHelper.countNearbyEntities(serverLevel, MidnightLurkerBossFinalFormEntity.class, x, y, z, scanRadius) > 0;
                if (hasBoss) {
                    Player nearest = EntityFixHelper.findNearestPlayer(serverLevel, x, y, z, scanRadius, true);
                    if (nearest != null && disciple.getTarget() != nearest) {
                        disciple.setTarget(nearest);
                    }
                }
            }
        }
    }

    @Unique
    private static BlockPos midnightlurkerbugfix$pickMinionPos(ServerLevel level, double x, double y, double z, int mx, int mz) {
        BlockPos probe = new BlockPos(mx, Mth.floor(y), mz);
        if (level.hasChunkAt(probe)) {
            int topY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, mx, mz);
            if (level.getBlockState(new BlockPos(mx, topY - 1, mz)).canOcclude()
                    && !level.getBlockState(new BlockPos(mx, topY, mz)).canOcclude()
                    && !level.getBlockState(new BlockPos(mx, topY + 1, mz)).canOcclude()) {
                return new BlockPos(mx, topY, mz);
            }
            int iy = Mth.floor(y);
            if (!level.getBlockState(new BlockPos(mx, iy - 1, mz)).canOcclude()
                    && !level.getBlockState(new BlockPos(mx, iy, mz)).canOcclude()
                    && !level.getBlockState(new BlockPos(mx, iy + 1, mz)).canOcclude()) {
                return new BlockPos(mx, iy, mz);
            }
        }
        return BlockPos.containing(x, y, z);
    }
}
