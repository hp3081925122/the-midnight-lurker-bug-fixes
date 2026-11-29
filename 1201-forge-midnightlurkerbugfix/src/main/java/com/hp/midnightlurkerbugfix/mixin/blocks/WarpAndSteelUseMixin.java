package com.hp.midnightlurkerbugfix.mixin.blocks;

import com.hp.midnightlurkerbugfix.helper.BlockFixHelper;
import net.mcreator.midnightlurker.procedures.WarpAndSteelRightclickedOnBlockProcedure;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * MCR-12 / MCR-35：修复折跃打火石在客户端执行 setBlock 以及未校验目标格可替换/硬度/方块实体导致吞掉基岩与箱子的问题。
 */
@Mixin(value = WarpAndSteelRightclickedOnBlockProcedure.class, remap = false)
public abstract class WarpAndSteelUseMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void mlbf$safeWarpAndSteelUse(
            LevelAccessor world, double x, double y, double z, Entity entity, ItemStack itemstack, CallbackInfo ci) {
        BlockFixHelper.handleWarpAndSteelUse(world, x, y, z, entity, itemstack);
        ci.cancel();
    }
}
