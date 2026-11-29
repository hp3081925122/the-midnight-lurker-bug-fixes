package com.hp.midnightlurkerbugfix.mixin.blocks;

import net.mcreator.midnightlurker.block.BeholderBlock;
import net.mcreator.midnightlurker.block.EchoingBeholderBlock;
import net.mcreator.midnightlurker.procedures.BeholderEmittedRedstonePowerProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * MCR-12：消除 BeholderBlock 与 EchoingBeholderBlock 在 getSignal 中无用的 (Level) blockAccess 裸强转，
 * 防止在机械动力/投影等假 BlockGetter 环境下抛出 ClassCastException。
 */
@Mixin({
        BeholderBlock.class,
        EchoingBeholderBlock.class
})
public abstract class BeholderSignalMixin {
    @Inject(method = "getSignal", at = @At("HEAD"), cancellable = true)
    private void mlbf$safeGetSignal(
            BlockState blockstate, BlockGetter blockAccess, BlockPos pos, Direction direction,
            CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue((int) BeholderEmittedRedstonePowerProcedure.execute(blockstate));
    }
}
