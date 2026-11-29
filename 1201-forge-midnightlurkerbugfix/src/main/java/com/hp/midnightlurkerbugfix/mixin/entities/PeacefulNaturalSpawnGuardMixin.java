package com.hp.midnightlurkerbugfix.mixin.entities;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.helper.EntityFixHelper;
import net.mcreator.midnightlurker.procedures.MidnightLurkerShapeshifterNaturalEntitySpawningConditionProcedure;
import net.mcreator.midnightlurker.procedures.ObfuscatedNaturalEntitySpawningConditionProcedure;
import net.mcreator.midnightlurker.procedures.ShapeShifterCowNaturalEntitySpawningConditionProcedure;
import net.mcreator.midnightlurker.procedures.ShapeshifterChickenNaturalEntitySpawningConditionProcedure;
import net.mcreator.midnightlurker.procedures.ShapeshifterPigNaturalEntitySpawningConditionProcedure;
import net.mcreator.midnightlurker.procedures.ShapeshifterSheepNaturalEntitySpawningConditionProcedure;
import net.mcreator.midnightlurker.procedures.SpookyambienceentityNaturalEntitySpawningConditionProcedure;
import net.mcreator.midnightlurker.procedures.StalkerNaturalEntitySpawningConditionProcedure;
import net.mcreator.midnightlurker.procedures.VoidEyeNaturalEntitySpawningConditionProcedure;
import net.mcreator.midnightlurker.procedures.VoidGatewayNaturalEntitySpawningConditionProcedure;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 为其余全部自然刷怪条件补齐和平模式拦截，防止 CREATURE/AMBIENT 伪装怪与敌对实体穿透和平模式刷新。
 */
@Mixin({
        MidnightLurkerShapeshifterNaturalEntitySpawningConditionProcedure.class,
        ShapeShifterCowNaturalEntitySpawningConditionProcedure.class,
        ShapeshifterChickenNaturalEntitySpawningConditionProcedure.class,
        ShapeshifterPigNaturalEntitySpawningConditionProcedure.class,
        ShapeshifterSheepNaturalEntitySpawningConditionProcedure.class,
        VoidGatewayNaturalEntitySpawningConditionProcedure.class,
        SpookyambienceentityNaturalEntitySpawningConditionProcedure.class,
        VoidEyeNaturalEntitySpawningConditionProcedure.class,
        ObfuscatedNaturalEntitySpawningConditionProcedure.class,
        StalkerNaturalEntitySpawningConditionProcedure.class
})
public abstract class PeacefulNaturalSpawnGuardMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void midnightlurkerbugfix$blockPeacefulSpawn(
            LevelAccessor world, double x, double y, double z, CallbackInfoReturnable<Boolean> cir
    ) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_SPAWN_CONDITIONS, true)) {
            return;
        }
        if (world == null || EntityFixHelper.isPeaceful(world)) {
            cir.setReturnValue(false);
        }
    }
}
