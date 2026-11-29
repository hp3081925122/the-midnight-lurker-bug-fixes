package com.hp.midnightlurkerbugfix.mixin.procedures;

import com.hp.midnightlurkerbugfix.helper.ProcFixHelper;
import java.text.DecimalFormat;
import net.mcreator.midnightlurker.procedures.LurkerBookBackwardButtonProcedure;
import net.mcreator.midnightlurker.procedures.LurkerBookForwardButtonProcedure;
import net.mcreator.midnightlurker.procedures.LurkerBookGuiOutLangThisGUIIsOpenedProcedure;
import net.mcreator.midnightlurker.procedures.LurkerBookRightclickedProcedure;
import net.mcreator.midnightlurker.procedures.MidnightLurkerInsomniaOnEntityTickUpdateProcedure;
import net.mcreator.midnightlurker.procedures.OutcastPageApalloGuiThisGUIIsOpenedProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 修复书本翻页/打开与失眠潜伏者过程中 DecimalFormat 受系统默认 Locale 影响输出逗号小数，
 * 导致 Double.parseDouble 抛异常归零或 Brigadier /playsound 命令语法崩溃的问题。
 */
@Mixin(value = {
        LurkerBookBackwardButtonProcedure.class,
        LurkerBookForwardButtonProcedure.class,
        LurkerBookGuiOutLangThisGUIIsOpenedProcedure.class,
        LurkerBookRightclickedProcedure.class,
        OutcastPageApalloGuiThisGUIIsOpenedProcedure.class,
        MidnightLurkerInsomniaOnEntityTickUpdateProcedure.class
}, remap = false)
public abstract class DecimalFormatLocaleFixMixin {
    @Redirect(
            method = "execute",
            at = @At(
                    value = "INVOKE",
                    target = "Ljava/text/DecimalFormat;format(D)Ljava/lang/String;"
            ),
            remap = false
    )
    private static String mlbf$formatWithRootLocale(DecimalFormat formatter, double value) {
        return ProcFixHelper.formatDoubleRootLocale(value);
    }
}
