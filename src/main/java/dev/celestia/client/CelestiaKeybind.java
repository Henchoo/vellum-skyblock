package dev.celestia.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.Arrays;
import java.util.function.IntPredicate;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.lwjgl.sdl.SDLKeyboard;
import org.lwjgl.sdl.SDLMouse;

public enum CelestiaKeybind {
    SLOT_EDIT("slot_edit", InputConstants.Type.KEYBOARD, InputConstants.KEY_L, 0),
    SLOT_SWAP("slot_swap", InputConstants.Type.KEYBOARD, InputConstants.KEY_LSHIFT, InputConstants.KEY_RSHIFT),
    ENCHANT_REVEAL("enchant_reveal", InputConstants.Type.KEYBOARD, InputConstants.KEY_LSHIFT, InputConstants.KEY_RSHIFT),
    CRAFTING_GUIDE("crafting_guide", InputConstants.Type.KEYBOARD, InputConstants.KEY_LSHIFT, InputConstants.KEY_RSHIFT),
    CHAT_COPY("chat_copy", InputConstants.Type.MOUSE, InputConstants.MOUSE_BUTTON_RIGHT, 0),
    CHAT_TIMESTAMP("chat_timestamp", InputConstants.Type.KEYBOARD, InputConstants.KEY_LCONTROL, InputConstants.KEY_RCONTROL);

    private static final class Category {
        static final KeyMapping.Category CELESTIA = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("celestia", "celestia"));
    }

    private final KeyMapping mapping;
    private final int alternateDefault;

    CelestiaKeybind(String name, InputConstants.Type type, int value, int alternateDefault) {
        this.mapping = new KeyMapping("key.celestia." + name, type, value, Category.CELESTIA);
        this.alternateDefault = alternateDefault;
    }

    static void register() {
        // Fabric appends these mappings before vanilla loads options.txt.
        if (Minecraft.getInstance() == null) return;
        for (var binding : values()) KeyMappingHelper.registerKeyMapping(binding.mapping);
    }

    public KeyMapping mapping() {
        return mapping;
    }

    public boolean held() {
        // Vanilla key mapping state is cleared while GUI screens process their own input.
        return held(scanCode -> {
            var keys = SDLKeyboard.SDL_GetKeyboardState();
            return keys != null && scanCode >= 0 && scanCode < keys.limit() && keys.get(scanCode) != 0;
        }, button -> button > 0 && button <= Integer.SIZE
                && (SDLMouse.SDL_GetMouseState(null, null) & (1 << (button - 1))) != 0);
    }

    public boolean showTimestamp(Minecraft client) {
        return (!mapping.isDefault() || !client.hasShiftDown() && !client.hasAltDown()) && held();
    }

    boolean held(IntPredicate keyboard, IntPredicate mouse) {
        if (mapping.isUnbound()) return false;
        var key = KeyMappingHelper.getBoundKeyOf(mapping);
        if (key.getType() == InputConstants.Type.MOUSE) return mouse.test(key.getValue());
        return keyboard.test(key.getValue())
                || alternateDefault != 0 && mapping.isDefault() && keyboard.test(alternateDefault);
    }

    public static KeyMapping[] onlyCelestia(KeyMapping[] mappings) {
        return Arrays.stream(mappings).filter(key -> key.getCategory().equals(Category.CELESTIA))
                .toArray(KeyMapping[]::new);
    }
}
