package dev.vellum.client.mixin;

import dev.vellum.chattabs.ChatChannel;
import dev.vellum.chatcopy.ChatCopyOption;
import dev.vellum.petmenu.PetMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerScreen.class)
abstract class PetMenuScreenMixin {
    @Inject(method = "extractSlot", at = @At("TAIL"))
    private void vellum$highlightActivePet(GuiGraphicsExtractor graphics, Slot slot, int x, int y, CallbackInfo ci) {
        if (!((Object) this instanceof ContainerScreen screen)
                || !ChatCopyOption.ACTIVE_PET_HIGHLIGHT.enabled()
                || slot.index >= screen.getMenu().getRowCount() * 9
                || !PetMenu.isPets(screen.getTitle().getString())) return;

        var lore = slot.getItem().get(DataComponents.LORE);
        if (lore == null || !PetMenu.isActive(lore.lines().stream().map(Component::getString))) return;

        var server = Minecraft.getInstance().getCurrentServer();
        if (server != null && ChatChannel.isHypixel(ServerAddress.parseString(server.ip).getHost())) {
            int color = 0xFF000000 | ChatCopyOption.PET_HIGHLIGHT_COLOR.value();
            graphics.outline(slot.x - 1, slot.y - 1, 18, 18, color);
        }
    }
}
