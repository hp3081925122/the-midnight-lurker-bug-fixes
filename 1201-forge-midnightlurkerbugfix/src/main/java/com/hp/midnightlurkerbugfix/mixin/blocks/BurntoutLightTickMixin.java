package com.hp.midnightlurkerbugfix.mixin.blocks;

import com.hp.midnightlurkerbugfix.helper.BlockFixHelper;
import net.mcreator.midnightlurker.block.BurntoutLanternBlock;
import net.mcreator.midnightlurker.block.BurntoutTorchBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * MCR-10：熄灭火把与熄灭灯笼在 permanent==true 时不再递归空转调度，还原为原版方块后立即停止尾随调度。
 */
@Mixin({
        BurntoutTorchBlock.class,
        BurntoutLanternBlock.class
})
public abstract class BurntoutLightTickMixin {
    @Redirect(
            method = "onPlace",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/Level;scheduleTick(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/Block;I)V"
            )
    )
    private void mlbf$skipPermanentOnPlaceSchedule(Level world, BlockPos pos, Block block, int delay) {
        BlockState state = world.getBlockState(pos);
        if (state.is(block) && !BlockFixHelper.isPermanentFlag(state)) {
            world.scheduleTick(pos, block, delay);
        }
    }

    @Redirect(
            method = "tick",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/server/level/ServerLevel;scheduleTick(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/Block;I)V"
            )
    )
    private void mlbf$skipPermanentOrRestoredTickSchedule(ServerLevel world, BlockPos pos, Block block, int delay) {
        BlockState current = world.getBlockState(pos);
        if (current.is(block) && !BlockFixHelper.isPermanentFlag(current)) {
            world.scheduleTick(pos, block, delay);
        }
    }
}
