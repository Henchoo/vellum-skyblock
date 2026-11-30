package dev.skyblockcompanion.client.mixin;

import dev.skyblockcompanion.client.SkyBlockRecipeMenu;
import dev.skyblockcompanion.skyblockitems.SkyBlockCatalog;
import me.shedaniel.rei.api.common.entry.EntryStack;
import net.minecraft.client.input.MouseButtonEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "me.shedaniel.rei.impl.client.gui.widget.EntryWidget", remap = false)
abstract class ReiRecipeClickMixin {
    @Shadow public abstract EntryStack<?> getCurrentEntry();

    @Inject(method = "doAction", cancellable = true, at = @At(value = "INVOKE",
            target = "Lme/shedaniel/rei/api/client/view/ViewSearchBuilder;addRecipesFor(Lme/shedaniel/rei/api/common/entry/EntryStack;)Lme/shedaniel/rei/api/client/view/ViewSearchBuilder;"))
    private void openSkyBlockRecipe(MouseButtonEvent event, CallbackInfoReturnable<Boolean> result) {
        if (getCurrentEntry().getValue() instanceof SkyBlockCatalog.Ingredient item && SkyBlockRecipeMenu.available()) {
            SkyBlockRecipeMenu.open(item.id());
            result.setReturnValue(true);
        }
    }
}
