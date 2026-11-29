package com.hp.midnightlurkerbugfix.mixin.procedures;

import com.hp.midnightlurkerbugfix.helper.ProcFixHelper;
import net.mcreator.midnightlurker.procedures.GloomstoneAlterOnBlockRightClickedProcedure;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 GloomstoneAlterOnBlockRightClickedProcedure：
 * 1. 客户端早退避免双端篡改手持物品、扣血与写方块（同时服务端绝不触碰客户端图腾渲染代码，客户端图腾动画由 mixin/client 处理）；
 * 2. 将 setItemInHand(MAIN_HAND, AIR) 吞整组堆叠的逻辑改为按 1 个扣减（shrink(1)）。
 */
@Mixin(GloomstoneAlterOnBlockRightClickedProcedure.class)
public abstract class GloomstoneAlterOnBlockRightClickedProcedureMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void mlbf$serverOnlyAlterRightClick(
            LevelAccessor world,
            double x,
            double y,
            double z,
            BlockState blockstate,
            Entity entity,
            CallbackInfoReturnable<InteractionResult> cir
    ) {
        if (world == null || entity == null) {
            cir.setReturnValue(InteractionResult.PASS);
            return;
        }
        if (world.isClientSide()) {
            // 客户端不修改方块、物品与血量，避免幽灵状态与专用服客户端类加载风险
            cir.setReturnValue(InteractionResult.SUCCESS);
        }
    }

    @Redirect(
            method = "execute",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/LivingEntity;setItemInHand(Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/item/ItemStack;)V"
            )
    )
    private static void mlbf$shrinkInsteadOfWipeStack(LivingEntity entity, InteractionHand hand, ItemStack replacement) {
        ProcFixHelper.consumeOneHeldItem(entity, hand, replacement);
    }
}
