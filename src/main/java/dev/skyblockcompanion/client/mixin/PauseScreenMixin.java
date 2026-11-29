package dev.skyblockcompanion.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dev.skyblockcompanion.settings.SettingsScreen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PauseScreen.class)
abstract class PauseScreenMixin extends Screen {
    protected PauseScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "createPauseMenu", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/layouts/GridLayout;arrangeElements()V"))
    private void skyblockCompanion$addSettingsButton(CallbackInfo callback, @Local GridLayout.RowHelper rows) {
        rows.addChild(Button.builder(Component.translatable("button.skyblock_companion.settings"),
                button -> minecraft.gui.setScreen(new SettingsScreen(this)))
                .width(204)
                .build(), 2);
    }
}
