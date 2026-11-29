package com.hp.midnightlurkerbugfix.mixin.blocks;

import com.hp.midnightlurkerbugfix.helper.BlockFixHelper;
import net.mcreator.midnightlurker.block.BeholderBlock;
import net.mcreator.midnightlurker.block.EchoingBeholderBlock;
import net.mcreator.midnightlurker.block.EyerisActiveBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * MCR-10：将 3 个每 1 tick 永久自调度方块改为可配置节流间隔，并在方块已变更时停止尾随自调度。
 */
@Mixin({
        BeholderBlock.class,
        EchoingBeholderBlock.class,
        EyerisActiveBlock.class
})
public abstract class HighFreqTickBlockMixin {
    @Redirect(
            method = "onPlace",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/Level;scheduleTick(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/Block;I)V"
            )
    )
    private void mlbf$throttleOnPlaceSchedule(Level world, BlockPos pos, Block block, int delay) {
        world.scheduleTick(pos, block, BlockFixHelper.getThrottledBlockTickInterval());
    }

    @Redirect(
            method = "tick",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/server/level/ServerLevel;scheduleTick(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/Block;I)V"
            )
    )
    private void mlbf$throttleTickSchedule(ServerLevel world, BlockPos pos, Block block, int delay) {
        if (world.getBlockState(pos).is(block)) {
            world.scheduleTick(pos, block, BlockFixHelper.getThrottledBlockTickInterval());
        }
    }
}
