package com.hp.midnightlurkerbugfix.mixin.entities;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.helper.EntityFixHelper;
import net.mcreator.midnightlurker.configuration.LurkerConfigConfiguration;
import net.mcreator.midnightlurker.entity.SurveyorEntity;
import net.mcreator.midnightlurker.procedures.SurveyorNaturalEntitySpawningConditionProcedure;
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
 * 修复 Surveyor 自然刷怪条件：修正 baseTemp * 100 温度公式错误，补齐和平检查，廉价条件前置并限域扫描。
 */
@Mixin(SurveyorNaturalEntitySpawningConditionProcedure.class)
public abstract class SurveyorNaturalEntitySpawningConditionProcedureMixin {
    @Unique
    private static final ResourceLocation DEEP_DARK = new ResourceLocation("deep_dark");
    @Unique
    private static final TagKey<Biome> ALEXS_CAVES_BIOMES = TagKey.create(Registries.BIOME, new ResourceLocation("alexscaves", "alexs_caves_biomes"));

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void midnightlurkerbugfix$fixSurveyorSpawn(
            LevelAccessor world, double x, double y, double z, CallbackInfoReturnable<Boolean> cir
    ) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_SPAWN_CONDITIONS, true)) {
            return;
        }
        if (world == null || EntityFixHelper.isPeaceful(world)) {
            cir.setReturnValue(false);
            return;
        }
        double scanRadius = EntityFixHelper.clampScanRadius(128.0);
        if (EntityFixHelper.isOverworld(world)) {
            if (!LurkerConfigConfiguration.SURVEYORS_SPAWN_IN_OVERWORLD.get() || Math.random() <= 0.8) {
                cir.setReturnValue(false);
                return;
            }
            int ix = Mth.floor(x);
            int iz = Mth.floor(z);
            if (y <= world.getHeight(Heightmap.Types.OCEAN_FLOOR, ix, iz) - 25) {
                cir.setReturnValue(false);
                return;
            }
            Holder<Biome> biomeHolder = world.getBiome(BlockPos.containing(x, y, z));
            if (biomeHolder.is(DEEP_DARK)) {
                cir.setReturnValue(false);
                return;
            }
            if (ModList.get().isLoaded("alexscaves") && biomeHolder.is(ALEXS_CAVES_BIOMES)) {
                cir.setReturnValue(false);
                return;
            }
            float baseTemp = biomeHolder.value().getBaseTemperature();
            if (baseTemp <= 0.5F || baseTemp >= 1.8F) {
                cir.setReturnValue(false);
                return;
            }
            cir.setReturnValue(EntityFixHelper.countNearbyEntities(world, SurveyorEntity.class, x, y, z, scanRadius) == 0);
            return;
        }
        if (EntityFixHelper.isTheVoid(world)) {
            if (Math.random() <= 0.99 || (x > -135.0 && x < 135.0 && z > -135.0 && z < 135.0)) {
                cir.setReturnValue(false);
                return;
            }
            cir.setReturnValue(EntityFixHelper.countNearbyEntities(world, SurveyorEntity.class, x, y, z, scanRadius) == 0);
            return;
        }
        cir.setReturnValue(false);
    }
}
