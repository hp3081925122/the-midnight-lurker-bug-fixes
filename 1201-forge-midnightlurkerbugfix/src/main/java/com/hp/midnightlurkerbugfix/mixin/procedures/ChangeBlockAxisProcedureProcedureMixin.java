package com.hp.midnightlurkerbugfix.mixin.procedures;

import com.hp.midnightlurkerbugfix.helper.ProcFixHelper;
import net.mcreator.midnightlurker.procedures.ChangeBlockAxisProcedureProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 ChangeBlockAxisProcedureProcedure（MCR-33 / MCR-12）：
 * 1. 仅允许服务端 ServerPlayer 触发，防止客户端或非玩家篡改世界原点方块；
 * 2. 尊重 mobGriefing 游戏规则；
 * 3. 禁止旋转不可破坏块、容器方块以及床/门/双联箱/活塞等多方块结构。
 */
@Mixin(ChangeBlockAxisProcedureProcedure.class)
public abstract class ChangeBlockAxisProcedureProcedureMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void mlbf$guardAxisChange(LevelAccessor world, Entity entity, CallbackInfo ci) {
        if (world == null || world.isClientSide() || !(entity instanceof ServerPlayer) || !ProcFixHelper.isMobGriefingAllowed(world)) {
            ci.cancel();
        }
    }

    @Redirect(
            method = "execute",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/LevelAccessor;setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z"
            )
    )
    private static boolean mlbf$protectRotateBlock(LevelAccessor world, BlockPos pos, BlockState state, int flags) {
        if (!ProcFixHelper.canSafelyRotateBlock(world, pos)) {
            return false;
        }
        return world.setBlock(pos, state, flags);
    }
}
