package dev.celestia.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.celestia.chatcopy.ChatCopyOption;
import dev.celestia.chatcopy.ChatMessageHitTest;
import dev.celestia.chatcopy.ChatRenderPosition;
import dev.celestia.client.SkyBlockChatTabs;
import dev.celestia.client.CelestiaKeybind;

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
    private int celestia$renderedBottom;

    @Unique
    private float celestia$renderedScale;

    @Unique
    private int celestia$renderedWidth;

    @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;IILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;)V",
            at = @At(value = "INVOKE", ordinal = 0,
                    target = "Lnet/minecraft/client/gui/components/ChatComponent;forEachLine(Lnet/minecraft/client/gui/components/ChatComponent$AlphaCalculator;Lnet/minecraft/client/gui/components/ChatComponent$LineConsumer;)I"))
    private void celestia$captureRenderPosition(CallbackInfo callback,
            @Local(argsOnly = true) ChatComponent.DisplayMode mode,
            @Local(index = 9) float scale, @Local(index = 10) int width, @Local(index = 11) int bottom) {
        if (mode.foreground) {
            celestia$renderedScale = scale;
            celestia$renderedBottom = bottom;
            celestia$renderedWidth = width;
        }
    }

    @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;IIILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;Z)V",
            at = @At(value = "INVOKE", target = "Lorg/joml/Matrix3x2fStack;popMatrix()Lorg/joml/Matrix3x2fStack;"))
    private void celestia$drawNewMessageMarker(GuiGraphicsExtractor graphics, Font font, int ticks, int mouseX,
                                            int mouseY, ChatComponent.DisplayMode mode, boolean insertionClick,
                                            CallbackInfo ci) {
        if (!mode.foreground || !SkyBlockChatTabs.enabled()) return;
        GuiMessage marker = SkyBlockChatTabs.newMessageMarker();
        if (marker == null) return;

        ChatComponent chat = (ChatComponent) (Object) this;
        ChatComponentAccessor access = (ChatComponentAccessor) this;
        var lines = access.celestia$getTrimmedMessages();
        int scroll = access.celestia$getChatScrollbarPos();
        int end = Math.min(scroll + chat.getLinesPerPage(), lines.size());
        for (int index = scroll; index < end; index++) {
            if (lines.get(index).parent() != marker) continue;
            // Wrapped rows are stored bottom-first. Only draw on the top row of the message.
            if (index + 1 < lines.size() && lines.get(index + 1).parent() == marker) continue;
            int top = celestia$renderedBottom - (index - scroll + 1) * access.celestia$getLineHeight();
            graphics.fill(-4, top, celestia$renderedWidth + 8, top + 1, SkyBlockChatTabs.UNREAD_COLOR);
            break;
        }
    }

    @Override
    public int celestia$getRenderedBottom() {
        return celestia$renderedBottom;
    }

    @Override
    public int celestia$getRenderedWidth() {
        return celestia$renderedWidth;
    }

    @Override
    public float celestia$getRenderedScale() {
        return celestia$renderedScale;
    }

    @ModifyExpressionValue(method = "lambda$extractRenderState$1", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/util/ARGB;black(F)I"))
    private static int celestia$highlightHoveredMessage(int background, @Local(argsOnly = true) GuiMessage.Line line) {
        Minecraft client = Minecraft.getInstance();
        ChatComponent chat = client.gui.hud.getChat();
        if (!chat.isChatFocused() || !ChatCopyOption.CHAT.enabled()
                || !CelestiaKeybind.CHAT_TIMESTAMP.showTimestamp(client)) {
            return background;
        }

        var window = client.getWindow();
        GuiMessage.Line hovered = ChatMessageHitTest.findLine(chat,
                client.mouseHandler.getScaledXPos(window), client.mouseHandler.getScaledYPos(window));
        return ChatMessageHitTest.sameCopyTarget(line, hovered, ChatCopyOption.COPY_SINGLE_LINE.enabled())
                ? 0xC0365678 : background;
    }
}
