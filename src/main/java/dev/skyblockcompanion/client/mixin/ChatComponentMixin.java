package dev.skyblockcompanion.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.skyblockcompanion.chatcopy.ChatCopyOption;
import dev.skyblockcompanion.chatcopy.ChatMessageHitTest;
import dev.skyblockcompanion.chatcopy.ChatRenderPosition;
import dev.skyblockcompanion.client.SkyBlockCompanionClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatComponent.class)
abstract class ChatComponentMixin implements ChatRenderPosition {
    @Unique
    private int vellum$renderedBottom;

    @Unique
    private float vellum$renderedScale;

    @Unique
    private int vellum$renderedWidth;

    @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;IILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;)V",
            at = @At(value = "INVOKE", ordinal = 0,
                    target = "Lnet/minecraft/client/gui/components/ChatComponent;forEachLine(Lnet/minecraft/client/gui/components/ChatComponent$AlphaCalculator;Lnet/minecraft/client/gui/components/ChatComponent$LineConsumer;)I"))
    private void vellum$captureRenderPosition(CallbackInfo callback,
            @Local(argsOnly = true) ChatComponent.DisplayMode mode,
            @Local(index = 9) float scale, @Local(index = 10) int width, @Local(index = 11) int bottom) {
        if (mode.foreground) {
            vellum$renderedScale = scale;
            vellum$renderedBottom = bottom;
            vellum$renderedWidth = width;
        }
    }

    @Override
    public int vellum$getRenderedBottom() {
        return vellum$renderedBottom;
    }

    @Override
    public int vellum$getRenderedWidth() {
        return vellum$renderedWidth;
    }

    @Override
    public float vellum$getRenderedScale() {
        return vellum$renderedScale;
    }

    @ModifyExpressionValue(method = "lambda$extractRenderState$1", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/util/ARGB;black(F)I"))
    private static int vellum$highlightHoveredMessage(int background, @Local(argsOnly = true) GuiMessage.Line line) {
        Minecraft client = Minecraft.getInstance();
        ChatComponent chat = client.gui.hud.getChat();
        if (!chat.isChatFocused() || !client.hasControlDown() || client.hasShiftDown() || client.hasAltDown()
                || SkyBlockCompanionClient.chatCopySettings().get(ChatCopyOption.CTRL_CLICK_COPY) == 0) {
            return background;
        }

        var window = client.getWindow();
        GuiMessage hovered = ChatMessageHitTest.find(chat,
                client.mouseHandler.getScaledXPos(window), client.mouseHandler.getScaledYPos(window));
        // Wrapped lines share the same parent, so all visible rows of the message get the same tint.
        return hovered == line.parent() ? 0xC0365678 : background;
    }
}
