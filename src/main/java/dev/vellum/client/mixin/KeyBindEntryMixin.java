package dev.vellum.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.platform.InputConstants;
import dev.vellum.client.VellumKeybind;
import dev.vellum.settings.VellumKeybindsScreen;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ToggleKeyMapping;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.options.controls.KeyBindsList;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(KeyBindsList.KeyEntry.class)
abstract class KeyBindEntryMixin {
    @Shadow @Final private KeyMapping key;
    @Shadow @Final private Button changeButton;
    @Shadow @Final private Button resetButton;

    @Unique private static final int VELLUM_BUTTON_GAP = 5;
    @Unique private Button vellum$unbindButton;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void vellum$addUnbindButton(KeyBindsList list, KeyMapping binding, Component name, CallbackInfo ci) {
        vellum$unbindButton = Button.builder(Component.translatable("vellum.controls.unbind"), button -> {
            binding.setKey(InputConstants.UNKNOWN);
            if (binding instanceof ToggleKeyMapping toggle) {
                // This consumes the saved toggle state so closing the screen cannot reactivate it.
                toggle.shouldRestoreStateOnScreenClosed();
            }
            list.resetMappingAndUpdateButtons();
        }).bounds(0, 0, 50, 20)
                .createNarration(ignored -> Component.translatable("vellum.narrator.controls.unbind", name))
                .build();
        vellum$unbindButton.active = !binding.isUnbound();
    }

    @Inject(method = "refreshEntry", at = @At("TAIL"))
    private void vellum$refreshUnbindButton(CallbackInfo ci) {
        // Vanilla refreshes the row once before the constructor tail runs.
        if (vellum$unbindButton != null) {
            vellum$unbindButton.active = !key.isUnbound();
        }
    }

    @ModifyExpressionValue(method = "refreshEntry", at = @At(value = "FIELD",
            target = "Lnet/minecraft/client/Options;keyMappings:[Lnet/minecraft/client/KeyMapping;"))
    private KeyMapping[] vellum$scopeConflictHints(KeyMapping[] mappings) {
        return Minecraft.getInstance().gui.screen() instanceof VellumKeybindsScreen
                ? VellumKeybind.onlyVellum(mappings) : mappings;
    }

    @ModifyExpressionValue(method = "extractContent", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/components/Button;getWidth()I", ordinal = 0))
    private int vellum$reserveUnbindSpace(int resetWidth) {
        return resetWidth + vellum$unbindButton.getWidth() + VELLUM_BUTTON_GAP;
    }

    @Inject(method = "extractContent", at = @At("TAIL"))
    private void vellum$renderUnbindButton(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                                         boolean hovered, float delta, CallbackInfo ci) {
        vellum$unbindButton.setPosition(resetButton.getRight() + VELLUM_BUTTON_GAP, resetButton.getY());
        vellum$unbindButton.extractRenderState(graphics, mouseX, mouseY, delta);
    }

    @WrapOperation(method = "extractContent", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;III)V"))
    private void vellum$fitKeyName(GuiGraphicsExtractor graphics, Font font, Component name, int x, int y, int color,
                                   Operation<Void> original, @Local(argsOnly = true, ordinal = 0) int mouseX,
                                   @Local(argsOnly = true, ordinal = 1) int mouseY,
                                   @Local(argsOnly = true) boolean hovered) {
        int availableWidth = changeButton.getX() - x - 8;
        if (font.width(name) <= availableWidth) {
            original.call(graphics, font, name, x, y, color);
            return;
        }

        String ellipsis = "…";
        String shortened = font.plainSubstrByWidth(name.getString(), availableWidth - font.width(ellipsis));
        original.call(graphics, font, Component.literal(shortened + ellipsis), x, y, color);
        if (hovered && mouseX >= x && mouseX < x + availableWidth && mouseY >= y && mouseY < y + font.lineHeight) {
            graphics.setTooltipForNextFrame(name, mouseX, mouseY);
        }
    }

    @ModifyReturnValue(method = "children", at = @At("RETURN"))
    private List<? extends GuiEventListener> vellum$includeUnbindInInput(List<? extends GuiEventListener> buttons) {
        return List.of(buttons.get(0), buttons.get(1), vellum$unbindButton);
    }

    @ModifyReturnValue(method = "narratables", at = @At("RETURN"))
    private List<? extends NarratableEntry> vellum$includeUnbindInNarration(List<? extends NarratableEntry> buttons) {
        return List.of(buttons.get(0), buttons.get(1), vellum$unbindButton);
    }
}
