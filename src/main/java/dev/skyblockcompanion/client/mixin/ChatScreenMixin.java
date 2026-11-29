package dev.skyblockcompanion.client.mixin;

import dev.skyblockcompanion.chatcopy.ChatClipboardText;
import dev.skyblockcompanion.chatcopy.ChatCopyOption;
import dev.skyblockcompanion.chatcopy.ChatMessageHitTest;
import dev.skyblockcompanion.client.SkyBlockCompanionClient;
import dev.skyblockcompanion.chat.ChatTimestamp;
import java.time.Instant;
import java.time.ZoneId;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChatScreen.class)
abstract class ChatScreenMixin {
    @Shadow
    private ChatComponent.DisplayMode displayMode;

    @Unique
    private static String vellum$timeLabel(GuiMessage message) {
        Instant time = ChatTimestamp.time(message);
        return time == null ? null : ChatTimestamp.format(time, ChatCopyOption.CLOCK_TIME.enabled(),
                Instant.now(), ZoneId.systemDefault());
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void vellum$hoverTime(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        Minecraft client = Minecraft.getInstance();
        if (!displayMode.foreground || !client.hasControlDown() || client.hasAltDown() || client.hasShiftDown()
                || !ChatCopyOption.CTRL_CLICK_COPY.enabled()) return;
        var window = client.getWindow();
        GuiMessage hovered = ChatMessageHitTest.find(client.gui.hud.getChat(),
                client.mouseHandler.getScaledXPos(window), client.mouseHandler.getScaledYPos(window));
        if (hovered == null) return;
        String label = vellum$timeLabel(hovered);
        if (label != null) graphics.setTooltipForNextFrame(Component.literal(label), mouseX, mouseY);
    }

    @Inject(method = "mouseClicked", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/input/MouseButtonEvent;button()I"), cancellable = true)
    private void vellum$copyChatMessage(MouseButtonEvent event, boolean doubleClick,
                                        CallbackInfoReturnable<Boolean> callback) {
        if (event.button() != GLFW.GLFW_MOUSE_BUTTON_RIGHT || !event.hasControlDown()
                || event.hasShiftDown() || event.hasAltDown() || !displayMode.foreground
                || SkyBlockCompanionClient.chatCopySettings().get(ChatCopyOption.CTRL_CLICK_COPY) == 0) {
            return;
        }

        Minecraft client = Minecraft.getInstance();
        GuiMessage message = ChatMessageHitTest.find(client.gui.hud.getChat(), event.x(), event.y());
        if (message != null) {
            String text = ChatClipboardText.fromMessage(message.content());
            String label = ChatCopyOption.COPY_TIMESTAMP.enabled() ? vellum$timeLabel(message) : null;
            client.keyboardHandler.setClipboard(label == null ? text : "[" + label + "] " + text);
            callback.setReturnValue(true);
        }
    }
}
