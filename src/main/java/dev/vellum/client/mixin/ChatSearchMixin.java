package dev.vellum.client.mixin;

import dev.vellum.chatcopy.ChatCopyOption;
import dev.vellum.chat.ChatTools;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(ChatScreen.class)
abstract class ChatSearchMixin extends Screen {
    @Shadow protected EditBox input;
    @Shadow private CommandSuggestions commandSuggestions;
    @Shadow public abstract void moveInHistory(int direction);
    @Unique private EditBox vellum$search;
    protected ChatSearchMixin(Component title) { super(title); }

    @Inject(method = "init", at = @At("TAIL"))
    private void vellum$addSearch(CallbackInfo ci) {
        int fieldWidth = Math.max(1, Math.min(width - 6,
                net.minecraft.client.gui.components.ChatComponent.getWidth(minecraft.options.chatWidth().get()) + 8));
        if (!ChatCopyOption.SEARCH.enabled()) {
            vellum$clearSearch();
            return;
        }
        String query = vellum$search == null ? "" : vellum$search.getValue();
        input.setCanLoseFocus(true);
        Component label = Component.literal("Search chat");
        vellum$search = new EditBox(minecraft.fontFilterFishy, input.getX(), input.getY() - input.getHeight() - 2,
                fieldWidth, input.getHeight(), label);
        vellum$search.setBordered(false);
        vellum$search.setHint(label);
        vellum$search.setMaxLength(256);
        vellum$search.setValue(query);
        vellum$search.setResponder(this::vellum$updateFilter);
        addRenderableWidget(vellum$search);
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void vellum$drawSearchBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                                             float delta, CallbackInfo ci) {
        if (vellum$search == null) return;
        var usage = ((CommandSuggestionsAccessor) commandSuggestions).vellum$getCommandUsage();
        vellum$search.visible = !commandSuggestions.isVisible() && usage.isEmpty();
        if (!vellum$search.visible) {
            if (getFocused() == vellum$search) setFocused(input);
            return;
        }

        int top = vellum$search.getY() - 2;
        graphics.fill(vellum$search.getX() - 2, top, vellum$search.getX() + vellum$search.getWidth() + 2, top + vellum$search.getHeight(),
                minecraft.options.getBackgroundColor(0x80000000));
    }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void vellum$searchKey(KeyEvent key, CallbackInfoReturnable<Boolean> ci) {
        if (vellum$search == null || getFocused() != vellum$search || key.key() == GLFW.GLFW_KEY_ESCAPE) return;
        if (key.key() == GLFW.GLFW_KEY_ENTER || key.key() == GLFW.GLFW_KEY_KP_ENTER) setFocused(input);
        else vellum$search.keyPressed(key);
        ci.setReturnValue(true);
    }

    @Inject(method = "keyPressed", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/Screen;keyPressed(Lnet/minecraft/client/input/KeyEvent;)Z"),
            cancellable = true)
    private void vellum$recallChatBeforeFocusNavigation(KeyEvent key, CallbackInfoReturnable<Boolean> ci) {
        if (getFocused() != input) return;
        if (key.key() == GLFW.GLFW_KEY_UP) {
            moveInHistory(-1);
        } else if (key.key() == GLFW.GLFW_KEY_DOWN) {
            moveInHistory(1);
        } else {
            return;
        }
        ci.setReturnValue(true);
    }

    @Inject(method = "removed", at = @At("TAIL"))
    private void vellum$clearSearch(CallbackInfo ci) {
        vellum$clearSearch();
    }

    @Unique
    private void vellum$clearSearch() {
        vellum$search = null;
        vellum$updateFilter("");
    }

    @Unique
    private void vellum$updateFilter(String query) {
        if (ChatTools.setFilter(query)) minecraft.gui.hud.getChat().rescaleChat();
    }
}
