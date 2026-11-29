package com.hp.midnightlurkerbugfix.mixin.core;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.helper.CoreFixHelper;
import java.util.function.Supplier;
import net.mcreator.midnightlurker.block.entity.UmbralOakBarrelBlockEntity;
import net.mcreator.midnightlurker.world.inventory.UmbralOakBarrelGuiMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 UmbralOakBarrelGuiMenu 三重核心缺陷（MCR-63 + MCR-13 + MCR-61）：
 * 1. MCR-63：构造期服务端绑定到 UmbralOakBarrelBlockEntity 且非旁观模式时主动 unpackLootTable(sp)；
 * 2. MCR-13：stillValid 补齐未绑定回退及实体距离校验，不再无条件返回 true；
 * 3. MCR-61：修正 moveItemStackTo 首处 slot.mayPlace(...) 错传目标槽旧栈为源栈 p_38904_。
 */
@Mixin(UmbralOakBarrelGuiMenu.class)
public abstract class UmbralOakBarrelGuiMenuMixin extends AbstractContainerMenu {
    @Shadow(remap = false)
    @Final
    public Level world;

    @Shadow(remap = false)
    @Final
    public Player entity;

    @Shadow(remap = false)
    public int x;

    @Shadow(remap = false)
    public int y;

    @Shadow(remap = false)
    public int z;

    @Shadow(remap = false)
    private ContainerLevelAccess access;

    @Shadow(remap = false)
    private boolean bound;

    @Shadow(remap = false)
    private Supplier<Boolean> boundItemMatcher;

    @Shadow(remap = false)
    private Entity boundEntity;

    @Shadow(remap = false)
    private BlockEntity boundBlockEntity;

    protected UmbralOakBarrelGuiMenuMixin(MenuType<?> menuType, int containerId) {
        super(menuType, containerId);
    }

    /**
     * MCR-63：服务端打开结构生成的战利品幽影橡木桶时，以打开者 ServerPlayer 上下文解包战利品表（保留幸运值与 THIS_ENTITY）。
     */
    @Inject(method = "<init>", at = @At("TAIL"))
    private void midnightlurkerbugfix$unpackBarrelLootTable(int id, Inventory inv, FriendlyByteBuf extraData, CallbackInfo ci) {
        if (MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_CONTAINER_AND_TRADES, true)
                && this.boundBlockEntity instanceof UmbralOakBarrelBlockEntity barrelBe
                && this.entity instanceof ServerPlayer serverPlayer
                && !serverPlayer.isSpectator()) {
            barrelBe.unpackLootTable(serverPlayer);
        }
    }

    /**
     * MCR-13：补齐方块存在性、实体距离与未绑定场景校验，消除 bound == false 时恒返回 true 的问题。
     */
    @Inject(method = "stillValid", at = @At("HEAD"), cancellable = true)
    private void midnightlurkerbugfix$fixStillValid(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_CONTAINER_AND_TRADES, true)) {
            return;
        }
        if (player == null) {
            cir.setReturnValue(false);
            return;
        }
        if (this.boundBlockEntity != null) {
            cir.setReturnValue(!this.boundBlockEntity.isRemoved()
                    && AbstractContainerMenu.stillValid(this.access, player, this.boundBlockEntity.getBlockState().getBlock()));
            return;
        }
        if (this.bound) {
            if (this.boundItemMatcher != null) {
                cir.setReturnValue(Boolean.TRUE.equals(this.boundItemMatcher.get()));
                return;
            }
            if (this.boundEntity != null) {
                cir.setReturnValue(CoreFixHelper.isValidEntityMenuTarget(player, this.boundEntity));
                return;
            }
        }
        cir.setReturnValue(CoreFixHelper.isValidUmbralBarrelFallback(player, this.world, this.x, this.y, this.z));
    }

    /**
     * MCR-61：修正 moveItemStackTo 首处 slot.mayPlace(...) 错传目标槽旧栈为待移入源栈 p_38904_。
     */
    @Redirect(
            method = "moveItemStackTo",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/inventory/Slot;mayPlace(Lnet/minecraft/world/item/ItemStack;)Z",
                    ordinal = 0
            )
    )
    private boolean midnightlurkerbugfix$fixMoveItemStackMayPlace(
            Slot slot,
            ItemStack wrongTargetStack,
            ItemStack sourceStack,
            int startIndex,
            int endIndex,
            boolean reverseDirection) {
        if (MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_CONTAINER_AND_TRADES, true)) {
            return !wrongTargetStack.isEmpty() && slot.mayPlace(sourceStack);
        }
        return slot.mayPlace(wrongTargetStack);
    }
}
