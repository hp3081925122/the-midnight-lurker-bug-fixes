package com.hp.midnightlurkerbugfix.mixin.entities;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.helper.EntityFixHelper;
import net.mcreator.midnightlurker.configuration.LurkerConfigConfiguration;
import net.mcreator.midnightlurker.entity.LurklingEntity;
import net.mcreator.midnightlurker.procedures.LurklingNaturalEntitySpawningConditionProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.fml.ModList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 Lurkling 自然刷怪条件：补齐和平检查，将配置、随机与洞穴判定前置以消除 99% 无效实体扫描。
 */
@Mixin(LurklingNaturalEntitySpawningConditionProcedure.class)
public abstract class LurklingNaturalEntitySpawningConditionProcedureMixin {
    @Unique
    private static final ResourceLocation DEEP_DARK = new ResourceLocation("deep_dark");
    @Unique
    private static final TagKey<Biome> ALEXS_CAVES_BIOMES = TagKey.create(Registries.BIOME, new ResourceLocation("alexscaves", "alexs_caves_biomes"));

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void midnightlurkerbugfix$fixLurklingSpawn(
            LevelAccessor world, double x, double y, double z, CallbackInfoReturnable<Boolean> cir
    ) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_SPAWN_CONDITIONS, true)) {
            return;
        }
        if (world == null || EntityFixHelper.isPeaceful(world)) {
            cir.setReturnValue(false);
            return;
        }
        BlockPos pos = BlockPos.containing(x, y, z);
        if (EntityFixHelper.isOverworld(world)) {
            if (!LurkerConfigConfiguration.LURKLINGS_SPAWN_IN_OVERWORLD.get() || world.canSeeSkyFromBelowWater(pos)) {
                cir.setReturnValue(false);
                return;
            }
            if (y >= world.getHeight(Heightmap.Types.OCEAN_FLOOR, Mth.floor(x), Mth.floor(z)) - 25) {
                cir.setReturnValue(false);
                return;
            }
            Holder<Biome> biomeHolder = world.getBiome(pos);
            if (biomeHolder.is(DEEP_DARK)) {
                cir.setReturnValue(false);
                return;
            }
            if (ModList.get().isLoaded("alexscaves") && biomeHolder.is(ALEXS_CAVES_BIOMES)) {
                cir.setReturnValue(false);
                return;
            }
            cir.setReturnValue(EntityFixHelper.countNearbyEntities(world, LurklingEntity.class, x, y, z, 50.0) == 0);
            return;
        }
        if (EntityFixHelper.isTheVoid(world)) {
            if (Math.random() <= 0.99
                    || (x > -135.0 && x < 135.0 && z > -135.0 && z < 135.0)
                    || world.canSeeSkyFromBelowWater(pos)
                    || y >= world.getHeight(Heightmap.Types.OCEAN_FLOOR, Mth.floor(x), Mth.floor(z)) - 15) {
                cir.setReturnValue(false);
                return;
            }
            cir.setReturnValue(EntityFixHelper.countNearbyEntities(world, LurklingEntity.class, x, y, z, 50.0) == 0);
            return;
        }
        cir.setReturnValue(false);
    }
}
