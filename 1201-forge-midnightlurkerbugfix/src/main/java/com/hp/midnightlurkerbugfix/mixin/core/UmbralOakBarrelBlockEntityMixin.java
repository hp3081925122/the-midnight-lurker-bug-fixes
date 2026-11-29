package com.hp.midnightlurkerbugfix.mixin.core;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.helper.CoreFixHelper;
import net.mcreator.midnightlurker.block.entity.UmbralOakBarrelBlockEntity;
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
 * 修复 UmbralOakBarrelBlockEntity 三项核心缺陷（MCR-63 + MCR-11 + MCR-43）：
 * 1. MCR-63：isEmpty 头部调用 unpackLootTable(null)，防止未开封结构战利品木桶被比较器等误判为空；
 * 2. MCR-11：getSlotsForFace 改用静态缓存数组消除每次调用的堆分配，并覆写 invalidateCaps() 释放能力句柄；
 * 3. MCR-43：getDefaultName 与 getDisplayName 改用可本地化翻译键 container.midnightlurker.umbral_oak_barrel。
 */
@Mixin(UmbralOakBarrelBlockEntity.class)
public abstract class UmbralOakBarrelBlockEntityMixin extends RandomizableContainerBlockEntity {
    @Shadow(remap = false)
    @Final
    private LazyOptional<? extends IItemHandler>[] handlers;

    protected UmbralOakBarrelBlockEntityMixin(BlockEntityType<?> type, BlockPos pos, BlockState blockState) {
        super(type, pos, blockState);
    }

    /**
     * MCR-63：判空前先展开可能绑定的战利品表。
     */
    @Inject(method = "isEmpty", at = @At("HEAD"))
    private void midnightlurkerbugfix$unpackLootTableOnIsEmpty(CallbackInfoReturnable<Boolean> cir) {
        if (MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_CONTAINER_AND_TRADES, true)) {
            this.unpackLootTable(null);
        }
    }

    /**
     * MCR-11：返回缓存的槽位索引数组，消除 IntStream.range().toArray() 高频堆分配。
     */
    @Inject(method = "getSlotsForFace", at = @At("HEAD"), cancellable = true)
    private void midnightlurkerbugfix$cachedSlotsForFace(Direction side, CallbackInfoReturnable<int[]> cir) {
        if (MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_CONTAINER_AND_TRADES, true)) {
            cir.setReturnValue(CoreFixHelper.getSlotsForSize(this.getContainerSize()));
        }
    }

    /**
     * MCR-43：将硬编码默认名称替换为标准可本地化翻译组件。
     */
    @Inject(method = "getDefaultName", at = @At("HEAD"), cancellable = true)
    private void midnightlurkerbugfix$translatableDefaultName(CallbackInfoReturnable<Component> cir) {
        cir.setReturnValue(Component.translatable("container.midnightlurker.umbral_oak_barrel"));
    }

    /**
     * MCR-43：将硬编码显示名称委托给 getName()（优先自定义铁砧命名，否则回退到本地化默认名）。
     */
    @Inject(method = "getDisplayName", at = @At("HEAD"), cancellable = true)
    private void midnightlurkerbugfix$translatableDisplayName(CallbackInfoReturnable<Component> cir) {
        cir.setReturnValue(this.getName());
    }

    /**
     * MCR-11：补齐 Forge CapabilityProvider#invalidateCaps()，确保区块卸载等路径正确释放能力引用。
     */
    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        if (MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_CONTAINER_AND_TRADES, true)) {
            CoreFixHelper.invalidateItemHandlers(this.handlers);
        }
    }
}
