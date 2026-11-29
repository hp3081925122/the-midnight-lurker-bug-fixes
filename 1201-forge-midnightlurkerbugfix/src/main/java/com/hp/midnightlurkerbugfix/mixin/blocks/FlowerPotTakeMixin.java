package com.hp.midnightlurkerbugfix.mixin.blocks;

import net.mcreator.midnightlurker.procedures.DarkFlowerFlowerPotOnBlockRightClickedProcedure;
import net.mcreator.midnightlurker.procedures.EyerisFlowerPotOnBlockRightClickedProcedure;
import net.mcreator.midnightlurker.procedures.GloomyTulipFlowerPotOnBlockRightClickedProcedure;
import net.mcreator.midnightlurker.procedures.HowlingWillowSaplingFlowerPotOnBlockRightClickedProcedure;
import net.mcreator.midnightlurker.procedures.LefangFlowerPotOnBlockRightClickedProcedure;
import net.mcreator.midnightlurker.procedures.UmbralOakSaplingFlowerPotOnBlockRightClickedProcedure;
import net.mcreator.midnightlurker.procedures.UmbralionFlowerPotOnBlockRightClickedProcedure;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * MCR-12 / MCR-35：为全部 7 个模组花盆右键取出过程补全服务端守卫，杜绝客户端幽灵方块与双端发物品。
 */
@Mixin(
        value = {
                DarkFlowerFlowerPotOnBlockRightClickedProcedure.class,
                EyerisFlowerPotOnBlockRightClickedProcedure.class,
                GloomyTulipFlowerPotOnBlockRightClickedProcedure.class,
                HowlingWillowSaplingFlowerPotOnBlockRightClickedProcedure.class,
                LefangFlowerPotOnBlockRightClickedProcedure.class,
                UmbralOakSaplingFlowerPotOnBlockRightClickedProcedure.class,
                UmbralionFlowerPotOnBlockRightClickedProcedure.class
        },
        remap = false
)
public abstract class FlowerPotTakeMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void mlbf$guardClientSideFlowerPotTake(
            LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
        if (world == null || world.isClientSide()) {
            ci.cancel();
        }
    }
}
