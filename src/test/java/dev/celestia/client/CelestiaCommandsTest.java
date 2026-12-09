package dev.celestia.client;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestion;
import dev.celestia.slayer.SlayerRecap;
import java.util.List;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CelestiaCommandsTest {
    @Test
    void bothRootsSuggestCommandsAndOnlySlayerSuggestsBossNames() {
        var dispatcher = new CommandDispatcher<FabricClientCommandSource>();
        CelestiaClient.registerCommands(dispatcher);
        var source = mock(FabricClientCommandSource.class);
        for (String root : List.of("cel", "celestia")) {
            assertEquals(List.of("burrow", "fiesta", "reloadrei", "slayer"), suggestions(dispatcher, source, root + " "));
            assertThrows(CommandSyntaxException.class, () -> dispatcher.execute(root + " mobs", source));
            assertEquals(List.of("blaze", "enderman", "spider", "sven", "vampire", "wolf", "zombie"),
                    suggestions(dispatcher, source, root + " slayer "));
            assertThrows(CommandSyntaxException.class, () -> dispatcher.execute(root + " test", source));
            assertThrows(CommandSyntaxException.class, () -> dispatcher.execute(root + " test dragon", source));
        }
    }

    @Test
    void reloadReiReportsMissingOptionalMod() throws Exception {
        var dispatcher = new CommandDispatcher<FabricClientCommandSource>();
        CelestiaClient.registerCommands(dispatcher);
        var source = mock(FabricClientCommandSource.class);
        assertEquals(0, dispatcher.execute("celestia reloadrei", source));
        verify(source).sendError(Component.translatable("command.celestia.reloadrei.missing"));
    }

    @Test
    void pickerLinksAndTypedShortcutsOpenTheSameRecap() throws Exception {
        var dispatcher = new CommandDispatcher<FabricClientCommandSource>();
        CelestiaClient.registerCommands(dispatcher);
        var source = mock(FabricClientCommandSource.class);
        assertEquals(1, dispatcher.execute("cel slayer", source));
        var feedback = ArgumentCaptor.forClass(Component.class);
        verify(source, times(2)).sendFeedback(feedback.capture());
        var choices = feedback.getAllValues().getLast().getSiblings().stream()
                .map(choice -> choice.getStyle().getClickEvent())
                .filter(ClickEvent.RunCommand.class::isInstance)
                .map(ClickEvent.RunCommand.class::cast)
                .map(ClickEvent.RunCommand::command)
                .toList();
        assertEquals(6, choices.size());

        try (var recaps = mockStatic(SlayerClient.class, CALLS_REAL_METHODS)) {
            recaps.when(() -> SlayerClient.show(any(), any())).thenAnswer(call -> null);
            for (var type : SlayerRecap.Type.values()) {
                String link = "/cel slayer " + type.command();
                assertTrue(choices.contains(link));
                assertEquals(1, dispatcher.execute(link.substring(1), source));
                assertEquals(1, dispatcher.execute("celestia slayer " + type.command().charAt(0), source));
                assertEquals(1, dispatcher.execute("cel " + type.command(), source));
                recaps.verify(() -> SlayerClient.show(source, type), times(3));
            }
            assertEquals(1, dispatcher.execute("cel slayer sven", source));
            recaps.verify(() -> SlayerClient.show(source, SlayerRecap.Type.WOLF), times(4));
        }
        assertEquals(0, dispatcher.execute("cel slayer invalid", source));
        verify(source).sendError(Component.translatable("command.celestia.slayer.unknown", "invalid"));
    }

    private static List<String> suggestions(CommandDispatcher<FabricClientCommandSource> dispatcher,
                                            FabricClientCommandSource source, String input) {
        return dispatcher.getCompletionSuggestions(dispatcher.parse(input, source)).join().getList().stream()
                .map(Suggestion::getText).toList();
    }
}
