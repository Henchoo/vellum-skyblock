package dev.vellum.petmenu;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class PetMenuTest {
    @Test
    void recognizesPetsMenuTitles() {
        assertTrue(PetMenu.isPets("Pets"));
        assertTrue(PetMenu.isPets("Pets (2/3)"));
        assertTrue(PetMenu.isPets("(2/3) Pets"));
        assertFalse(PetMenu.isPets("Convert Pet to an Item"));
    }

    @Test
    void highlightFollowsTheActivePetLore() {
        assertTrue(PetMenu.isActive(Stream.of("Combat Pet", "Click to despawn!",
                "Shift Left-click to toggle as favorite!", "Right-click to convert to an item!")));
        assertFalse(PetMenu.isActive(Stream.of("Combat Pet", "Click to summon!",
                "Shift Left-click to toggle as favorite!")));
        assertFalse(PetMenu.isActive(Stream.empty()));
    }
}
