package com.hp.midnightlurkerbugfix.mixin.procedures;

import com.hp.midnightlurkerbugfix.helper.ProcFixHelper;
import net.mcreator.midnightlurker.procedures.LurkerBreakDoorsProcProcedure;
import net.mcreator.midnightlurker.procedures.LurkerBreakOpenDoorsProcProcedure;
import net.mcreator.midnightlurker.procedures.MidnightLurkerBreakBlocksInstantlyProcedureProcedure;
import net.mcreator.midnightlurker.procedures.MidnightLurkerBreakBlocksProcedureProcedure;
import net.mcreator.midnightlurker.procedures.MidnightLurkerBreakStoneInstantlyProceudreProcedure;
import net.mcreator.midnightlurker.procedures.MidnightLurkerBreakStoneProcedureProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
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
 * 保护 MCR-33 潜伏者破墙与拆门/开门过程：
 * 1. 仅服务端运行并尊重 mobGriefing 游戏规则；
 * 2. 禁止破坏或替换为再生块：硬度小于 0 的不可破坏方块（基岩/命令方块/传送门框）、凋灵免疫方块与含方块实体的容器方块。
 */
@Mixin({
        MidnightLurkerBreakBlocksInstantlyProcedureProcedure.class,
        MidnightLurkerBreakBlocksProcedureProcedure.class,
        MidnightLurkerBreakStoneInstantlyProceudreProcedure.class,
        MidnightLurkerBreakStoneProcedureProcedure.class,
        LurkerBreakDoorsProcProcedure.class,
        LurkerBreakOpenDoorsProcProcedure.class
})
public abstract class LurkerBreakBlocksProtectionMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void mlbf$guardServerAndMobGriefing(
            LevelAccessor world,
            double x,
            double y,
            double z,
            Entity entity,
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
