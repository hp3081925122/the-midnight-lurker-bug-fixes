package com.hp.midnightlurkerbugfix.mixin.blocks;

import com.hp.midnightlurkerbugfix.helper.BlockFixHelper;
import javax.annotation.Nullable;
import net.mcreator.midnightlurker.item.OutcastTornPageApalloItem;
import net.mcreator.midnightlurker.item.OutcastTornPageBasiliskItem;
import net.mcreator.midnightlurker.item.OutcastTornPageCeresItem;
import net.mcreator.midnightlurker.item.OutcastTornPageDiogenesItem;
import net.mcreator.midnightlurker.item.OutcastTornPageEnosItem;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * MCR-06 / MCR-22 / MCR-43：修复 5 个 OutcastTornPage 便携容器物品的
 * readShareTag 缺键 NPE、getShareTag 污染干净物品 NBT 以及界面标题硬编码英文问题。
 */
@Mixin({
        OutcastTornPageApalloItem.class,
        OutcastTornPageBasiliskItem.class,
        OutcastTornPageCeresItem.class,
        OutcastTornPageDiogenesItem.class,
        OutcastTornPageEnosItem.class
})
public abstract class OutcastTornPageItemMixin {
    @Inject(method = "getShareTag", at = @At("HEAD"), cancellable = true, remap = false)
    private void mlbf$safeGetShareTag(ItemStack stack, CallbackInfoReturnable<CompoundTag> cir) {
        cir.setReturnValue(BlockFixHelper.safeGetTornPageShareTag(stack));
    }

    @Inject(method = "readShareTag", at = @At("HEAD"), cancellable = true, remap = false)
    private void mlbf$safeReadShareTag(ItemStack stack, @Nullable CompoundTag nbt, CallbackInfo ci) {
        BlockFixHelper.safeReadTornPageShareTag(stack, nbt);
        ci.cancel();
    }

    @ModifyArg(
            method = "use",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraftforge/network/NetworkHooks;openScreen(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/MenuProvider;Ljava/util/function/Consumer;)V",
                    remap = false
            ),
            index = 1
    )
    private MenuProvider mlbf$localizeMenuTitle(MenuProvider original) {
        return BlockFixHelper.wrapTornPageMenuProvider((Item) (Object) this, original);
    }
}
