package dev.celestia.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dev.celestia.chatcopy.ChatClipboardText;
import net.minecraft.client.gui.components.ComponentRenderUtils;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(ComponentRenderUtils.class)
abstract class ComponentRenderUtilsMixin {
    @ModifyArg(method = "lambda$wrapComponents$1", at = @At(value = "INVOKE",
            target = "Ljava/util/List;add(Ljava/lang/Object;)Z"))
    private static Object celestia$keepLogicalText(Object rendered, @Local(argsOnly = true) FormattedText logical) {
        // Preserve the line before visual reordering and the wrap indent are applied.
        return new ChatClipboardText.CopyableLine((FormattedCharSequence) rendered, logical);
    }
}
