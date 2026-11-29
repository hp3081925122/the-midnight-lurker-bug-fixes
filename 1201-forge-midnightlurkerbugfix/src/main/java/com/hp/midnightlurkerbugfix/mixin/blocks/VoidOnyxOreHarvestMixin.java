package com.hp.midnightlurkerbugfix.mixin.blocks;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.helper.BlockFixHelper;
import net.mcreator.midnightlurker.procedures.VoidOnyxOreAdditionalHarvestConditionProcedure;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * MCR-08：解除虚空玛瑙矿石/方块采集条件的 TieredItem 硬编码，兼容匠魂、Tetra、Mekanism 等模块化工具。
 */
@Mixin(value = VoidOnyxOreAdditionalHarvestConditionProcedure.class, remap = false)
public abstract class VoidOnyxOreHarvestMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void mlbf$compatHarvestCondition(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_BLOCKS_MINING_AND_MAP_COLORS, true)) {
            cir.setReturnValue(BlockFixHelper.canHarvestVoidOnyx(entity));
        }
    }
}
