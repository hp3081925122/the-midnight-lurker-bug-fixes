package com.hp.midnightlurkerbugfix.mixin.entities;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.helper.EntityFixHelper;
import net.mcreator.midnightlurker.configuration.LurkerConfigConfiguration;
import net.mcreator.midnightlurker.entity.InvisibleAnimalKillerEntity;
import net.mcreator.midnightlurker.entity.InvisibleCaveSoundsEntity;
import net.mcreator.midnightlurker.entity.InvisibleFootstepsEntity;
import net.mcreator.midnightlurker.entity.InvisibleLurkerFootstepsEntity;
import net.mcreator.midnightlurker.entity.InvisibleShadowEntity;
import net.mcreator.midnightlurker.entity.InvisibleStaticEntity;
import net.mcreator.midnightlurker.entity.MidnightLurkerEntity;
import net.mcreator.midnightlurker.network.MidnightlurkerModVariables;
import net.mcreator.midnightlurker.procedures.InvisibleEntitiesCustomSpawningProcedureProcedure;
import net.mcreator.midnightlurker.procedures.LurkerCustomSpawningProcedureProcedure;
import net.mcreator.midnightlurker.procedures.LurkerCustomSpawningSystemProcedure;
import net.mcreator.midnightlurker.procedures.PhantomCustomSpawningProcedureProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 LurkerCustomSpawningSystemProcedure：
 * 1. 修复 L2777-3055 六种隐形实体排重全部写反成 !isEmpty() 的死分支 Bug；
 * 2. 补齐和平模式拦截、限域密度上限并消除 174 处 700 格实体扫描与无用 File/JsonObject 分配。
 */
@Mixin(LurkerCustomSpawningSystemProcedure.class)
public abstract class LurkerCustomSpawningSystemProcedureMixin {
    @Unique
    private static final ResourceLocation MUSHROOM_FIELDS = new ResourceLocation("mushroom_fields");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void midnightlurkerbugfix$fixCustomSpawningSystem(
            LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci
    ) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_SPAWN_CONDITIONS, true)) {
            return;
        }
        ci.cancel();
        if (world == null || entity == null || world.isClientSide() || EntityFixHelper.isPeaceful(world)) {
            return;
        }
        MidnightlurkerModVariables.MapVariables mapVars = MidnightlurkerModVariables.MapVariables.get(world);
        if (mapVars.MidnightLurkerDefeated || !mapVars.HasOneDayPassed) {
            return;
        }
        double timer = mapVars.LurkerCustomSpawningTimer;
        int stage = (int) Math.round(entity.getCapability(MidnightlurkerModVariables.PLAYER_VARIABLES)
                .map(vars -> vars.InsanityStage)
                .orElse(0.0));
        double scanRadius = EntityFixHelper.clampScanRadius(128.0);
        boolean isOverworld = EntityFixHelper.isOverworld(world);
        boolean isNether = EntityFixHelper.isNether(world);
        boolean isVoid = EntityFixHelper.isTheVoid(world);

        // 窗口 1：潜伏者自定义生成
        if (midnightlurkerbugfix$inRange(timer, 1099.0, 1102.0)
                || midnightlurkerbugfix$inRange(timer, 2399.0, 2402.0)
                || midnightlurkerbugfix$inRange(timer, 4399.0, 4402.0)
                || midnightlurkerbugfix$inRange(timer, 6699.0, 6702.0)) {
            double stageChance = midnightlurkerbugfix$lurkerStageThreshold(stage);
            if (stageChance >= 0.0 && (stageChance == 0.0 || Math.random() >= stageChance)) {
                if (isOverworld) {
                    if (!world.getBiome(BlockPos.containing(x, y, z)).is(MUSHROOM_FIELDS)) {
                        boolean caveAllowed = LurkerConfigConfiguration.CAVE_SPAWNING.get();
                        boolean heightOk = caveAllowed || (stage == 6
                                ? y > 60.0
                                : y > world.getHeight(Heightmap.Types.OCEAN_FLOOR, Mth.floor(x), Mth.floor(z)) - 30);
                        if (heightOk && midnightlurkerbugfix$passOverworldRate(LurkerConfigConfiguration.LURKER_SPAWN_RATE.get())) {
                            int nearby = EntityFixHelper.countNearbyEntities(world, MidnightLurkerEntity.class, x, y, z, scanRadius);
                            boolean allow = LurkerConfigConfiguration.MULTI_SPAWNING.get()
                                    ? nearby < EntityFixHelper.getMaxNearbySummoned()
                                    : nearby == 0;
                            if (allow) {
                                LurkerCustomSpawningProcedureProcedure.execute(world, x, y, z, entity);
                            }
                        }
                    }
                } else if (isNether) {
                    if (midnightlurkerbugfix$passNetherRate(LurkerConfigConfiguration.NETHER_LURKER_SPAWN_RATE.get())
                            && EntityFixHelper.countNearbyEntities(world, MidnightLurkerEntity.class, x, y, z, scanRadius) == 0) {
                        LurkerCustomSpawningProcedureProcedure.execute(world, x, y, z, entity);
                    }
                }
            }
        }

        // 窗口 2：幻影自定义生成
        if ((midnightlurkerbugfix$inRange(timer, 1399.0, 1402.0)
                || midnightlurkerbugfix$inRange(timer, 3399.0, 3402.0)
                || midnightlurkerbugfix$inRange(timer, 5599.0, 5602.0)
                || midnightlurkerbugfix$inRange(timer, 6999.0, 7002.0))
                && midnightlurkerbugfix$passPhantomRate(LurkerConfigConfiguration.PHANTOM_LURKER_SPAWN_RATE.get())) {
            if (isOverworld) {
                double th = midnightlurkerbugfix$highStageThreshold(stage);
                if (th >= 0.0 && Math.random() >= th) {
                    PhantomCustomSpawningProcedureProcedure.execute(world, x, y, z);
                }
            } else if ((isNether || isVoid) && stage >= 3 && stage <= 6) {
                double th = stage == 3 ? 0.99 : stage == 4 ? 0.98 : stage == 5 ? 0.96 : 0.9;
                if (Math.random() >= th) {
                    PhantomCustomSpawningProcedureProcedure.execute(world, x, y, z);
                }
            }
        }

        // 窗口 3：隐形氛围实体自定义生成（修正原版 6 重 !isEmpty() 排重反转 Bug）
        if (midnightlurkerbugfix$inRange(timer, 1799.0, 1802.0)
                || midnightlurkerbugfix$inRange(timer, 5399.0, 5402.0)) {
            if (stage >= 3 && stage <= 6) {
                boolean chancePassed = false;
                if (isOverworld) {
                    double th = midnightlurkerbugfix$highStageThreshold(stage);
                    chancePassed = th >= 0.0 && Math.random() >= th;
                } else if (isNether || isVoid) {
                    double th = stage == 3 ? 0.99 : stage == 4 ? 0.98 : stage == 5 ? 0.96 : 0.9;
                    chancePassed = Math.random() >= th;
                }
                if (chancePassed && midnightlurkerbugfix$noNearbyInvisibleEvents(world, x, y, z, scanRadius)) {
                    InvisibleEntitiesCustomSpawningProcedureProcedure.execute(world, x, y, z);
                }
            }
        }
    }

    @Unique
    private static boolean midnightlurkerbugfix$inRange(double value, double min, double max) {
        return value >= min && value <= max;
    }

    @Unique
    private static double midnightlurkerbugfix$lurkerStageThreshold(int stage) {
        return switch (stage) {
            case 0 -> 0.6;
            case 1 -> 0.5;
            case 2 -> 0.45;
            case 3 -> 0.4;
            case 4 -> 0.3;
            case 5 -> 0.2;
            case 6 -> 0.0;
            default -> -1.0;
        };
    }

    @Unique
    private static double midnightlurkerbugfix$highStageThreshold(int stage) {
        return switch (stage) {
            case 3 -> 0.9;
            case 4 -> 0.85;
            case 5 -> 0.8;
            case 6 -> 0.7;
            default -> -1.0;
        };
    }

    @Unique
    private static boolean midnightlurkerbugfix$passOverworldRate(double rate) {
        if (rate == 5.0) {
            return true;
        }
        double threshold = rate == 0.5 ? 0.98 : rate == 1.0 ? 0.9 : rate == 2.0 ? 0.8 : rate == 3.0 ? 0.6 : rate == 4.0 ? 0.4 : 2.0;
        return threshold <= 1.0 && Math.random() >= threshold;
    }

    @Unique
    private static boolean midnightlurkerbugfix$passNetherRate(double rate) {
        if (rate == 5.0) {
            return true;
        }
        double threshold = rate == 0.5 ? 0.99 : rate == 1.0 ? 0.97 : rate == 2.0 ? 0.91 : rate == 3.0 ? 0.87 : rate == 4.0 ? 0.82 : 2.0;
        return threshold <= 1.0 && Math.random() >= threshold;
    }

    @Unique
    private static boolean midnightlurkerbugfix$passPhantomRate(double rate) {
        if (rate == 5.0) {
            return true;
        }
        double threshold = rate == 0.5 ? 0.7 : rate == 1.0 ? 0.5 : rate == 2.0 ? 0.4 : rate == 3.0 ? 0.3 : rate == 4.0 ? 0.2 : 2.0;
        return threshold <= 1.0 && Math.random() > threshold;
    }

    @Unique
    private static boolean midnightlurkerbugfix$noNearbyInvisibleEvents(LevelAccessor world, double x, double y, double z, double radius) {
        return EntityFixHelper.countNearbyEntities(world, InvisibleAnimalKillerEntity.class, x, y, z, radius) == 0
                && EntityFixHelper.countNearbyEntities(world, InvisibleCaveSoundsEntity.class, x, y, z, radius) == 0
                && EntityFixHelper.countNearbyEntities(world, InvisibleFootstepsEntity.class, x, y, z, radius) == 0
                && EntityFixHelper.countNearbyEntities(world, InvisibleLurkerFootstepsEntity.class, x, y, z, radius) == 0
                && EntityFixHelper.countNearbyEntities(world, InvisibleShadowEntity.class, x, y, z, radius) == 0
                && EntityFixHelper.countNearbyEntities(world, InvisibleStaticEntity.class, x, y, z, radius) == 0;
    }
}
