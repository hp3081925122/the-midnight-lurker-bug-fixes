package com.hp.midnightlurkerbugfix.mixin.core;

import com.hp.midnightlurkerbugfix.helper.CoreFixHelper;
import net.mcreator.midnightlurker.block.UmbralOakBarrelBlock;
import net.minecraft.world.MenuProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * 修复 UmbralOakBarrelBlock#use 中匿名 MenuProvider 硬编码英文标题的问题（MCR-43），
 * 替换为可本地化翻译键 container.midnightlurker.umbral_oak_barrel。
 */
@Mixin(UmbralOakBarrelBlock.class)
public abstract class UmbralOakBarrelBlockMixin {
    @ModifyArg(
            method = "use",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraftforge/network/NetworkHooks;openScreen(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/MenuProvider;Lnet/minecraft/core/BlockPos;)V",
                    remap = false
            ),
            index = 1
    )
    private MenuProvider midnightlurkerbugfix$localizeBarrelMenuTitle(MenuProvider original) {
        return CoreFixHelper.wrapMenuProviderTitle(original, "container.midnightlurker.umbral_oak_barrel");
    }
}
