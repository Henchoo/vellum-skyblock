package dev.vellum.client.mixin;

import dev.vellum.chatcopy.ChatCopyOption;
import dev.vellum.chattabs.ChatChannel;
import dev.vellum.client.SkyBlockChatTabs;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import dev.vellum.chat.ChatTimestamp;
import dev.vellum.chat.ChatArchive;
import dev.vellum.chat.ChatTools;
import dev.vellum.chatcopy.ChatClipboardText;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.ArrayListDeque;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Predicate;

@Mixin(ChatComponent.class)
abstract class ChatHistoryMixin implements dev.vellum.chat.ChatHistory {
    @Shadow @Final private List<GuiMessage> allMessages;
    @Shadow @Final private List<GuiMessage.Line> trimmedMessages;
    @Shadow @Final private ArrayListDeque<String> recentChat;
    @Shadow @Final private Minecraft minecraft;
    @Shadow private Predicate<GuiMessage> visibleMessageFilter;
    @Shadow public abstract void rescaleChat();
    @Unique private boolean vellum$loaded;
    @Unique private boolean vellum$checkedArchive;

    @Unique private Path vellum$path() {
        return minecraft.gameDirectory.toPath().resolve("vellum-chat-history.json");
    }

    @Override public void vellum$load() {
        if (vellum$checkedArchive) return;
        vellum$checkedArchive = true;
        if (!ChatCopyOption.CHAT_ARCHIVE.enabled()) return;
        vellum$loaded = true;
        ChatArchive.load(vellum$path(), allMessages, recentChat);
        rescaleChat();
    }

    @Override public void vellum$save() {
        if (vellum$loaded && ChatCopyOption.CHAT_ARCHIVE.enabled()) {
            ChatArchive.save(vellum$path(), allMessages, recentChat);
        }
    }

    @ModifyExpressionValue(method = {"addMessageToQueue", "addMessageToDisplayQueue"}, at = @At(value = "CONSTANT", args = "intValue=100"))
    private int vellum$historyLimit(int vanilla) { return ChatTools.HISTORY_LIMIT; }

    @Inject(method = "addMessageToDisplayQueue", at = @At("HEAD"), cancellable = true)
    private void vellum$filterChat(GuiMessage message, CallbackInfo ci) {
        if (!ChatTools.matches(message.content()) || (SkyBlockChatTabs.selected() != ChatChannel.ALL
                && !SkyBlockChatTabs.selected().includes(message.content().getString()))) {
            ci.cancel();
        }
    }

    @ModifyExpressionValue(method = "addMessage", at = @At(value = "NEW", target = "net/minecraft/client/multiplayer/chat/GuiMessage"))
    private GuiMessage vellum$compact(GuiMessage incoming) {
        if (!visibleMessageFilter.test(incoming)) return incoming;
        Component text = incoming.content();
        GuiMessage compacted = null;
        String key = ChatClipboardText.fromMessage(text);
        int window = ChatCopyOption.COMPACT_DUPLICATES.enabled() ? Math.min(ChatCopyOption.DUPLICATE_DISTANCE.value(), allMessages.size()) : 0;
        for (int i = 0; i < window; i++) {
            GuiMessage old = allMessages.get(i);
            Component base = old.content();
            if (incoming.source() != old.source()) continue;
            int count = 1;
            if (base.getContents() instanceof TranslatableContents t && t.getKey().equals("vellum.chat.count")
                    && (t.getArgs().length == 2 || t.getArgs().length == 4)
                    && t.getArgs()[0] instanceof Component original) {
                base = original;
                Object countArg = t.getArgs()[1];
                try { count = Integer.parseInt(countArg instanceof Component styledCount ? styledCount.getString() : countArg.toString()); }
                catch (NumberFormatException ignored) { continue; }
            }
            if (!key.equals(ChatClipboardText.fromMessage(base))) continue;
            compacted = old;
            allMessages.remove(i);
            trimmedMessages.removeIf(line -> line.parent() == old);
            text = Component.translatableWithFallback("vellum.chat.count", "%1$s %3$s%2$s%4$s", text,
                    Component.literal(Integer.toString(count + 1)).withColor(0xFFDE2F),
                    Component.literal("(").withColor(0x707592).append(Component.literal("x").withColor(0xA8BFD2)),
                    Component.literal(")").withColor(0x707592));
            break;
        }
        GuiMessage message = compacted == null ? incoming
                : new GuiMessage(incoming.addedTime(), text, incoming.signature(), incoming.source(), incoming.tag());
        if (SkyBlockChatTabs.enabled()) SkyBlockChatTabs.received(message, compacted);
        return message;
    }

    @Inject(method = "addMessageToQueue", at = @At("HEAD"))
    private void vellum$timestamp(GuiMessage message, CallbackInfo ci) {
        ChatTimestamp.received(message);
    }

    @ModifyConstant(method = "extractRenderState(Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;IILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;)V",
            constant = @Constant(intValue = 40))
    private int vellum$hudMargin(int margin) {
        return SkyBlockChatTabs.enabled() ? margin + 18 : margin;
    }
}
