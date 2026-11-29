package com.hp.midnightlurkerbugfix.mixin.core;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import net.mcreator.midnightlurker.network.MidnightlurkerModVariables;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 PlayerVariables#deserializeNBT 在网络包 buffer.readNbt() 返回 null 时抛 NPE 的问题（MCR-04）。
 */
@Mixin(MidnightlurkerModVariables.PlayerVariables.class)
public abstract class PlayerVariablesMixin {
    @Inject(method = "deserializeNBT(Lnet/minecraft/nbt/CompoundTag;)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void midnightlurkerbugfix$guardNullNbt(CompoundTag nbt, CallbackInfo ci) {
        if (nbt == null && MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_CORE_AND_NETWORK, true)) {
            ci.cancel();
        }
    }
}
