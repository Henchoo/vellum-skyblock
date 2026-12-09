package dev.celestia.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.celestia.chattabs.ChatChannel;
import dev.celestia.client.SkyBlockChatTabs;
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
    @Unique private static final String celestia$SUBMIT =
            "Lnet/minecraft/client/gui/screens/ChatScreen;handleChatInput(Ljava/lang/String;Z)V";

    @Shadow protected EditBox input;
    @Shadow private ChatComponent.DisplayMode displayMode;
    @Shadow public abstract String normalizeChatMessage(String text);

    @Unique private final Map<ChatChannel, Button> celestia$tabs = new EnumMap<>(ChatChannel.class);
    @Unique private final Map<ChatChannel, String> celestia$drafts = new EnumMap<>(ChatChannel.class);
    @Unique private int celestia$session;
    @Unique private boolean celestia$openedWithTabs;
    @Unique private String celestia$notice = "";

    protected ChatTabsScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void celestia$buildTabs(CallbackInfo ci) {
        SkyBlockChatTabs.update(minecraft);
        boolean firstInit = celestia$tabs.isEmpty();
        celestia$tabs.clear();
        if (firstInit) {
            celestia$session = SkyBlockChatTabs.session();
            celestia$openedWithTabs = displayMode.foreground && SkyBlockChatTabs.enabled();
        }
        if (!displayMode.foreground) return;

        int x = 2;
        int tabWidth = Math.clamp((width - 10) / ChatChannel.values().length, 1, 48);
        for (ChatChannel channel : ChatChannel.values()) {
            Button button = addRenderableWidget(Button.builder(Component.literal(channel.label()),
                    ignored -> celestia$select(channel)).bounds(x, height - 43, tabWidth, 14).build());
            celestia$tabs.put(channel, button);
            x += tabWidth + 2;
        }
        celestia$updateButtons();
    }

    @Unique
    private boolean celestia$active() {
        return displayMode.foreground && SkyBlockChatTabs.enabled() && celestia$session == SkyBlockChatTabs.session();
    }

    @Unique
    private void celestia$updateButtons() {
        if (!celestia$openedWithTabs && displayMode.foreground && SkyBlockChatTabs.enabled()) {
            celestia$session = SkyBlockChatTabs.session();
            celestia$openedWithTabs = true;
        }
        if (celestia$active()) SkyBlockChatTabs.markSelectedRead();
        for (var entry : celestia$tabs.entrySet()) {
            entry.getValue().visible = celestia$active();
            entry.getValue().active = celestia$active() && entry.getKey() != SkyBlockChatTabs.selected();
        }
    }

    @Unique
    private void celestia$select(ChatChannel channel) {
        SkyBlockChatTabs.update(minecraft);
        if (!celestia$active()) return;
        celestia$drafts.put(SkyBlockChatTabs.selected(), input.getValue());
        SkyBlockChatTabs.select(minecraft, channel);
        input.setValue(celestia$drafts.getOrDefault(channel, ""));
        setFocused(input);
        celestia$notice = "";
        celestia$updateButtons();
    }

    @Inject(method = "mouseClicked", at = @At("RETURN"))
    private void celestia$focusInput(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> ci) {
        if (getFocused() instanceof Button button && celestia$tabs.containsValue(button)) setFocused(input);
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void celestia$drawDestination(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                                       float delta, CallbackInfo ci) {
        celestia$updateButtons();
        String label = celestia$notice;
        if (label.isEmpty() && celestia$active() && SkyBlockChatTabs.selected() == ChatChannel.PRIVATE) {
            String recipient = SkyBlockChatTabs.recipient();
            label = recipient.isEmpty() ? "Set recipient: /msg PlayerName" : "To " + recipient + "  ·  /msg to change";
        }
        if (label.isEmpty()) return;
        String visible = font.plainSubstrByWidth(label, Math.max(0, width - 8));
        graphics.fill(2, height - 55, font.width(visible) + 8, height - 44, 0xCC101018);
        graphics.text(font, visible, 5, height - 54, 0xFFFFFFFF);
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void celestia$drawUnreadBorders(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                                          float delta, CallbackInfo ci) {
        for (var entry : celestia$tabs.entrySet()) {
            Button button = entry.getValue();
            if (button.visible && SkyBlockChatTabs.unread(entry.getKey())) {
                graphics.outline(button.getX(), button.getY(), button.getWidth(), button.getHeight(),
                        SkyBlockChatTabs.UNREAD_COLOR);
            }
        }
    }

    @Inject(method = "removed", at = @At("TAIL"))
    private void celestia$clearNewMessageMarker(CallbackInfo ci) {
        if (celestia$active()) SkyBlockChatTabs.clearNewMessageMarker();
    }

    @Inject(method = "keyPressed", at = @At(value = "INVOKE", target = celestia$SUBMIT), cancellable = true)
    private void celestia$validateDestination(KeyEvent event, CallbackInfoReturnable<Boolean> ci) {
        SkyBlockChatTabs.update(minecraft);
        if (celestia$openedWithTabs && !celestia$active()) {
            celestia$notice = "Reopen chat to switch servers or modes";
            ci.setReturnValue(true);
            return;
        }
        if (!celestia$active() || SkyBlockChatTabs.selected() == ChatChannel.ALL) return;

        String text = normalizeChatMessage(input.getValue());
        ChatChannel channel = SkyBlockChatTabs.selected();
        String recipient = SkyBlockChatTabs.recipient();
        if (channel == ChatChannel.PRIVATE && text.startsWith("/msg ")
                && ChatChannel.isUsername(text.substring("/msg ".length()))) {
            SkyBlockChatTabs.setRecipient(text.substring("/msg ".length()));
            input.setValue("");
            celestia$notice = "";
            ci.setReturnValue(true);
        } else if (!text.isEmpty() && !text.startsWith("/")) {
            if (channel == ChatChannel.PRIVATE && recipient.isEmpty()) {
                celestia$notice = "Choose a recipient with /msg PlayerName";
                ci.setReturnValue(true);
            } else if (minecraft.player == null || !minecraft.player.chatAbilities().canSendCommands()) {
                celestia$notice = "Chat commands are unavailable";
                ci.setReturnValue(true);
            } else {
                String routed = channel.prefix(recipient) + text;
                if (!StringUtil.trimChatMessage(routed).equals(routed)) {
                    celestia$notice = "Message is too long for " + channel.label() + " chat";
                    ci.setReturnValue(true);
                }
            }
        }
    }

    @ModifyExpressionValue(method = "removed", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/ChatScreen;shouldDiscardDraft()Z"))
    private boolean celestia$discardStaleDraft(boolean vanilla) {
        return vanilla || (celestia$openedWithTabs && !celestia$active());
    }

    @ModifyArg(method = "keyPressed", at = @At(value = "INVOKE", target = celestia$SUBMIT), index = 0)
    private String celestia$routeChat(String original) {
        if (!celestia$active() || SkyBlockChatTabs.selected() == ChatChannel.ALL) return original;
        String text = normalizeChatMessage(original);
        if (text.isEmpty() || text.startsWith("/")) return original;
        return SkyBlockChatTabs.selected().prefix(SkyBlockChatTabs.recipient()) + text;
    }
}
