package dev.vellum.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.vellum.chattabs.ChatChannel;
import dev.vellum.client.SkyBlockChatTabs;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChatScreen.class)
abstract class ChatTabsScreenMixin extends Screen {
    @Unique private static final String vellum$SUBMIT =
            "Lnet/minecraft/client/gui/screens/ChatScreen;handleChatInput(Ljava/lang/String;Z)V";

    @Shadow protected EditBox input;
    @Shadow private ChatComponent.DisplayMode displayMode;
    @Shadow public abstract String normalizeChatMessage(String text);

    @Unique private final Map<ChatChannel, Button> vellum$tabs = new EnumMap<>(ChatChannel.class);
    @Unique private final Map<ChatChannel, String> vellum$drafts = new EnumMap<>(ChatChannel.class);
    @Unique private int vellum$session;
    @Unique private boolean vellum$openedWithTabs;
    @Unique private String vellum$notice = "";

    protected ChatTabsScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void vellum$buildTabs(CallbackInfo ci) {
        SkyBlockChatTabs.update(minecraft);
        boolean firstInit = vellum$tabs.isEmpty();
        vellum$tabs.clear();
        if (firstInit) {
            vellum$session = SkyBlockChatTabs.session();
            vellum$openedWithTabs = displayMode.foreground && SkyBlockChatTabs.enabled();
        }
        if (!displayMode.foreground) return;

        int x = 2;
        int tabWidth = Math.clamp((width - 10) / ChatChannel.values().length, 1, 48);
        for (ChatChannel channel : ChatChannel.values()) {
            Button button = addRenderableWidget(Button.builder(Component.literal(channel.label()),
                    ignored -> vellum$select(channel)).bounds(x, height - 43, tabWidth, 14).build());
            vellum$tabs.put(channel, button);
            x += tabWidth + 2;
        }
        vellum$updateButtons();
    }

    @Unique
    private boolean vellum$active() {
        return displayMode.foreground && SkyBlockChatTabs.enabled() && vellum$session == SkyBlockChatTabs.session();
    }

    @Unique
    private void vellum$updateButtons() {
        if (!vellum$openedWithTabs && displayMode.foreground && SkyBlockChatTabs.enabled()) {
            vellum$session = SkyBlockChatTabs.session();
            vellum$openedWithTabs = true;
        }
        if (vellum$active()) SkyBlockChatTabs.markSelectedRead();
        for (var entry : vellum$tabs.entrySet()) {
            entry.getValue().visible = vellum$active();
            entry.getValue().active = vellum$active() && entry.getKey() != SkyBlockChatTabs.selected();
        }
    }

    @Unique
    private void vellum$select(ChatChannel channel) {
        SkyBlockChatTabs.update(minecraft);
        if (!vellum$active()) return;
        vellum$drafts.put(SkyBlockChatTabs.selected(), input.getValue());
        SkyBlockChatTabs.select(minecraft, channel);
        input.setValue(vellum$drafts.getOrDefault(channel, ""));
        setFocused(input);
        vellum$notice = "";
        vellum$updateButtons();
    }

    @Inject(method = "mouseClicked", at = @At("RETURN"))
    private void vellum$focusInput(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> ci) {
        if (getFocused() instanceof Button button && vellum$tabs.containsValue(button)) setFocused(input);
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void vellum$drawDestination(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                                       float delta, CallbackInfo ci) {
        vellum$updateButtons();
        String label = vellum$notice;
        if (label.isEmpty() && vellum$active() && SkyBlockChatTabs.selected() == ChatChannel.PRIVATE) {
            String recipient = SkyBlockChatTabs.recipient();
            label = recipient.isEmpty() ? "Set recipient: /msg PlayerName" : "To " + recipient + "  ·  /msg to change";
        }
        if (label.isEmpty()) return;
        String visible = font.plainSubstrByWidth(label, Math.max(0, width - 8));
        graphics.fill(2, height - 55, font.width(visible) + 8, height - 44, 0xCC101018);
        graphics.text(font, visible, 5, height - 54, 0xFFFFFFFF);
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void vellum$drawUnreadBorders(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                                          float delta, CallbackInfo ci) {
        for (var entry : vellum$tabs.entrySet()) {
            Button button = entry.getValue();
            if (button.visible && SkyBlockChatTabs.unread(entry.getKey())) {
                graphics.outline(button.getX(), button.getY(), button.getWidth(), button.getHeight(),
                        SkyBlockChatTabs.UNREAD_COLOR);
            }
        }
    }

    @Inject(method = "removed", at = @At("TAIL"))
    private void vellum$clearNewMessageMarker(CallbackInfo ci) {
        if (vellum$active()) SkyBlockChatTabs.clearNewMessageMarker();
    }

    @Inject(method = "keyPressed", at = @At(value = "INVOKE", target = vellum$SUBMIT), cancellable = true)
    private void vellum$validateDestination(KeyEvent event, CallbackInfoReturnable<Boolean> ci) {
        SkyBlockChatTabs.update(minecraft);
        if (vellum$openedWithTabs && !vellum$active()) {
            vellum$notice = "Reopen chat to switch servers or modes";
            ci.setReturnValue(true);
            return;
        }
        if (!vellum$active() || SkyBlockChatTabs.selected() == ChatChannel.ALL) return;

        String text = normalizeChatMessage(input.getValue());
        ChatChannel channel = SkyBlockChatTabs.selected();
        String recipient = SkyBlockChatTabs.recipient();
        if (channel == ChatChannel.PRIVATE && text.startsWith("/msg ")
                && ChatChannel.isUsername(text.substring("/msg ".length()))) {
            SkyBlockChatTabs.setRecipient(text.substring("/msg ".length()));
            input.setValue("");
            vellum$notice = "";
            ci.setReturnValue(true);
        } else if (!text.isEmpty() && !text.startsWith("/")) {
            if (channel == ChatChannel.PRIVATE && recipient.isEmpty()) {
                vellum$notice = "Choose a recipient with /msg PlayerName";
                ci.setReturnValue(true);
            } else if (minecraft.player == null || !minecraft.player.chatAbilities().canSendCommands()) {
                vellum$notice = "Chat commands are unavailable";
                ci.setReturnValue(true);
            } else {
                String routed = channel.prefix(recipient) + text;
                if (!StringUtil.trimChatMessage(routed).equals(routed)) {
                    vellum$notice = "Message is too long for " + channel.label() + " chat";
                    ci.setReturnValue(true);
                }
            }
        }
    }

    @ModifyExpressionValue(method = "removed", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/ChatScreen;shouldDiscardDraft()Z"))
    private boolean vellum$discardStaleDraft(boolean vanilla) {
        return vanilla || (vellum$openedWithTabs && !vellum$active());
    }

    @ModifyArg(method = "keyPressed", at = @At(value = "INVOKE", target = vellum$SUBMIT), index = 0)
    private String vellum$routeChat(String original) {
        if (!vellum$active() || SkyBlockChatTabs.selected() == ChatChannel.ALL) return original;
        String text = normalizeChatMessage(original);
        if (text.isEmpty() || text.startsWith("/")) return original;
        return SkyBlockChatTabs.selected().prefix(SkyBlockChatTabs.recipient()) + text;
    }
}
