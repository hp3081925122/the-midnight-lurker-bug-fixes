package com.hp.midnightlurkerbugfix.mixin.core;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.helper.CoreFixHelper;
import net.mcreator.midnightlurker.network.OutcastTradesButtonMessage;
import net.mcreator.midnightlurker.procedures.SetOutcastPageTradesProcedure;
import net.mcreator.midnightlurker.world.inventory.OutcastTradesMenu;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 OutcastTradesButtonMessage 缺失服务端容器与距离校验的越权漏洞（MCR-05）。
 */
@Mixin(OutcastTradesButtonMessage.class)
public abstract class OutcastTradesButtonMessageMixin {
    @Inject(method = "handleButtonAction", at = @At("HEAD"), cancellable = true, remap = false)
    private static void midnightlurkerbugfix$validateTradeButton(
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
                || !(serverPlayer.containerMenu instanceof OutcastTradesMenu menu)
                || !menu.stillValid(serverPlayer)
                || serverPlayer.distanceToSqr(x + 0.5, y + 0.5, z + 0.5) > CoreFixHelper.MAX_MENU_DISTANCE_SQR) {
            ci.cancel();
        }
    }

    // 同一刻内可能紧接着收到取货操作，立即刷新报价，不等待下次玩家刻。
    @Inject(method = "handleButtonAction", at = @At("RETURN"), remap = false)
    private static void midnightlurkerbugfix$refreshOffer(Player entity, int buttonID, int x, int y, int z, CallbackInfo ci) {
        if (entity instanceof ServerPlayer player && buttonID >= 0 && buttonID < 6
                && player.containerMenu instanceof OutcastTradesMenu menu && menu.stillValid(player)
                && MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_CONTAINER_AND_TRADES, true)) {
            SetOutcastPageTradesProcedure.execute(menu.world, player);
        }
    }
}
