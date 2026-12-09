package dev.celestia.client.mixin;

import dev.celestia.chatcopy.ChatClipboardText;
import dev.celestia.chatcopy.ChatCopyOption;
import dev.celestia.chatcopy.ChatMessageHitTest;
import dev.celestia.client.CelestiaKeybind;

import dev.celestia.chat.ChatTimestamp;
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
    private GuiMessage.Line celestia$previousCopyClick;
    @Unique private GuiMessage.Line celestia$previousCopyKeyLine;
    @Unique private long celestia$previousCopyKeyTime;
    @Unique private boolean celestia$copyKeyHeld;
    @Unique private int celestia$copyKeyCodepoint;

    protected ChatScreenMixin(Component title) {
        super(title);
    }

    @Unique
    private static String celestia$timeLabel(GuiMessage message) {
        Instant time = ChatTimestamp.time(message);
        return time == null ? null : ChatTimestamp.format(time, ChatCopyOption.CLOCK_TIME.enabled(),
                Instant.now(), ZoneId.systemDefault());
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void celestia$hoverTime(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        Minecraft client = Minecraft.getInstance();
        if (!displayMode.foreground || !ChatCopyOption.CHAT.enabled()
                || !CelestiaKeybind.CHAT_TIMESTAMP.showTimestamp(client)) return;
        var window = client.getWindow();
        GuiMessage hovered = ChatMessageHitTest.find(client.gui.hud.getChat(),
                client.mouseHandler.getScaledXPos(window), client.mouseHandler.getScaledYPos(window));
        if (hovered == null) return;
        String label = celestia$timeLabel(hovered);
        if (label != null) graphics.setTooltipForNextFrame(Component.literal(label), mouseX, mouseY);
    }

    @Inject(method = "mouseClicked", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/input/MouseButtonEvent;button()I"), cancellable = true)
    private void celestia$copyChatMessage(MouseButtonEvent event, boolean doubleClick,
                                        CallbackInfoReturnable<Boolean> callback) {
        var previous = celestia$previousCopyClick;
        celestia$previousCopyClick = null;
        var binding = CelestiaKeybind.CHAT_COPY.mapping();
        if (!binding.matchesMouse(event)
                || binding.isDefault() && (event.hasShiftDown() || event.hasAltDown()) || !displayMode.foreground
                || !ChatCopyOption.CTRL_CLICK_COPY.enabled()) {
            return;
        }

        Minecraft client = Minecraft.getInstance();
        var line = ChatMessageHitTest.findLine(client.gui.hud.getChat(), event.x(), event.y());
        if (line != null) {
            boolean singleLine = ChatCopyOption.COPY_SINGLE_LINE.enabled();
            boolean includeTimestamp = doubleClick && ChatMessageHitTest.sameCopyTarget(line, previous, singleLine);
            if (!includeTimestamp) {
                celestia$previousCopyClick = line;
            }
            celestia$copy(client, line, singleLine, includeTimestamp);
            callback.setReturnValue(true);
        }
    }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void celestia$copyWithKey(KeyEvent event, CallbackInfoReturnable<Boolean> ci) {
        if (!displayMode.foreground || getFocused() != input || !ChatCopyOption.CTRL_CLICK_COPY.enabled()
                || !CelestiaKeybind.CHAT_COPY.mapping().matches(event)) return;
        if (celestia$copyKeyHeld) {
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
        boolean includeTimestamp = ChatMessageHitTest.sameCopyTarget(hovered, celestia$previousCopyKeyLine, singleLine)
                && now - celestia$previousCopyKeyTime <= 250_000_000L;
        celestia$previousCopyKeyLine = includeTimestamp ? null : hovered;
        celestia$previousCopyKeyTime = now;
        celestia$copyKeyHeld = true;
        celestia$copyKeyCodepoint = event.keycode();
        celestia$copy(client, hovered, singleLine, includeTimestamp);
        ci.setReturnValue(true);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        // SDL delivers text input separately from the key press that triggered the shortcut.
        if (celestia$copyKeyHeld
                && Character.toLowerCase(event.codepoint()) == Character.toLowerCase(celestia$copyKeyCodepoint)) return true;
        return super.charTyped(event);
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        if (celestia$copyKeyHeld && CelestiaKeybind.CHAT_COPY.mapping().matches(event)) {
            celestia$copyKeyHeld = false;
            return true;
        }
        return super.keyReleased(event);
    }

    @Inject(method = "removed", at = @At("TAIL"))
    private void celestia$clearCopyGesture(CallbackInfo ci) {
        celestia$previousCopyClick = null;
        celestia$previousCopyKeyLine = null;
        celestia$copyKeyHeld = false;
    }

    @Unique
    private static void celestia$copy(Minecraft client, GuiMessage.Line line, boolean singleLine, boolean includeTimestamp) {
        String text = singleLine ? ChatClipboardText.fromLine(line.content())
                : ChatClipboardText.fromMessage(line.parent().content());
        String label = includeTimestamp ? celestia$timeLabel(line.parent()) : null;
        client.keyboardHandler.setClipboard(label == null ? text : "[" + label + "] " + text);
    }
}
