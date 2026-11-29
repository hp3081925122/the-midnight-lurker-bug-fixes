package com.hp.midnightlurkerbugfix.mixin.core;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.helper.CoreFixHelper;
import net.mcreator.midnightlurker.world.inventory.GloomstoneAlterGuiMenu;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 GloomstoneAlterGuiMenu#stillValid 未绑定方块导致恒返回 true 的缺陷（MCR-13）：
 * 严格校验目标坐标仍为幽暗石祭坛方块且玩家距离不超过 8 格。
 */
@Mixin(GloomstoneAlterGuiMenu.class)
public abstract class GloomstoneAlterGuiMenuMixin {
    @Shadow(remap = false)
    @Final
    public Level world;

    @Shadow(remap = false)
    public int x;

    @Shadow(remap = false)
    public int y;

    @Shadow(remap = false)
    public int z;

    @Inject(method = "stillValid", at = @At("HEAD"), cancellable = true)
    private void midnightlurkerbugfix$fixStillValid(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_CONTAINER_AND_TRADES, true)) {
            return;
        }
        cir.setReturnValue(CoreFixHelper.isValidGloomstoneAltarMenu(player, this.world, this.x, this.y, this.z));
    }
}
