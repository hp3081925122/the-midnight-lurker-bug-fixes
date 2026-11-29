package com.hp.midnightlurkerbugfix.mixin.blocks;

import com.hp.midnightlurkerbugfix.helper.BlockFixHelper;
import net.mcreator.midnightlurker.procedures.VoidOnyxScytheBlockDestroyedWithToolProcedure;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * MCR-54 / MCR-40：修复虚空玛瑙镰刀循环条件内动态重抽随机上限、未成熟无限复制以及硬编码方块物品掉落空栈的问题。
 */
@Mixin(value = VoidOnyxScytheBlockDestroyedWithToolProcedure.class, remap = false)
public abstract class VoidOnyxScytheDropMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void mlbf$safeScytheDrop(
            LevelAccessor world, double x, double y, double z, BlockState blockstate, CallbackInfo ci) {
        BlockFixHelper.handleVoidOnyxScytheDrop(world, x, y, z, blockstate);
        ci.cancel();
    }
}
