package com.hp.midnightlurkerbugfix.mixin.client;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import java.util.function.Supplier;
import net.mcreator.midnightlurker.network.MidnightlurkerModVariables;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.network.NetworkEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 纯客户端 Mixin：修复 PlayerVariablesSyncMessage#handleData 在进服或切维竞态期间
 * 未判空 Minecraft.getInstance().player 导致的客户端 NPE（MCR-04）。
 */
@Mixin(MidnightlurkerModVariables.PlayerVariablesSyncMessage.class)
public abstract class CoreClientPlayerVarsSyncMixin {
    @Inject(method = "handleData", at = @At("HEAD"), cancellable = true, remap = false)
    private static void midnightlurkerbugfix$safeHandleData(
            MidnightlurkerModVariables.PlayerVariablesSyncMessage message,
            Supplier<NetworkEvent.Context> contextSupplier,
            CallbackInfo ci) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_CORE_AND_NETWORK, true)) {
            return;
        }
        ci.cancel();
        if (contextSupplier == null) {
            return;
        }
        NetworkEvent.Context context = contextSupplier.get();
        if (context == null) {
            return;
        }
        context.enqueueWork(() -> {
            if (!context.getDirection().getReceptionSide().isServer() && message != null && message.data() != null) {
                LocalPlayer player = Minecraft.getInstance().player;
                if (player == null) {
                    return;
                }
                CompoundTag nbt = message.data().serializeNBT();
                if (nbt != null) {
                    player.getCapability(MidnightlurkerModVariables.PLAYER_VARIABLES)
                            .ifPresent(cap -> cap.deserializeNBT(nbt));
                }
            }
        });
        context.setPacketHandled(true);
    }
}
