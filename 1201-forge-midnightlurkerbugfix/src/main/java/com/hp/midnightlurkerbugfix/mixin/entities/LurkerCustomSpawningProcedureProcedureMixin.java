package com.hp.midnightlurkerbugfix.mixin.entities;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.helper.EntityFixHelper;
import net.mcreator.midnightlurker.entity.MiddayWatcherEntity;
import net.mcreator.midnightlurker.entity.MidnightLurkerEntity;
import net.mcreator.midnightlurker.init.MidnightlurkerModEntities;
import net.mcreator.midnightlurker.network.MidnightlurkerModVariables;
import net.mcreator.midnightlurker.procedures.LurkerCustomSpawningProcedureProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.fml.ModList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 LurkerCustomSpawningProcedureProcedure：
 * 1. 修复 L135-188 向下找洞穴空位时误查地表高度图导致潜伏者埋墙窒息的 Bug；
 * 2. 修复虚空维度先用未赋值 (0,0) 验地形再随机偏移的 Bug；
 * 3. 补齐和平模式检查、已加载区块检查与同类密度上限。
 */
@Mixin(LurkerCustomSpawningProcedureProcedure.class)
public abstract class LurkerCustomSpawningProcedureProcedureMixin {
    @Unique
    private static final ResourceLocation DEEP_DARK = new ResourceLocation("deep_dark");
    @Unique
    private static final TagKey<Biome> ALEXS_CAVES_BIOMES = TagKey.create(Registries.BIOME, new ResourceLocation("alexscaves", "alexs_caves_biomes"));

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void midnightlurkerbugfix$fixCustomSpawning(
            LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci
    ) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_SPAWN_CONDITIONS, true)) {
            return;
        }
        ci.cancel();
        if (!(world instanceof ServerLevel serverLevel) || entity == null || EntityFixHelper.isPeaceful(serverLevel)) {
            return;
        }
        double scanRadius = EntityFixHelper.clampScanRadius(96.0);
        if (EntityFixHelper.countNearbyEntities(serverLevel, MidnightLurkerEntity.class, x, y, z, scanRadius)
                >= EntityFixHelper.getMaxNearbySummoned()) {
            return;
        }
        RandomSource rand = serverLevel.getRandom();
        BlockPos origin = BlockPos.containing(x, y, z);

        if (EntityFixHelper.isOverworld(serverLevel)) {
            Holder<Biome> biomeHolder = serverLevel.getBiome(origin);
            if (biomeHolder.is(DEEP_DARK)) {
                return;
            }
            if (ModList.get().isLoaded("alexscaves") && biomeHolder.is(ALEXS_CAVES_BIOMES)) {
                return;
            }
            ServerLevel overworld = serverLevel.getServer().getLevel(Level.OVERWORLD);
            if (overworld == null) {
                return;
            }
            boolean mwSpotted = entity.getCapability(MidnightlurkerModVariables.PLAYER_VARIABLES)
                    .map(vars -> vars.MWSpotted)
                    .orElse(false);
            int oceanFloorY = overworld.getHeight(Heightmap.Types.OCEAN_FLOOR, Mth.floor(x), Mth.floor(z));
            if (Math.random() > 0.93 && !mwSpotted) {
                if (y >= oceanFloorY - 30 && overworld.isDay()
                        && EntityFixHelper.countNearbyEntities(overworld, MiddayWatcherEntity.class, x, y, z, scanRadius) == 0) {
                    int sx = Mth.floor(x) + Mth.nextInt(rand, -80, 80);
                    int sz = Mth.floor(z) + Mth.nextInt(rand, -80, 80);
                    if (overworld.hasChunkAt(new BlockPos(sx, Mth.floor(y), sz))) {
                        int sy = overworld.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, sx, sz);
                        Entity spawned = MidnightlurkerModEntities.MIDDAY_WATCHER.get().spawn(overworld, new BlockPos(sx, sy, sz), MobSpawnType.MOB_SUMMONED);
                        if (spawned != null) {
                            spawned.setDeltaMovement(0.0, 0.0, 0.0);
                        }
                    }
                }
                return;
            }
            int moonPhase = overworld.dimensionType().moonPhase(overworld.dayTime());
            boolean moonOk = moonPhase == 0
                    || (moonPhase == 1 && Math.random() > 0.1)
                    || (moonPhase == 2 && Math.random() > 0.2)
                    || (moonPhase == 3 && Math.random() > 0.4)
                    || (moonPhase == 4 && Math.random() > 0.7)
                    || (moonPhase == 5 && Math.random() > 0.4)
                    || (moonPhase == 6 && Math.random() > 0.2)
                    || (moonPhase == 7 && Math.random() > 0.1);
            if (!moonOk) {
                return;
            }
            if (y < oceanFloorY - 30) {
                if (Math.random() > 0.5) {
                    int sx = Mth.floor(x) + Mth.nextInt(rand, -45, 45);
                    int sz = Mth.floor(z) + Mth.nextInt(rand, -45, 45);
                    if (!overworld.hasChunkAt(new BlockPos(sx, Mth.floor(y), sz))) {
                        return;
                    }
                    int startY = Mth.floor(y) - 8;
                    for (int i = 0; i < 16; i++) {
                        int sy = startY + i;
                        if (midnightlurkerbugfix$isValidThreeTallSpot(overworld, sx, sy, sz, false)) {
                            midnightlurkerbugfix$spawnLurker(overworld, sx, sy, sz);
                            return;
                        }
                    }
                }
            } else if (!overworld.isDay()) {
                int sx = Mth.floor(x) + Mth.nextInt(rand, -80, 80);
                int sz = Mth.floor(z) + Mth.nextInt(rand, -80, 80);
                if (!overworld.hasChunkAt(new BlockPos(sx, Mth.floor(y), sz))) {
                    return;
                }
                int topY = overworld.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, sx, sz);
                BlockState belowTop = overworld.getBlockState(new BlockPos(sx, topY - 1, sz));
                if (!belowTop.canOcclude() && !(belowTop.getBlock() instanceof LiquidBlock)) {
                    // 修复核心：按实际递减的 sy 校验脚下与头顶 3 格空间，避免误查地表高度图导致埋墙窒息
                    for (int i = 0; i < 26; i++) {
                        int sy = topY - i;
                        if (midnightlurkerbugfix$isValidThreeTallSpot(overworld, sx, sy, sz, true)) {
                            midnightlurkerbugfix$spawnLurker(overworld, sx, sy, sz);
                            return;
                        }
                    }
                } else if (midnightlurkerbugfix$isValidThreeTallSpot(overworld, sx, topY, sz, true)) {
                    midnightlurkerbugfix$spawnLurker(overworld, sx, topY, sz);
                }
            }
        } else if (EntityFixHelper.isNether(serverLevel)) {
            int sx = Mth.floor(x) + Mth.nextInt(rand, -45, 45);
            int sz = Mth.floor(z) + Mth.nextInt(rand, -45, 45);
            if (!serverLevel.hasChunkAt(new BlockPos(sx, Mth.floor(y), sz))) {
                return;
            }
            int startY = Mth.floor(y) - 16;
            for (int i = 0; i < 32; i++) {
                int sy = startY + i;
                if (midnightlurkerbugfix$isValidThreeTallSpot(serverLevel, sx, sy, sz, false)) {
                    midnightlurkerbugfix$spawnLurker(serverLevel, sx, sy, sz);
                    return;
                }
            }
        } else if (EntityFixHelper.isTheVoid(serverLevel)) {
            // 先随机偏移坐标并校验区块已加载，再检查目标点地形
            int sx = Mth.floor(x) + Mth.nextInt(rand, -80, 80);
            int sz = Mth.floor(z) + Mth.nextInt(rand, -80, 80);
            if (!serverLevel.hasChunkAt(new BlockPos(sx, Mth.floor(y), sz))) {
                return;
            }
            int sy = serverLevel.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, sx, sz);
            if (midnightlurkerbugfix$isValidThreeTallSpot(serverLevel, sx, sy, sz, false)) {
                midnightlurkerbugfix$spawnLurker(serverLevel, sx, sy, sz);
            }
        }
    }

    @Unique
    private static boolean midnightlurkerbugfix$isValidThreeTallSpot(ServerLevel level, int sx, int sy, int sz, boolean allowLiquidFloor) {
        BlockPos belowPos = new BlockPos(sx, sy - 1, sz);
        BlockState below = level.getBlockState(belowPos);
        boolean floorOk = below.canOcclude() || (allowLiquidFloor && below.getBlock() instanceof LiquidBlock);
        if (!floorOk) {
            return false;
        }
        for (int dy = 0; dy <= 2; dy++) {
            BlockPos p = new BlockPos(sx, sy + dy, sz);
            BlockState s = level.getBlockState(p);
            if (s.canOcclude() || s.isFaceSturdy(level, p, Direction.UP)) {
                return false;
            }
        }
        return true;
    }

    @Unique
    private static void midnightlurkerbugfix$spawnLurker(ServerLevel level, int sx, int sy, int sz) {
        Entity spawned = MidnightlurkerModEntities.MIDNIGHT_LURKER.get().spawn(level, new BlockPos(sx, sy, sz), MobSpawnType.MOB_SUMMONED);
        if (spawned != null) {
            spawned.setDeltaMovement(0.0, 0.0, 0.0);
        }
    }
}
