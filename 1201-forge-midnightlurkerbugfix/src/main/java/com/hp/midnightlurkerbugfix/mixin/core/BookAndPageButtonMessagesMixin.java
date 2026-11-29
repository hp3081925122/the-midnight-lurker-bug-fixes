package com.hp.midnightlurkerbugfix.mixin.core;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.helper.CoreFixHelper;
import net.mcreator.midnightlurker.network.LurkerBookAbyssGuiButtonMessage;
import net.mcreator.midnightlurker.network.LurkerBookAbyssGuiOutLangButtonMessage;
import net.mcreator.midnightlurker.network.LurkerBookAlterGuiButtonMessage;
import net.mcreator.midnightlurker.network.LurkerBookAlterGuiOutLangButtonMessage;
import net.mcreator.midnightlurker.network.LurkerBookAncientGuiButtonMessage;
import net.mcreator.midnightlurker.network.LurkerBookAncientGuiOutLangButtonMessage;
import net.mcreator.midnightlurker.network.LurkerBookAnguishGuiButtonMessage;
import net.mcreator.midnightlurker.network.LurkerBookAnguishGuiOutLangButtonMessage;
import net.mcreator.midnightlurker.network.LurkerBookBedrockGuiButtonMessage;
import net.mcreator.midnightlurker.network.LurkerBookBedrockGuiOutLangButtonMessage;
import net.mcreator.midnightlurker.network.LurkerBookExperienceGuiButtonMessage;
import net.mcreator.midnightlurker.network.LurkerBookExperienceGuiOutLangButtonMessage;
import net.mcreator.midnightlurker.network.LurkerBookFinalityGuiButtonMessage;
import net.mcreator.midnightlurker.network.LurkerBookFinalityGuiOutLangButtonMessage;
import net.mcreator.midnightlurker.network.LurkerBookGuiButtonMessage;
import net.mcreator.midnightlurker.network.LurkerBookGuiOutLangButtonMessage;
import net.mcreator.midnightlurker.network.LurkerBookNetherGuiButtonMessage;
import net.mcreator.midnightlurker.network.LurkerBookNetherGuiOutLangButtonMessage;
import net.mcreator.midnightlurker.network.LurkerBookOriginsGuiButtonMessage;
import net.mcreator.midnightlurker.network.LurkerBookOriginsGuiOutLangButtonMessage;
import net.mcreator.midnightlurker.network.LurkerBookRavagersGuiButtonMessage;
import net.mcreator.midnightlurker.network.LurkerBookRavagersGuiOutLangButtonMessage;
import net.mcreator.midnightlurker.network.LurkerBookSculkGuiButtonMessage;
import net.mcreator.midnightlurker.network.LurkerBookSculkGuiOutLangButtonMessage;
import net.mcreator.midnightlurker.network.LurkerBookVoidGuiButtonMessage;
import net.mcreator.midnightlurker.network.LurkerBookVoidGuiOutLangButtonMessage;
import net.mcreator.midnightlurker.network.LurkerBookWardenGuiButtonMessage;
import net.mcreator.midnightlurker.network.LurkerBookWardenGuiOutLangButtonMessage;
import net.mcreator.midnightlurker.network.LurkerBookWitherGuiButtonMessage;
import net.mcreator.midnightlurker.network.LurkerBookWitherGuiOutLangButtonMessage;
import net.mcreator.midnightlurker.network.OutcastPageApalloGuiButtonMessage;
import net.mcreator.midnightlurker.network.OutcastPageBasiliskGuiButtonMessage;
import net.mcreator.midnightlurker.network.OutcastPageCeresGuiButtonMessage;
import net.mcreator.midnightlurker.network.OutcastPageDiogenesGuiButtonMessage;
import net.mcreator.midnightlurker.network.OutcastPageEnosGuiButtonMessage;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 统一加固全部 35 个书本与放逐者残页 C2S 按钮网络包（MCR-05）：
 * 服务端强制校验 entity 非空且正打开对应书本/残页菜单，阻止任意发包越权修改玩家翻页或解谜变量。
 */
@Mixin({
        LurkerBookAbyssGuiButtonMessage.class,
        LurkerBookAbyssGuiOutLangButtonMessage.class,
        LurkerBookAlterGuiButtonMessage.class,
        LurkerBookAlterGuiOutLangButtonMessage.class,
        LurkerBookAncientGuiButtonMessage.class,
        LurkerBookAncientGuiOutLangButtonMessage.class,
        LurkerBookAnguishGuiButtonMessage.class,
        LurkerBookAnguishGuiOutLangButtonMessage.class,
        LurkerBookBedrockGuiButtonMessage.class,
        LurkerBookBedrockGuiOutLangButtonMessage.class,
        LurkerBookExperienceGuiButtonMessage.class,
        LurkerBookExperienceGuiOutLangButtonMessage.class,
        LurkerBookFinalityGuiButtonMessage.class,
        LurkerBookFinalityGuiOutLangButtonMessage.class,
        LurkerBookGuiButtonMessage.class,
        LurkerBookGuiOutLangButtonMessage.class,
        LurkerBookNetherGuiButtonMessage.class,
        LurkerBookNetherGuiOutLangButtonMessage.class,
        LurkerBookOriginsGuiButtonMessage.class,
        LurkerBookOriginsGuiOutLangButtonMessage.class,
        LurkerBookRavagersGuiButtonMessage.class,
        LurkerBookRavagersGuiOutLangButtonMessage.class,
        LurkerBookSculkGuiButtonMessage.class,
        LurkerBookSculkGuiOutLangButtonMessage.class,
        LurkerBookVoidGuiButtonMessage.class,
        LurkerBookVoidGuiOutLangButtonMessage.class,
        LurkerBookWardenGuiButtonMessage.class,
        LurkerBookWardenGuiOutLangButtonMessage.class,
        LurkerBookWitherGuiButtonMessage.class,
        LurkerBookWitherGuiOutLangButtonMessage.class,
        OutcastPageApalloGuiButtonMessage.class,
        OutcastPageBasiliskGuiButtonMessage.class,
        OutcastPageCeresGuiButtonMessage.class,
        OutcastPageDiogenesGuiButtonMessage.class,
        OutcastPageEnosGuiButtonMessage.class
})
public abstract class BookAndPageButtonMessagesMixin {
    @Inject(method = "handleButtonAction", at = @At("HEAD"), cancellable = true, remap = false)
    private static void midnightlurkerbugfix$validateBookOrPageMenu(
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
        if (MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_CORE_AND_NETWORK, true)
                && !CoreFixHelper.isValidBookOrPageMenuPlayer(entity)) {
            ci.cancel();
        }
    }
}
