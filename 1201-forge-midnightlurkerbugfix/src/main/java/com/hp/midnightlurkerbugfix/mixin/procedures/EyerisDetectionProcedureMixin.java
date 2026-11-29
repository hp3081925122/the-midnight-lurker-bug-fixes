package com.hp.midnightlurkerbugfix.mixin.procedures;

import com.hp.midnightlurkerbugfix.helper.ProcFixHelper;
import java.util.List;
import net.mcreator.midnightlurker.entity.DiscipleEntity;
import net.mcreator.midnightlurker.entity.OmineyeEntity;
import net.mcreator.midnightlurker.init.MidnightlurkerModEntities;
import net.mcreator.midnightlurker.init.MidnightlurkerModParticleTypes;
import net.mcreator.midnightlurker.network.MidnightlurkerModVariables;
import net.mcreator.midnightlurker.procedures.EyerisDetectionProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 EyerisDetectionProcedure：
 * 1. 仅服务端运行，合并 6 次重复的 200^3 排序玩家扫描为单次最近生存/冒险玩家查询；
 * 2. 为“附近已有 OmineyeEntity”分支补齐创造/旁观者模式过滤；
 * 3. 缩窄扫描类型替代 Entity.class 全实体排序。
 */
@Mixin(value = EyerisDetectionProcedure.class, remap = false)
public abstract class EyerisDetectionProcedureMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void mlbf$optimizedEyerisDetection(LevelAccessor world, double x, double y, double z, CallbackInfo ci) {
        if (!ProcFixHelper.isTpsFixEnabled()) {
            return;
        }
        ci.cancel();
        if (!(world instanceof ServerLevel serverLevel) || serverLevel.getDifficulty() == Difficulty.PEACEFUL) {
            return;
        }
        if (MidnightlurkerModVariables.WorldVariables.get(serverLevel).EyerisCallCooldown > 0.0) {
            return;
        }

        // 先检查 8 格内是否存在非创造/非旁观玩家，无则直接跳过 32 次扫描
        Vec3 center = new Vec3(x, y, z);
        List<Player> closePlayers = serverLevel.getEntitiesOfClass(
                Player.class,
                new AABB(center, center).inflate(8.0),
                p -> p.isAlive() && !p.isCreative() && !p.isSpectator()
        );
        if (closePlayers.isEmpty()) {
            return;
        }

        boolean found = false;
        double sx = 0.0, dx = 0.0, sz = 0.0, dz = 0.0;
        for (int step = 0; step < 8 && !found; step++) {
            if (mlbf$anyPlayerNear(closePlayers, x + sx + 0.5, y + 0.5, z + 0.5)) {
                found = true;
            } else if (!serverLevel.getBlockState(BlockPos.containing(x + sx + 1.0, y, z)).canOcclude()) {
                sx++;
            }
            if (!found && mlbf$anyPlayerNear(closePlayers, x - dx + 0.5, y + 0.5, z + 0.5)) {
                found = true;
            } else if (!serverLevel.getBlockState(BlockPos.containing(x - dx - 1.0, y, z)).canOcclude()) {
                dx++;
            }
            if (!found && mlbf$anyPlayerNear(closePlayers, x + 0.5, y + 0.5, z + sz + 0.5)) {
                found = true;
            } else if (!serverLevel.getBlockState(BlockPos.containing(x, y, z + sz + 1.0)).canOcclude()) {
                sz++;
            }
            if (!found && mlbf$anyPlayerNear(closePlayers, x + 0.5, y + 0.5, z - dz + 0.5)) {
                found = true;
            } else if (!serverLevel.getBlockState(BlockPos.containing(x, y, z - dz - 1.0)).canOcclude()) {
                dz++;
            }
        }

        if (!found) {
            List<DiscipleEntity> disciples = serverLevel.getEntitiesOfClass(
                    DiscipleEntity.class,
                    new AABB(center, center).inflate(10.0),
                    d -> d.isAlive() && d.getEntityData().get(DiscipleEntity.DATA_ScreechTimer) >= 14
            );
            found = !disciples.isEmpty();
        }
        if (!found) {
            return;
        }

        // 单次查找最近合法玩家，避免 6 次重复 200^3 排序扫描
        Player nearest = null;
        double bestDistSq = Double.MAX_VALUE;
        for (Player p : closePlayers) {
            double dSq = p.distanceToSqr(x, y, z);
            if (dSq < bestDistSq) {
                bestDistSq = dSq;
                nearest = p;
            }
        }
        if (nearest == null) {
            return;
        }
        GameType mode = ProcFixHelper.getEntityGameTypeSafe(nearest);
        if (mode == GameType.CREATIVE || mode == GameType.SPECTATOR) {
            return;
        }

        List<OmineyeEntity> nearbyOmineyes = serverLevel.getEntitiesOfClass(
                OmineyeEntity.class,
                new AABB(center, center).inflate(50.0),
                Entity::isAlive
        );

        final boolean spawnOmineye = nearbyOmineyes.isEmpty();
        final boolean[] shouldSpawnNow = new boolean[]{false};
        nearest.getCapability(MidnightlurkerModVariables.PLAYER_VARIABLES).ifPresent(capability -> {
            if (capability.EyerisWarnAmount < 2.0) {
                capability.EyerisWarnAmount += 1.0;
            } else {
                capability.EyerisWarnAmount = 0.0;
                if (spawnOmineye) {
                    shouldSpawnNow[0] = true;
                }
            }
            capability.markSyncDirty();
        });

        if (shouldSpawnNow[0]) {
            Entity spawned = MidnightlurkerModEntities.OMINEYE.get()
                    .spawn(serverLevel, BlockPos.containing(x, y, z), MobSpawnType.MOB_SUMMONED);
            if (spawned instanceof OmineyeEntity omineye) {
                omineye.setDeltaMovement(0.0, 0.0, 0.0);
                omineye.getEntityData().set(OmineyeEntity.DATA_EmergeTimer, 135);
                omineye.getEntityData().set(OmineyeEntity.DATA_EyesSeeTimer, 437);
            }
        }

        ProcFixHelper.playSoundSafe(serverLevel, x + 0.5, y + 0.5, z + 0.5, "midnightlurker:block.eyeris.shriek", SoundSource.NEUTRAL, 3.0F, 0.7F);
        serverLevel.sendParticles((SimpleParticleType) MidnightlurkerModParticleTypes.VOID_SHOCKWAVE.get(), x + 0.5, y + 0.5, z + 0.5, 1, 0.0, 0.0, 0.0, 0.0);

        if (!spawnOmineye) {
            for (OmineyeEntity omineye : nearbyOmineyes) {
                if (omineye.isAggressive()) {
                    continue;
                }
                omineye.getEntityData().set(OmineyeEntity.DATA_TimeSinceSeenPlayer, 0);
                omineye.getEntityData().set(OmineyeEntity.DATA_NearestFlowerCallsTimer, 1);
                omineye.getNavigation().moveTo(x + 0.5, y, z + 0.5, 2.1);
            }
        }

        MidnightlurkerModVariables.WorldVariables worldVars = MidnightlurkerModVariables.WorldVariables.get(serverLevel);
        worldVars.EyerisCallCooldown = 300.0;
        worldVars.markSyncDirty();
    }

    @org.spongepowered.asm.mixin.Unique
    private static boolean mlbf$anyPlayerNear(List<Player> players, double px, double py, double pz) {
        AABB box = new AABB(px - 0.5, py - 0.5, pz - 0.5, px + 0.5, py + 0.5, pz + 0.5);
        for (Player p : players) {
            if (p.getBoundingBox().intersects(box)) {
                return true;
            }
        }
        return false;
    }
}
