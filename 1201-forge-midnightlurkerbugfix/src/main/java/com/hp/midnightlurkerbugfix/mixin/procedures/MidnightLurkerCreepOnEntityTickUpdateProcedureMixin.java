package com.hp.midnightlurkerbugfix.mixin.procedures;

import com.hp.midnightlurkerbugfix.helper.ProcFixHelper;
import net.mcreator.midnightlurker.configuration.LurkerConfigConfiguration;
import net.mcreator.midnightlurker.entity.MidnightLurkerEntity;
import net.mcreator.midnightlurker.init.MidnightlurkerModMobEffects;
import net.mcreator.midnightlurker.init.MidnightlurkerModParticleTypes;
import net.mcreator.midnightlurker.network.MidnightlurkerModVariables;
import net.mcreator.midnightlurker.procedures.MidnightLurkerCreepOnEntityTickUpdateProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 MidnightLurkerCreepOnEntityTickUpdateProcedure 极端 TPS 热点：
 * 1. 仅服务端运行，消除客户端幽灵瞬移；
 * 2. 以单次最近玩家查询 + 视线夹角点积 + hasLineOfSight 替代每刻 2250 次 300^3 排序扫描与 450 次射线检测；
 * 3. 按 SCAN_THROTTLE_TICKS 节流视线检测，并校验区块已加载避免未加载区块高度图同步卡顿。
 */
@Mixin(value = MidnightLurkerCreepOnEntityTickUpdateProcedure.class, remap = false)
public abstract class MidnightLurkerCreepOnEntityTickUpdateProcedureMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void mlbf$optimizedCreepTick(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
        if (!ProcFixHelper.isTpsFixEnabled()) {
            return;
        }
        ci.cancel();
        if (!(world instanceof ServerLevel serverLevel) || !(entity instanceof MidnightLurkerEntity lurker) || !lurker.isAlive()) {
            return;
        }

        double maxRange = ProcFixHelper.clampScanRadius(150.0);
        Player nearest = serverLevel.getNearestPlayer(x, y, z, maxRange, false);
        double distSq = nearest != null ? nearest.distanceToSqr(x, y, z) : Double.MAX_VALUE;
        boolean hasInvis = lurker.hasEffect(MobEffects.INVISIBILITY);

        // 1. 隐身状态下在玩家 10~maxRange 格之间尝试安全随机瞬移
        if (hasInvis && nearest != null && distSq > 100.0) {
            double spawnX = nearest.getX() + Mth.nextInt(serverLevel.random, -10, 10);
            double spawnZ = nearest.getZ() + Mth.nextInt(serverLevel.random, -10, 10);
            int bx = Mth.floor(spawnX);
            int bz = Mth.floor(spawnZ);
            if (serverLevel.hasChunkAt(new BlockPos(bx, Mth.floor(y), bz))) {
                int surfaceY = serverLevel.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx, bz);
                if (serverLevel.isEmptyBlock(new BlockPos(bx, surfaceY, bz))
                        && serverLevel.isEmptyBlock(new BlockPos(bx, surfaceY + 2, bz))
                        && serverLevel.isEmptyBlock(new BlockPos(bx, surfaceY + 3, bz))
                        && !serverLevel.isEmptyBlock(new BlockPos(bx, surfaceY - 1, bz))) {
                    lurker.teleportTo(spawnX, surfaceY, spawnZ);
                }
            }
        }

        // 2. 隐身瞬移音频与静噪效果
        if (hasInvis) {
            int tpTimer = lurker.getEntityData().get(MidnightLurkerEntity.DATA_CreepTeleportTimer);
            if (tpTimer < 2) {
                tpTimer++;
                lurker.getEntityData().set(MidnightLurkerEntity.DATA_CreepTeleportTimer, tpTimer);
            }
            if (tpTimer == 1) {
                ProcFixHelper.playSoundSafe(serverLevel, x, y + 1.6, z, "midnightlurker:entity.midnight_lurker.disappear", SoundSource.NEUTRAL, 1.0F, 1.0F);
                if (nearest != null && distSq <= 35.0 * 35.0 && serverLevel.random.nextDouble() > 0.7) {
                    ProcFixHelper.refreshEffectIfNeeded(nearest, MidnightlurkerModMobEffects.STATIC_EFFECT.get(), 46, 0, 10);
                }
            }
            MobEffectInstance invisInst = lurker.getEffect(MobEffects.INVISIBILITY);
            if (invisInst != null && invisInst.getDuration() == 1) {
                ProcFixHelper.playSoundSafe(serverLevel, x, y + 1.6, z, "midnightlurker:entity.midnight_lurker.disappear", SoundSource.NEUTRAL, 1.0F, 1.0F);
            }
        } else if (lurker.getEntityData().get(MidnightLurkerEntity.DATA_CreepTeleportTimer) > 0) {
            lurker.getEntityData().set(MidnightLurkerEntity.DATA_CreepTeleportTimer, 0);
        }

        // 3. 视线凝视检测（节流并以 O(1) 点积 + hasLineOfSight 替代 2250 次 300^3 扫描）
        int throttle = Math.min(ProcFixHelper.getScanThrottleTicks(), 5);
        if (nearest != null
                && distSq > 100.0
                && !Boolean.TRUE.equals(lurker.getEntityData().get(MidnightLurkerEntity.DATA_InvisLogic))
                && (throttle <= 1 || (lurker.tickCount % throttle) == 0)) {
            Vec3 eyePos = nearest.getEyePosition(1.0F);
            Vec3 toLurker = lurker.getBoundingBox().getCenter().subtract(eyePos);
            double lenSq = toLurker.lengthSqr();
            if (lenSq > 1.0E-4) {
                double dot = nearest.getViewVector(1.0F).normalize().dot(toLurker.normalize());
                if (dot > 0.96 && nearest.hasLineOfSight(lurker)) {
                    if (lurker.getEntityData().get(MidnightLurkerEntity.DATA_CreepTeleportNumber) == 0) {
                        lurker.getEntityData().set(MidnightLurkerEntity.DATA_CreepTeleportNumber, 1);
                    }
                }
            }
        }

        // 4. 推进隐身瞬移计数与消失/切换形态逻辑
        int tpNum = lurker.getEntityData().get(MidnightLurkerEntity.DATA_CreepTeleportNumber);
        if (tpNum > 0 && tpNum < 48) {
            if (tpNum == 13) {
                lurker.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 25, 0, false, false));
            }
            tpNum++;
            lurker.getEntityData().set(MidnightLurkerEntity.DATA_CreepTeleportNumber, tpNum >= 48 ? 0 : tpNum);
        } else if (tpNum >= 48) {
            lurker.getEntityData().set(MidnightLurkerEntity.DATA_CreepTeleportNumber, 0);
        }

        if (nearest != null && distSq <= 4.0) {
            int creepDespawn = lurker.getEntityData().get(MidnightLurkerEntity.DATA_CreepDespawn);
            if (creepDespawn >= 3) {
                if (lurker.getEntityData().get(MidnightLurkerEntity.DATA_DespawnTime) == 0) {
                    lurker.getEntityData().set(MidnightLurkerEntity.DATA_DespawnTime, 1);
                }
            } else {
                ProcFixHelper.playSoundSafe(serverLevel, x, y + 1.6, z, "midnightlurker:entity.midnight_lurker.change", SoundSource.NEUTRAL, 1.0F, 1.0F);
                lurker.getEntityData().set(MidnightLurkerEntity.DATA_AI, 6);
            }
        }

        if (serverLevel.random.nextDouble() > 0.9) {
            serverLevel.sendParticles((SimpleParticleType) MidnightlurkerModParticleTypes.VOID_DOT.get(), x, y, z, 2, 0.3, 1.2, 0.3, 0.1);
        }

        if (nearest != null && distSq <= 16.0) {
            int enc = lurker.getEntityData().get(MidnightLurkerEntity.DATA_Encounter);
            if (enc < 2) {
                enc++;
                lurker.getEntityData().set(MidnightLurkerEntity.DATA_Encounter, enc);
            }
            if (enc == 1) {
                nearest.getCapability(MidnightlurkerModVariables.PLAYER_VARIABLES).ifPresent(capability -> {
                    if (capability.encounternumber < 6.0) {
                        capability.encounternumber += 1.0;
                        capability.markSyncDirty();
                    }
                });
            }
        }

        lurker.getEntityData().set(MidnightLurkerEntity.DATA_InvisLogic, hasInvis);

        boolean persistDay = true;
        try {
            persistDay = Boolean.TRUE.equals(LurkerConfigConfiguration.LURKER_PERSIST_DURING_DAY.get());
        } catch (Throwable ignored) {
        }
        if (!persistDay && ((Level) serverLevel).isDay() && y > 60.0
                && lurker.getEntityData().get(MidnightLurkerEntity.DATA_DespawnTime) == 0) {
            lurker.getEntityData().set(MidnightLurkerEntity.DATA_DespawnTime, 1);
        }
    }
}
