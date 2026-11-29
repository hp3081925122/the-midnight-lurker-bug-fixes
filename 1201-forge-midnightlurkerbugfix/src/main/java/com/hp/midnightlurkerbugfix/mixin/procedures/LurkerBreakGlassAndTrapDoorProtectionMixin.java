package com.hp.midnightlurkerbugfix.mixin.procedures;

import com.hp.midnightlurkerbugfix.helper.ProcFixHelper;
import net.mcreator.midnightlurker.procedures.LurkerBreakGlassProcProcedure;
import net.mcreator.midnightlurker.procedures.LurkerBreakTrapDoorsProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 保护 MCR-33 潜伏者破玻璃与破活板门过程（四参数 execute 签名）：
 * 强制仅服务端运行、尊重 mobGriefing 并保护不可破坏方块与含方块实体容器。
 */
@Mixin({
        LurkerBreakGlassProcProcedure.class,
        LurkerBreakTrapDoorsProcedure.class
})
public abstract class LurkerBreakGlassAndTrapDoorProtectionMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void mlbf$guardServerAndMobGriefing(
            LevelAccessor world,
            double x,
            double y,
            double z,
            CallbackInfo ci
    ) {
        if (world == null || world.isClientSide() || !ProcFixHelper.isMobGriefingAllowed(world)) {
            ci.cancel();
        }
    }

    @Redirect(
            method = "execute",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/LevelAccessor;destroyBlock(Lnet/minecraft/core/BlockPos;Z)Z"
            ),
            require = 0
    )
    private static boolean mlbf$protectDestroyBlock(LevelAccessor world, BlockPos pos, boolean dropBlock) {
        if (!ProcFixHelper.canMobDestroyOrReplaceBlock(world, pos)) {
            return false;
        }
        return world.destroyBlock(pos, dropBlock);
    }

    @Redirect(
            method = "execute",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/LevelAccessor;setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z"
            ),
            require = 0
    )
    private static boolean mlbf$protectSetBlock(LevelAccessor world, BlockPos pos, BlockState newState, int flags) {
        if (!ProcFixHelper.canMobDestroyOrReplaceBlock(world, pos)) {
            return false;
        }
        return world.setBlock(pos, newState, flags);
    }

    @Redirect(
            method = "execute",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/block/Block;dropResources(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/entity/BlockEntity;)V"
            ),
            require = 0
    )
    private static void mlbf$protectDropResources(BlockState state, LevelAccessor world, BlockPos pos, BlockEntity blockEntity) {
        if (ProcFixHelper.shouldProtectUnbreakableAndContainers()
                && (state.getDestroySpeed(world, pos) < 0.0F || state.hasBlockEntity())) {
            return;
        }
        Block.dropResources(state, world, pos, blockEntity);
    }
}
