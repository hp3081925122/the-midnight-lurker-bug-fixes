package com.hp.midnightlurkerbugfix.mixin.blocks;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.helper.BlockFixHelper;
import net.mcreator.midnightlurker.procedures.EchoingBeholderOnBlockRightClickedProcedure;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * MCR-08 / MCR-12 / MCR-35：修复回响观察者右键斧头硬编码、误判回响碎片不扣耐久不挥手以及客户端 setBlock 问题。
 */
@Mixin(value = EchoingBeholderOnBlockRightClickedProcedure.class, remap = false)
public abstract class EchoingBeholderRightClickMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void mlbf$fixEchoingBeholderStrip(
            LevelAccessor world, double x, double y, double z, Entity entity,
            CallbackInfoReturnable<InteractionResult> cir) {
        if (MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_BLOCKS_MINING_AND_MAP_COLORS, true)) {
            cir.setReturnValue(BlockFixHelper.handleEchoingBeholderRightClick(world, x, y, z, entity));
        }
    }
}
