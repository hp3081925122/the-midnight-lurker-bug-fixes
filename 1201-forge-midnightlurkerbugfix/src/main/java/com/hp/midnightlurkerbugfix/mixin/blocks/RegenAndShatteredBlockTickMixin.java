package com.hp.midnightlurkerbugfix.mixin.blocks;

import net.mcreator.midnightlurker.block.LurkerRegenBlockBlock;
import net.mcreator.midnightlurker.block.ShatteredGlassBlock;
import net.mcreator.midnightlurker.block.ShatteredGlassPaneBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * MCR-10：再生占位块与破碎玻璃/玻璃板在还原替换完成后取消尾部自调度，避免残留无效 planned tick。
 */
@Mixin({
        LurkerRegenBlockBlock.class,
        ShatteredGlassBlock.class,
        ShatteredGlassPaneBlock.class
})
public abstract class RegenAndShatteredBlockTickMixin {
    @Redirect(
            method = "tick",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/server/level/ServerLevel;scheduleTick(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/Block;I)V"
            )
    )
    private void mlbf$cancelTrailingScheduleAfterRestore(ServerLevel world, BlockPos pos, Block block, int delay) {
        if (world.getBlockState(pos).is(block)) {
            world.scheduleTick(pos, block, delay);
        }
    }
}
