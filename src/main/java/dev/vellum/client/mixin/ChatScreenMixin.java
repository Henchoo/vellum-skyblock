package dev.vellum.client.mixin;

import dev.vellum.chatcopy.ChatClipboardText;
import dev.vellum.chatcopy.ChatCopyOption;
import dev.vellum.chatcopy.ChatMessageHitTest;
import dev.vellum.client.VellumKeybind;

import dev.vellum.chat.ChatTimestamp;
import java.time.Instant;
import java.time.ZoneId;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChatScreen.class)
abstract class ChatScreenMixin extends Screen {
    @Shadow
    private ChatComponent.DisplayMode displayMode;
    @Shadow protected EditBox input;

    @Unique
    private GuiMessage.Line vellum$previousCopyClick;
    @Unique private GuiMessage.Line vellum$previousCopyKeyLine;
    @Unique private long vellum$previousCopyKeyTime;
    @Unique private boolean vellum$copyKeyHeld;
    @Unique private int vellum$copyKeyCodepoint;

    protected ChatScreenMixin(Component title) {
        super(title);
    }

    @Unique
    private static String vellum$timeLabel(GuiMessage message) {
        Instant time = ChatTimestamp.time(message);
        return time == null ? null : ChatTimestamp.format(time, ChatCopyOption.CLOCK_TIME.enabled(),
                Instant.now(), ZoneId.systemDefault());
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void vellum$hoverTime(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        Minecraft client = Minecraft.getInstance();
        if (!displayMode.foreground || !ChatCopyOption.CHAT.enabled()
                || !VellumKeybind.CHAT_TIMESTAMP.showTimestamp(client)) return;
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
        var previous = vellum$previousCopyClick;
        vellum$previousCopyClick = null;
        var binding = VellumKeybind.CHAT_COPY.mapping();
        if (!binding.matchesMouse(event)
                || binding.isDefault() && (event.hasShiftDown() || event.hasAltDown()) || !displayMode.foreground
                || !ChatCopyOption.CTRL_CLICK_COPY.enabled()) {
            return;
        }

        Minecraft client = Minecraft.getInstance();
        var line = ChatMessageHitTest.findLine(client.gui.hud.getChat(), event.x(), event.y());
        if (line != null) {
            boolean singleLine = ChatCopyOption.COPY_SINGLE_LINE.enabled();
            boolean includeTimestamp = doubleClick && vellum$sameCopyTarget(line, previous, singleLine);
            if (!includeTimestamp) {
                vellum$previousCopyClick = line;
            }
            vellum$copy(client, line, singleLine, includeTimestamp);
            callback.setReturnValue(true);
        }
    }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void vellum$copyWithKey(KeyEvent event, CallbackInfoReturnable<Boolean> ci) {
        if (!displayMode.foreground || getFocused() != input || !ChatCopyOption.CTRL_CLICK_COPY.enabled()
                || !VellumKeybind.CHAT_COPY.mapping().matches(event)) return;
        if (vellum$copyKeyHeld) {
            ci.setReturnValue(true);
            return;
        }
        var client = Minecraft.getInstance();
        var window = client.getWindow();
        var hovered = ChatMessageHitTest.findLine(client.gui.hud.getChat(),
                client.mouseHandler.getScaledXPos(window), client.mouseHandler.getScaledYPos(window));
        if (hovered == null) return;
        long now = System.nanoTime();
        boolean singleLine = ChatCopyOption.COPY_SINGLE_LINE.enabled();
        boolean includeTimestamp = vellum$sameCopyTarget(hovered, vellum$previousCopyKeyLine, singleLine)
                && now - vellum$previousCopyKeyTime <= 250_000_000L;
        vellum$previousCopyKeyLine = includeTimestamp ? null : hovered;
        vellum$previousCopyKeyTime = now;
        vellum$copyKeyHeld = true;
        vellum$copyKeyCodepoint = event.keycode();
        vellum$copy(client, hovered, singleLine, includeTimestamp);
        ci.setReturnValue(true);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        // SDL delivers text input separately from the key press that triggered the shortcut.
        if (vellum$copyKeyHeld
                && Character.toLowerCase(event.codepoint()) == Character.toLowerCase(vellum$copyKeyCodepoint)) return true;
        return super.charTyped(event);
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        if (vellum$copyKeyHeld && VellumKeybind.CHAT_COPY.mapping().matches(event)) {
            vellum$copyKeyHeld = false;
            return true;
        }
        return super.keyReleased(event);
    }

    @Inject(method = "removed", at = @At("TAIL"))
    private void vellum$clearCopyGesture(CallbackInfo ci) {
        vellum$previousCopyClick = null;
        vellum$previousCopyKeyLine = null;
        vellum$copyKeyHeld = false;
    }

    @Unique
    private static boolean vellum$sameCopyTarget(GuiMessage.Line line, GuiMessage.Line previous, boolean singleLine) {
        return singleLine ? line == previous : previous != null && line.parent() == previous.parent();
    }

    @Unique
    private static void vellum$copy(Minecraft client, GuiMessage.Line line, boolean singleLine, boolean includeTimestamp) {
        String text = singleLine ? ChatClipboardText.fromLine(line.content())
                : ChatClipboardText.fromMessage(line.parent().content());
        String label = includeTimestamp ? vellum$timeLabel(line.parent()) : null;
        client.keyboardHandler.setClipboard(label == null ? text : "[" + label + "] " + text);
    }
}
