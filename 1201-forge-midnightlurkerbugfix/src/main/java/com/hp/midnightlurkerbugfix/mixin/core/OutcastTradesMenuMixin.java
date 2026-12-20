package com.hp.midnightlurkerbugfix.mixin.core;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.helper.CoreFixHelper;
import com.hp.midnightlurkerbugfix.helper.OutcastResultSlot;
import java.util.Map;
import java.util.function.Supplier;
import net.mcreator.midnightlurker.world.inventory.OutcastTradesMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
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
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 OutcastTradesMenu 三重核心缺陷（MCR-13 + MCR-56 + MCR-61）：
 * 1. MCR-13：构造期追踪附近放逐者实体，stillValid 严格校验存活、同维度与 8 格距离（不破坏关闭退料标记 bound）；
 * 2. MCR-56：服务端权威接管 slotChanged 扣料与交易刷新，并在 quickMoveStack 入口补齐 mayPickup 校验；
 * 3. MCR-61：修正 moveItemStackTo 首处 slot.mayPlace(...) 错传目标槽旧栈为待移入源栈 p_38904_。
 */
@Mixin(OutcastTradesMenu.class)
public abstract class OutcastTradesMenuMixin extends AbstractContainerMenu {
    @Shadow(remap = false)
    @Final
    private Map<Integer, Slot> customSlots;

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

    @Unique
    private Entity midnightlurkerbugfix$trackedOutcast;

    @Unique
    private boolean midnightlurkerbugfix$processingTrade;

    // 交互坐标来自村民位置，不能把同格箱子或漏斗当作交易菜单的库存。
    @Redirect(method = "<init>", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;getBlockEntity(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/entity/BlockEntity;"))
    private BlockEntity midnightlurkerbugfix$isolateTradeInventory(Level level, BlockPos pos) {
        return MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_CONTAINER_AND_TRADES, true)
                ? null : level.getBlockEntity(pos);
    }

    protected OutcastTradesMenuMixin(MenuType<?> menuType, int containerId) {
        super(menuType, containerId);
    }

    /**
     * 构造期若原逻辑未绑定实体（右键放逐者仅传坐标），自动定位附近存活的放逐者实体用于距离与存活校验。
     */
    @Inject(method = "<init>", at = @At("TAIL"))
    private void midnightlurkerbugfix$captureOutcastEntity(int id, Inventory inv, FriendlyByteBuf extraData, CallbackInfo ci) {
        if (MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_CONTAINER_AND_TRADES, true)) {
            Slot output = this.customSlots.get(1);
            Slot guarded = new OutcastResultSlot((OutcastTradesMenu) (Object) this, output);
            guarded.index = output.index;
            this.slots.set(output.index, guarded);
            this.customSlots.put(1, guarded);
        }
        if (this.boundEntity == null && this.world != null) {
            this.midnightlurkerbugfix$trackedOutcast = CoreFixHelper.findNearestOutcast(this.world, this.x, this.y, this.z);
        }
    }

    /**
     * MCR-13：严格校验绑定实体/追踪放逐者的存活、维度与 8 格距离；未绑定时回退坐标距离校验。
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
        if (this.bound) {
            if (this.boundItemMatcher != null) {
                cir.setReturnValue(Boolean.TRUE.equals(this.boundItemMatcher.get()));
                return;
            }
            if (this.boundBlockEntity != null) {
                cir.setReturnValue(!this.boundBlockEntity.isRemoved()
                        && AbstractContainerMenu.stillValid(this.access, player, this.boundBlockEntity.getBlockState().getBlock()));
                return;
            }
            if (this.boundEntity != null) {
                cir.setReturnValue(CoreFixHelper.isValidEntityMenuTarget(player, this.boundEntity));
                return;
            }
            cir.setReturnValue(false);
            return;
        }
        if (this.boundEntity != null) {
            cir.setReturnValue(CoreFixHelper.isValidEntityMenuTarget(player, this.boundEntity));
            return;
        }
        if (this.midnightlurkerbugfix$trackedOutcast != null) {
            cir.setReturnValue(CoreFixHelper.isValidEntityMenuTarget(player, this.midnightlurkerbugfix$trackedOutcast));
            return;
        }
        cir.setReturnValue(CoreFixHelper.isWithinMenuRange(player, this.world, this.x, this.y, this.z));
    }

    /**
     * MCR-56：在 quickMoveStack 入口补齐槽位越界与 mayPickup 校验，防止不可取出展示槽被异常转移。
     */
    @Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true)
    private void midnightlurkerbugfix$guardQuickMovePickup(Player playerIn, int index, CallbackInfoReturnable<ItemStack> cir) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_CONTAINER_AND_TRADES, true)) {
            return;
        }
        if (index < 0 || index >= this.slots.size()) {
            cir.setReturnValue(ItemStack.EMPTY);
            return;
        }
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem() || !slot.mayPickup(playerIn)
                || (slot instanceof OutcastResultSlot output && !output.fitsInInventory())) {
            cir.setReturnValue(ItemStack.EMPTY);
        }
    }

    /**
     * MCR-61：修正 moveItemStackTo 首处 slot.mayPlace(...) 误传目标槽旧栈的问题，改为传入待移入源栈 p_38904_。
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

    /**
     * MCR-56：服务端权威处理交易扣料与槽位刷新，客户端不再向服务端发送可伪造/可屏蔽的扣料包。
     */
    @Inject(method = "slotChanged", at = @At("HEAD"), cancellable = true, remap = false)
    private void midnightlurkerbugfix$serverAuthoritativeSlotChanged(int slotid, int ctype, int meta, CallbackInfo ci) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_CONTAINER_AND_TRADES, true)) {
            return;
        }
        ci.cancel();
        if (this.world == null || this.world.isClientSide()) {
            return;
        }
        if (this.midnightlurkerbugfix$processingTrade) {
            return;
        }
        this.midnightlurkerbugfix$processingTrade = true;
        try {
            CoreFixHelper.handleServerOutcastSlotChanged((OutcastTradesMenu) (Object) this, slotid, ctype);
        } finally {
            this.midnightlurkerbugfix$processingTrade = false;
        }
    }
}
