package com.hp.midnightlurkerbugfix.mixin.core;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.helper.CoreFixHelper;
import net.mcreator.midnightlurker.network.GloomstoneAlterGuiButtonMessage;
import net.mcreator.midnightlurker.world.inventory.GloomstoneAlterGuiMenu;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 GloomstoneAlterGuiButtonMessage 远程越权触发 Boss 战并改写虚空祭坛方块的漏洞（MCR-05）：
 * 服务端强制校验发送者正打开 GloomstoneAlterGuiMenu、菜单所绑定的祭坛方块仍存在且距离不超过 8 格。
 */
@Mixin(GloomstoneAlterGuiButtonMessage.class)
public abstract class GloomstoneAlterGuiButtonMessageMixin {
    @Inject(method = "handleButtonAction", at = @At("HEAD"), cancellable = true, remap = false)
    private static void midnightlurkerbugfix$validateAltarButton(
            Player entity,
            int buttonID,
            int x,
            int y,
            int z,
            CallbackInfo ci) {
        if (entity == null) {
            ci.cancel();
            return;
        }
        if (entity.level().isClientSide()) {
            return;
        }
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_CORE_AND_NETWORK, true)) {
            return;
        }
        if (!(entity instanceof ServerPlayer serverPlayer)
                || !serverPlayer.isAlive()
                || !(serverPlayer.containerMenu instanceof GloomstoneAlterGuiMenu menu)
                || !CoreFixHelper.isValidGloomstoneAltarMenu(serverPlayer, menu.world, menu.x, menu.y, menu.z)
                || serverPlayer.distanceToSqr(x + 0.5, y + 0.5, z + 0.5) > CoreFixHelper.MAX_MENU_DISTANCE_SQR) {
            ci.cancel();
        }
    }
}
