package com.hp.midnightlurkerbugfix.mixin.core;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.helper.CoreFixHelper;
import net.mcreator.midnightlurker.block.entity.GloomstoneAlterBlockEntity;
import net.mcreator.midnightlurker.block.entity.LurkerRegenBlockBlockEntity;
import net.mcreator.midnightlurker.block.entity.ShatteredGlassBlockEntity;
import net.mcreator.midnightlurker.block.entity.ShatteredGlassPaneBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 统一修复其余 4 个 0 槽位方块实体的性能与本地化缺陷（MCR-11 + MCR-43）：
 * 1. MCR-11：getSlotsForFace 改用静态空数组缓存消除堆分配，并覆写 invalidateCaps() 释放能力句柄；
 * 2. MCR-43：getDefaultName 与 getDisplayName 改用对应的 container.midnightlurker.* 翻译键。
 */
@Mixin({
        GloomstoneAlterBlockEntity.class,
        LurkerRegenBlockBlockEntity.class,
        ShatteredGlassBlockEntity.class,
        ShatteredGlassPaneBlockEntity.class
})
public abstract class ZeroSlotBlockEntitiesMixin extends RandomizableContainerBlockEntity {
    @Shadow(remap = false)
    @Final
    private LazyOptional<? extends IItemHandler>[] handlers;

    protected ZeroSlotBlockEntitiesMixin(BlockEntityType<?> type, BlockPos pos, BlockState blockState) {
        super(type, pos, blockState);
    }

    /**
     * MCR-11：返回缓存的空槽位数组，避免管道/漏斗轮询时反复分配 int[]。
     */
    @Inject(method = "getSlotsForFace", at = @At("HEAD"), cancellable = true)
    private void midnightlurkerbugfix$cachedSlotsForFace(Direction side, CallbackInfoReturnable<int[]> cir) {
        if (MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_CONTAINER_AND_TRADES, true)) {
            cir.setReturnValue(CoreFixHelper.getSlotsForSize(this.getContainerSize()));
        }
    }

    /**
     * MCR-43：返回对应方块实体的标准可本地化翻译组件。
     */
    @Inject(method = "getDefaultName", at = @At("HEAD"), cancellable = true)
    private void midnightlurkerbugfix$translatableDefaultName(CallbackInfoReturnable<Component> cir) {
        cir.setReturnValue(Component.translatable(CoreFixHelper.getContainerTranslationKey(this)));
    }

    /**
     * MCR-43：将显示名称委托给 getName()，回退至本地化默认名称。
     */
    @Inject(method = "getDisplayName", at = @At("HEAD"), cancellable = true)
    private void midnightlurkerbugfix$translatableDisplayName(CallbackInfoReturnable<Component> cir) {
        cir.setReturnValue(this.getName());
    }

    /**
     * MCR-11：补齐 invalidateCaps()，确保卸载时释放全部 6 面 IItemHandler 能力句柄。
     */
    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        if (MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_CONTAINER_AND_TRADES, true)) {
            CoreFixHelper.invalidateItemHandlers(this.handlers);
        }
    }
}
