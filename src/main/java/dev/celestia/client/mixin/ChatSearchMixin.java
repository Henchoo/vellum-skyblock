package dev.celestia.client.mixin;

import dev.celestia.chatcopy.ChatCopyOption;
import dev.celestia.chat.ChatTools;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(ChatScreen.class)
abstract class ChatSearchMixin extends Screen {
    @Shadow protected EditBox input;
    @Shadow private CommandSuggestions commandSuggestions;
    @Shadow public abstract void moveInHistory(int direction);
    @Unique private EditBox celestia$search;
    protected ChatSearchMixin(Component title) { super(title); }

    @Inject(method = "init", at = @At("TAIL"))
    private void celestia$addSearch(CallbackInfo ci) {
        int fieldWidth = Math.max(1, Math.min(width - 6,
                net.minecraft.client.gui.components.ChatComponent.getWidth(minecraft.options.chatWidth().get()) + 8));
        if (!ChatCopyOption.SEARCH.enabled()) {
            celestia$clearSearch();
            return;
        }
        String query = celestia$search == null ? "" : celestia$search.getValue();
        input.setCanLoseFocus(true);
        Component label = Component.literal("Search chat");
        celestia$search = new EditBox(minecraft.fontFilterFishy, input.getX(), input.getY() - input.getHeight() - 2,
                fieldWidth, input.getHeight(), label);
        celestia$search.setBordered(false);
        celestia$search.setHint(label);
        celestia$search.setMaxLength(256);
        celestia$search.setValue(query);
        celestia$search.setResponder(this::celestia$updateFilter);
        addRenderableWidget(celestia$search);
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void celestia$drawSearchBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                                             float delta, CallbackInfo ci) {
        if (celestia$search == null) return;
        var usage = ((CommandSuggestionsAccessor) commandSuggestions).celestia$getCommandUsage();
        celestia$search.visible = !commandSuggestions.isVisible() && usage.isEmpty();
        if (!celestia$search.visible) {
            if (getFocused() == celestia$search) setFocused(input);
            return;
        }

        int top = celestia$search.getY() - 2;
        graphics.fill(celestia$search.getX() - 2, top, celestia$search.getX() + celestia$search.getWidth() + 2, top + celestia$search.getHeight(),
                minecraft.options.getBackgroundColor(0x80000000));
    }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void celestia$searchKey(KeyEvent key, CallbackInfoReturnable<Boolean> ci) {
        if (celestia$search == null || getFocused() != celestia$search || key.isEscape()) return;
        if (key.isConfirmation()) setFocused(input);
        else celestia$search.keyPressed(key);
        ci.setReturnValue(true);
    }

    @Inject(method = "keyPressed", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/Screen;keyPressed(Lnet/minecraft/client/input/KeyEvent;)Z"),
            cancellable = true)
    private void celestia$recallChatBeforeFocusNavigation(KeyEvent key, CallbackInfoReturnable<Boolean> ci) {
        if (getFocused() != input) return;
        if (key.isUp()) {
            moveInHistory(-1);
        } else if (key.isDown()) {
            moveInHistory(1);
        } else {
            return;
        }
        ci.setReturnValue(true);
    }

    @Inject(method = "removed", at = @At("TAIL"))
    private void celestia$clearSearch(CallbackInfo ci) {
        celestia$clearSearch();
    }

    @Unique
    private void celestia$clearSearch() {
        celestia$search = null;
        celestia$updateFilter("");
    }

    @Unique
    private void celestia$updateFilter(String query) {
        if (ChatTools.setFilter(query)) minecraft.gui.hud.getChat().rescaleChat();
    }
}
