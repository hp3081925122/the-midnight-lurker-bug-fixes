package com.hp.midnightlurkerbugfix.mixin.blocks;

import com.hp.midnightlurkerbugfix.helper.BlockFixHelper;
import net.mcreator.midnightlurker.procedures.ShatteredGlassPaneUpdateTickProcedure;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 ShatteredGlassPaneUpdateTickProcedure 未用 ResourceLocation.tryParse 且对 ForgeRegistries.BLOCKS.getValue 缺判空导致的区块 tick 崩溃。
 */
@Mixin(value = ShatteredGlassPaneUpdateTickProcedure.class, remap = false)
public abstract class ShatteredGlassPaneRestoreMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void mlbf$safeRestoreGlassPane(LevelAccessor world, double x, double y, double z, CallbackInfo ci) {
        BlockFixHelper.restoreBlockFromNbt(world, x, y, z, true, false);
        ci.cancel();
    }
}
