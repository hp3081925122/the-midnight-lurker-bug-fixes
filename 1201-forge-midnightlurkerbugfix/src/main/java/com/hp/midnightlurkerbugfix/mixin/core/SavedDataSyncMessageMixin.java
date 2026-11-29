package com.hp.midnightlurkerbugfix.mixin.core;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import net.mcreator.midnightlurker.network.MidnightlurkerModVariables;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.level.saveddata.SavedData;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 SavedDataSyncMessage#buffer 在 data == null 时未写入空 NBT 导致解码端 readNbt() 越界的编解码不对称缺陷（MCR-04）。
 */
@Mixin(MidnightlurkerModVariables.SavedDataSyncMessage.class)
public abstract class SavedDataSyncMessageMixin {
    @Shadow(remap = false)
    @Final
    private int dataType;

    @Shadow(remap = false)
    @Final
    private SavedData data;

    @Inject(method = "buffer", at = @At("HEAD"), cancellable = true, remap = false)
    private static void midnightlurkerbugfix$writeNullNbtWhenDataMissing(
            MidnightlurkerModVariables.SavedDataSyncMessage message,
            FriendlyByteBuf buffer,
            CallbackInfo ci) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_CORE_AND_NETWORK, true)) {
            return;
        }
        if (message == null) {
            buffer.writeInt(0);
            buffer.writeNbt(null);
            ci.cancel();
            return;
        }
        SavedDataSyncMessageMixin accessor = (SavedDataSyncMessageMixin) (Object) message;
        if (accessor.data == null) {
            buffer.writeInt(accessor.dataType);
            buffer.writeNbt(null);
            ci.cancel();
        }
    }
}
