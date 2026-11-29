package com.hp.midnightlurkerbugfix.mixin.entities;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.helper.EntityFixHelper;
import net.mcreator.midnightlurker.entity.InvisibleAnimalKillerEntity;
import net.mcreator.midnightlurker.entity.InvisibleCaveSoundsEntity;
import net.mcreator.midnightlurker.entity.InvisibleFootstepsEntity;
import net.mcreator.midnightlurker.entity.InvisibleLurkerFootstepsEntity;
import net.mcreator.midnightlurker.entity.InvisibleMobSoundsEntity;
import net.mcreator.midnightlurker.entity.InvisibleShadowEntity;
import net.mcreator.midnightlurker.entity.InvisibleStaticEntity;
import net.mcreator.midnightlurker.init.MidnightlurkerModEntities;
import net.mcreator.midnightlurker.procedures.InvisibleEntitiesCustomSpawningProcedureProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 InvisibleEntitiesCustomSpawningProcedureProcedure：
 * 1. 修复 the_void 分支先用未赋值 (0,0) 校验地形再随机坐标的 Bug；
 * 2. 修复 y == 60 漏判死区、补齐和平模式拦截、已加载区块检查与同类密度上限。
 */
@Mixin(InvisibleEntitiesCustomSpawningProcedureProcedure.class)
public abstract class InvisibleEntitiesCustomSpawningProcedureProcedureMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void midnightlurkerbugfix$fixInvisibleSpawning(
            LevelAccessor world, double x, double y, double z, CallbackInfo ci
    ) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_SPAWN_CONDITIONS, true)) {
            return;
        }
        ci.cancel();
        if (!(world instanceof ServerLevel serverLevel) || EntityFixHelper.isPeaceful(serverLevel)) {
            return;
        }
        int totalNearby = EntityFixHelper.countNearbyEntities(serverLevel, InvisibleFootstepsEntity.class, x, y, z, 64.0)
                + EntityFixHelper.countNearbyEntities(serverLevel, InvisibleLurkerFootstepsEntity.class, x, y, z, 64.0)
                + EntityFixHelper.countNearbyEntities(serverLevel, InvisibleShadowEntity.class, x, y, z, 64.0)
                + EntityFixHelper.countNearbyEntities(serverLevel, InvisibleStaticEntity.class, x, y, z, 64.0)
                + EntityFixHelper.countNearbyEntities(serverLevel, InvisibleAnimalKillerEntity.class, x, y, z, 64.0)
                + EntityFixHelper.countNearbyEntities(serverLevel, InvisibleMobSoundsEntity.class, x, y, z, 64.0)
                + EntityFixHelper.countNearbyEntities(serverLevel, InvisibleCaveSoundsEntity.class, x, y, z, 64.0);
        if (totalNearby >= EntityFixHelper.getMaxNearbySummoned()) {
            return;
        }

        RandomSource rand = serverLevel.getRandom();
        int roll = Mth.nextInt(rand, 0, 6);
        int sx = Mth.floor(x) + Mth.nextInt(rand, -32, 32);
        int sz = Mth.floor(z) + Mth.nextInt(rand, -32, 32);
        if (!serverLevel.hasChunkAt(new BlockPos(sx, Mth.floor(y), sz))) {
            return;
        }

        if (EntityFixHelper.isOverworld(serverLevel)) {
            if (y > 60.0) {
                int sy = serverLevel.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, sx, sz);
                midnightlurkerbugfix$spawnInvisibleByRoll(serverLevel, roll, sx, sy, sz);
            } else {
                int startY = Mth.floor(y) - 8;
                for (int i = 0; i < 16; i++) {
                    int sy = startY + i;
                    if (midnightlurkerbugfix$isValidSingleSpot(serverLevel, sx, sy, sz)) {
                        midnightlurkerbugfix$spawnInvisibleByRoll(serverLevel, roll, sx, sy, sz);
                        return;
                    }
                }
            }
        } else if (EntityFixHelper.isNether(serverLevel)) {
            int startY = Mth.floor(y) - 16;
            for (int i = 0; i < 32; i++) {
                int sy = startY + i;
                if (midnightlurkerbugfix$isValidSingleSpot(serverLevel, sx, sy, sz)) {
                    midnightlurkerbugfix$spawnInvisibleByRoll(serverLevel, roll, sx, sy, sz);
                    return;
                }
            }
        } else if (EntityFixHelper.isTheVoid(serverLevel)) {
            int sy = serverLevel.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, sx, sz);
            if (midnightlurkerbugfix$isValidSingleSpot(serverLevel, sx, sy, sz)) {
                midnightlurkerbugfix$spawnInvisibleByRoll(serverLevel, roll, sx, sy, sz);
            }
        }
    }

    @Unique
    private static boolean midnightlurkerbugfix$isValidSingleSpot(ServerLevel level, int sx, int sy, int sz) {
        BlockPos feet = new BlockPos(sx, sy, sz);
        BlockState below = level.getBlockState(feet.below());
        BlockState at = level.getBlockState(feet);
        return below.canOcclude() && !at.canOcclude() && !at.isFaceSturdy(level, feet, Direction.UP);
    }

    @Unique
    private static void midnightlurkerbugfix$spawnInvisibleByRoll(ServerLevel level, int roll, int sx, int sy, int sz) {
        EntityType<?> type = switch (roll) {
            case 0 -> MidnightlurkerModEntities.INVISIBLE_FOOTSTEPS.get();
            case 1 -> MidnightlurkerModEntities.INVISIBLE_LURKER_FOOTSTEPS.get();
            case 2 -> MidnightlurkerModEntities.INVISIBLE_SHADOW.get();
            case 3 -> MidnightlurkerModEntities.INVISIBLE_STATIC.get();
            case 4 -> MidnightlurkerModEntities.INVISIBLE_ANIMAL_KILLER.get();
            case 5 -> MidnightlurkerModEntities.INVISIBLE_MOB_SOUNDS.get();
            case 6 -> Math.random() > 0.5 ? MidnightlurkerModEntities.INVISIBLE_CAVE_SOUNDS.get() : null;
            default -> null;
        };
        if (type != null) {
            Entity spawned = type.spawn(level, new BlockPos(sx, sy, sz), MobSpawnType.MOB_SUMMONED);
            if (spawned != null) {
                spawned.setDeltaMovement(0.0, 0.0, 0.0);
            }
        }
    }
}
