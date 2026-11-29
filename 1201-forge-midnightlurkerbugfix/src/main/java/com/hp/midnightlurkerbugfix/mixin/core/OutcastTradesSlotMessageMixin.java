package com.hp.midnightlurkerbugfix.mixin.core;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.helper.CoreFixHelper;
import net.mcreator.midnightlurker.network.OutcastTradesSlotMessage;
import net.mcreator.midnightlurker.world.inventory.OutcastTradesMenu;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 OutcastTradesSlotMessage 服务端安全漏洞（MCR-05 + MCR-56）：
 * 1. 判空 entity 并校验发送者必须为存活 ServerPlayer、正打开 OutcastTradesMenu、菜单有效且在 8 格距离内；
 * 2. 开启容器与交易修复后，拒绝客户端发来的 changeType == 1 扣料/刷经验球请求（由服务端 OutcastTradesMenu#slotChanged 权威接管），
 *    彻底杜绝任意位置 0 成本无限刷经验球与双扣。
 */
@Mixin(OutcastTradesSlotMessage.class)
public abstract class OutcastTradesSlotMessageMixin {
    @Inject(method = "handleSlotAction", at = @At("HEAD"), cancellable = true, remap = false)
    private static void midnightlurkerbugfix$validateSlotAction(
            Player entity,
            int slot,
            int changeType,
            int meta,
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
        if (MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_CORE_AND_NETWORK, true)) {
            if (!(entity instanceof ServerPlayer serverPlayer)
                    || !serverPlayer.isAlive()
                    || !(serverPlayer.containerMenu instanceof OutcastTradesMenu menu)
                    || !menu.stillValid(serverPlayer)
                    || serverPlayer.distanceToSqr(x + 0.5, y + 0.5, z + 0.5) > CoreFixHelper.MAX_MENU_DISTANCE_SQR) {
                ci.cancel();
                return;
            }
        }
        if (changeType == 1 && MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_CONTAINER_AND_TRADES, true)) {
            ci.cancel();
        }
    }
}
