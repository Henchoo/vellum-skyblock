package dev.vellum.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.vellum.chatcopy.ChatCopyOption;
import dev.vellum.chatcopy.ChatMessageHitTest;
import dev.vellum.chatcopy.ChatRenderPosition;
import dev.vellum.client.SkyBlockChatTabs;
import dev.vellum.client.VellumKeybind;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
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

    @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;IIILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;Z)V",
            at = @At(value = "INVOKE", target = "Lorg/joml/Matrix3x2fStack;popMatrix()Lorg/joml/Matrix3x2fStack;"))
    private void vellum$drawNewMessageMarker(GuiGraphicsExtractor graphics, Font font, int ticks, int mouseX,
                                            int mouseY, ChatComponent.DisplayMode mode, boolean insertionClick,
                                            CallbackInfo ci) {
        if (!mode.foreground || !SkyBlockChatTabs.enabled()) return;
        GuiMessage marker = SkyBlockChatTabs.newMessageMarker();
        if (marker == null) return;

        ChatComponent chat = (ChatComponent) (Object) this;
        ChatComponentAccessor access = (ChatComponentAccessor) this;
        var lines = access.vellum$getTrimmedMessages();
        int scroll = access.vellum$getChatScrollbarPos();
        int end = Math.min(scroll + chat.getLinesPerPage(), lines.size());
        for (int index = scroll; index < end; index++) {
            if (lines.get(index).parent() != marker) continue;
            // Wrapped rows are stored bottom-first. Only draw on the top row of the message.
            if (index + 1 < lines.size() && lines.get(index + 1).parent() == marker) continue;
            int top = vellum$renderedBottom - (index - scroll + 1) * access.vellum$getLineHeight();
            graphics.fill(-4, top, vellum$renderedWidth + 8, top + 1, SkyBlockChatTabs.UNREAD_COLOR);
            break;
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
        if (!chat.isChatFocused() || !ChatCopyOption.CHAT.enabled()
                || !VellumKeybind.CHAT_TIMESTAMP.showTimestamp(client)) {
            return background;
        }

        var window = client.getWindow();
        GuiMessage hovered = ChatMessageHitTest.find(chat,
                client.mouseHandler.getScaledXPos(window), client.mouseHandler.getScaledYPos(window));
        // Wrapped lines share the same parent, so all visible rows of the message get the same tint.
        return hovered == line.parent() ? 0xC0365678 : background;
    }
}
