package com.hp.midnightlurkerbugfix.mixin.core;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.helper.CoreFixHelper;
import java.util.function.Supplier;
import net.mcreator.midnightlurker.network.MenuStateUpdateMessage;
import net.minecraftforge.network.NetworkEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 MenuStateUpdateMessage 在 S2C 方向解引用 null sender 必抛 NPE 的严重缺陷，
 * 并补齐超长早退分支的 setPacketHandled(true) 与 C2S sender 判空保护。
 */
@Mixin(MenuStateUpdateMessage.class)
public abstract class MenuStateUpdateMessageMixin {
    @Shadow(remap = false)
    @Final
    private int elementType;

    @Shadow(remap = false)
    @Final
    private String name;

    @Shadow(remap = false)
    @Final
    private Object elementState;

    @Inject(method = "handler", at = @At("HEAD"), cancellable = true, remap = false)
    private static void midnightlurkerbugfix$safeHandler(
            MenuStateUpdateMessage message,
            Supplier<NetworkEvent.Context> contextSupplier,
            CallbackInfo ci) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_CORE_AND_NETWORK, true)) {
            return;
        }
        ci.cancel();
        if (message == null) {
            if (contextSupplier != null) {
                NetworkEvent.Context context = contextSupplier.get();
                if (context != null) {
                    context.setPacketHandled(true);
                }
            }
            return;
        }
        MenuStateUpdateMessageMixin accessor = (MenuStateUpdateMessageMixin) (Object) message;
        CoreFixHelper.handleMenuStateUpdate(accessor.elementType, accessor.name, accessor.elementState, contextSupplier);
    }
}
