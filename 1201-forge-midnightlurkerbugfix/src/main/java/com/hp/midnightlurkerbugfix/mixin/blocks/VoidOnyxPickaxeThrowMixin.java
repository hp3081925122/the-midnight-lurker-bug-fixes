package com.hp.midnightlurkerbugfix.mixin.blocks;

import com.hp.midnightlurkerbugfix.helper.BlockFixHelper;
import net.mcreator.midnightlurker.procedures.VoidOnyxPickaxeRightclickedProcedure;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * MCR-23 / MCR-35：修复虚空玛瑙镐右键投掷双端清空手持及短时间连扔两把覆写单槽状态吞没第一把镐的问题。
 */
@Mixin(value = VoidOnyxPickaxeRightclickedProcedure.class, remap = false)
public abstract class VoidOnyxPickaxeThrowMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void mlbf$safePickaxeThrow(
            LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
        BlockFixHelper.handleVoidOnyxPickaxeThrow(world, x, y, z, entity);
        ci.cancel();
    }
}
