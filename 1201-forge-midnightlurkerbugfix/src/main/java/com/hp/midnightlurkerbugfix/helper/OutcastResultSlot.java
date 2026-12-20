package com.hp.midnightlurkerbugfix.helper;

import net.mcreator.midnightlurker.network.MidnightlurkerModVariables;
import net.mcreator.midnightlurker.world.inventory.OutcastTradesMenu;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.SlotItemHandler;

/** 保留原有取货回调和价格，取出前核对完整的一笔交易。 */
public final class OutcastResultSlot extends SlotItemHandler {
    private final OutcastTradesMenu menu;
    private final Slot original;

    public OutcastResultSlot(OutcastTradesMenu menu, Slot original) {
        super(((SlotItemHandler) original).getItemHandler(), original.getContainerSlot(), original.x, original.y);
        this.menu = menu;
        this.original = original;
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return false;
    }

    @Override
    public boolean mayPickup(Player player) {
        if (!original.mayPickup(player)) {
            return false;
        }
        if (menu.world.isClientSide()) {
            return true;
        }
        if (player != menu.entity || player.containerMenu != menu || !menu.stillValid(player)
                || !CoreFixHelper.hasEnoughOutcastTradeCost(menu, player)) {
            return false;
        }
        int offer = player.getCapability(MidnightlurkerModVariables.PLAYER_VARIABLES)
                .map(vars -> (int) vars.OutcastTradeButtonNumber).orElse(0);
        int preview = switch (offer) {
            case 1, 2, 3, 4 -> offer + 1;
            case 5 -> 12;
            case 6 -> 14;
            default -> -1;
        };
        return preview >= 0 && ItemStack.matches(getItem(), menu.getSlots().get(preview).getItem());
    }

    @Override
    public ItemStack remove(int amount) {
        // 右键取半组也会扣整笔价格，因此按整笔交易交付。
        return amount > 0 ? super.remove(getItem().getCount()) : ItemStack.EMPTY;
    }

    @Override
    public void onTake(Player player, ItemStack stack) {
        original.onTake(player, stack);
    }

    public boolean fitsInInventory() {
        ItemStack result = getItem();
        int remaining = result.getCount();
        for (int i = menu.slots.size() - 1; i >= 15; --i) {
            Slot slot = menu.getSlot(i);
            ItemStack held = slot.getItem();
            if (slot.mayPlace(result) && (held.isEmpty() || ItemStack.isSameItemSameTags(held, result))) {
                remaining -= Math.max(0, slot.getMaxStackSize(result) - held.getCount());
                if (remaining <= 0) {
                    return true;
                }
            }
        }
        return false;
    }
}
