package com.hp.midnightlurkerbugfix.mixin.blocks;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import net.mcreator.midnightlurker.block.HowlingWillowLeavesBlock;
import net.mcreator.midnightlurker.block.UmbralOakLeavesBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * MCR-09：修复 2 种主树叶方块全透光缺陷，恢复原版树叶的树荫光照衰减（propagatesSkylightDown=false, getLightBlock=1）。
 */
@Mixin({
        UmbralOakLeavesBlock.class,
        HowlingWillowLeavesBlock.class
})
public abstract class LeavesLightingMixin {
    @Inject(method = "propagatesSkylightDown", at = @At("HEAD"), cancellable = true)
    private void mlbf$disableSkylightPropagation(BlockState state, BlockGetter reader, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_BLOCKS_MINING_AND_MAP_COLORS, true)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "getLightBlock", at = @At("HEAD"), cancellable = true)
    private void mlbf$restoreLeafLightBlock(BlockState state, BlockGetter worldIn, BlockPos pos, CallbackInfoReturnable<Integer> cir) {
        if (MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_BLOCKS_MINING_AND_MAP_COLORS, true)) {
            cir.setReturnValue(1);
        }
    }
}
