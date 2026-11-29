package com.hp.midnightlurkerbugfix.mixin.entities;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.helper.EntityFixHelper;
import net.mcreator.midnightlurker.configuration.LurkerConfigConfiguration;
import net.mcreator.midnightlurker.entity.MidnightPhantomHeadEntity;
import net.mcreator.midnightlurker.entity.MidnightPhantomLurkerEntity;
import net.mcreator.midnightlurker.init.MidnightlurkerModEntities;
import net.mcreator.midnightlurker.procedures.PhantomCustomSpawningProcedureProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 PhantomCustomSpawningProcedureProcedure：
 * 1. 修复 the_void 分支先查未赋值 (0,0) 再随机偏移刷怪的 Bug；
 * 2. 修复 y == 60 死区、补齐和平模式拦截、已加载区块检查与附近幻影数量上限。
 */
@Mixin(PhantomCustomSpawningProcedureProcedure.class)
public abstract class PhantomCustomSpawningProcedureProcedureMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void midnightlurkerbugfix$fixPhantomSpawning(
            LevelAccessor world, double x, double y, double z, CallbackInfo ci
    ) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_SPAWN_CONDITIONS, true)) {
            return;
        }
        ci.cancel();
        if (!(world instanceof ServerLevel serverLevel) || EntityFixHelper.isPeaceful(serverLevel)) {
            return;
        }
        int nearby = EntityFixHelper.countNearbyEntities(serverLevel, MidnightPhantomHeadEntity.class, x, y, z, 64.0)
                + EntityFixHelper.countNearbyEntities(serverLevel, MidnightPhantomLurkerEntity.class, x, y, z, 64.0);
        if (nearby >= EntityFixHelper.getMaxNearbySummoned()) {
            return;
        }

        RandomSource rand = serverLevel.getRandom();
        int sx = Mth.floor(x) + Mth.nextInt(rand, -32, 32);
        int sz = Mth.floor(z) + Mth.nextInt(rand, -32, 32);
        if (!serverLevel.hasChunkAt(new BlockPos(sx, Mth.floor(y), sz))) {
            return;
        }

        if (EntityFixHelper.isOverworld(serverLevel)) {
            if (y > 60.0) {
                int sy = serverLevel.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, sx, sz);
                midnightlurkerbugfix$spawnPhantom(serverLevel, sx, sy, sz);
            } else {
                int startY = Mth.floor(y) - 8;
                for (int i = 0; i < 16; i++) {
                    int sy = startY + i;
                    if (midnightlurkerbugfix$isValidAirColumn(serverLevel, sx, sy, sz)) {
                        midnightlurkerbugfix$spawnPhantom(serverLevel, sx, sy, sz);
                        return;
                    }
                }
            }
        } else if (EntityFixHelper.isNether(serverLevel)) {
            int startY = Mth.floor(y) - 16;
            for (int i = 0; i < 32; i++) {
                int sy = startY + i;
                if (midnightlurkerbugfix$isValidAirColumn(serverLevel, sx, sy, sz)) {
                    midnightlurkerbugfix$spawnPhantom(serverLevel, sx, sy, sz);
                    return;
                }
            }
        } else if (EntityFixHelper.isTheVoid(serverLevel)) {
            int sy = serverLevel.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, sx, sz);
            if (midnightlurkerbugfix$isValidAirColumn(serverLevel, sx, sy, sz)) {
                midnightlurkerbugfix$spawnPhantom(serverLevel, sx, sy, sz);
            }
        }
    }

    @Unique
    private static boolean midnightlurkerbugfix$isValidAirColumn(ServerLevel level, int sx, int sy, int sz) {
        return level.getBlockState(new BlockPos(sx, sy - 1, sz)).canOcclude()
                && level.isEmptyBlock(new BlockPos(sx, sy, sz))
                && level.isEmptyBlock(new BlockPos(sx, sy + 1, sz))
                && level.isEmptyBlock(new BlockPos(sx, sy + 2, sz));
    }

    @Unique
    private static void midnightlurkerbugfix$spawnPhantom(ServerLevel level, int sx, int sy, int sz) {
        double headRate = LurkerConfigConfiguration.PHANTOM_HEAD_SPAWN_RATE.get();
        boolean spawnHead = (headRate == 0.5 && Math.random() > 0.99)
                || (headRate == 1.0 && Math.random() > 0.98)
                || (headRate == 2.0 && Math.random() > 0.97)
                || (headRate == 3.0 && Math.random() > 0.96)
                || (headRate == 4.0 && Math.random() > 0.95)
                || (headRate == 5.0 && Math.random() > 0.94);
        Entity spawned = spawnHead
                ? MidnightlurkerModEntities.MIDNIGHT_PHANTOM_HEAD.get().spawn(level, new BlockPos(sx, sy + 2, sz), MobSpawnType.MOB_SUMMONED)
                : MidnightlurkerModEntities.MIDNIGHT_PHANTOM_LURKER.get().spawn(level, new BlockPos(sx, sy, sz), MobSpawnType.MOB_SUMMONED);
        if (spawned != null) {
            spawned.setDeltaMovement(0.0, 0.0, 0.0);
        }
    }
}
