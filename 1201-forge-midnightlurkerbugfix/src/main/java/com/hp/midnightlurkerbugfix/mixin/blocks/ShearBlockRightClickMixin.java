package com.hp.midnightlurkerbugfix.mixin.blocks;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.helper.BlockFixHelper;
import net.mcreator.midnightlurker.procedures.ClimbingMyovecraOnBlockRightClickedProcedure;
import net.mcreator.midnightlurker.procedures.HangingHowlingWillowLeavesOnBlockRightClickedProcedure;
import net.mcreator.midnightlurker.procedures.LoomingVinesOnBlockRightClickedProcedure;
import net.mcreator.midnightlurker.procedures.MyovecraVinesOnBlockRightClickedProcedure;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * MCR-08 / MCR-12 / MCR-35：修复 4 个藤蔓/垂叶剪刀右键过程硬编码 Items.SHEARS 及双端改方块扣耐久问题。
 */
@Mixin(
        value = {
                ClimbingMyovecraOnBlockRightClickedProcedure.class,
                HangingHowlingWillowLeavesOnBlockRightClickedProcedure.class,
                LoomingVinesOnBlockRightClickedProcedure.class,
                MyovecraVinesOnBlockRightClickedProcedure.class
        },
        remap = false
)
public abstract class ShearBlockRightClickMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void mlbf$compatShearsSnip(
            LevelAccessor world, double x, double y, double z, Entity entity,
            CallbackInfoReturnable<InteractionResult> cir) {
        if (MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_BLOCKS_MINING_AND_MAP_COLORS, true)) {
            cir.setReturnValue(BlockFixHelper.handleShearSnipBlock(world, x, y, z, entity));
        }
    }
}
