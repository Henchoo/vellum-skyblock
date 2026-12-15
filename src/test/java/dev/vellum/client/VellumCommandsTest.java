package dev.vellum.client;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestion;
import dev.vellum.chat.PartySleep;
import dev.vellum.slayer.SlayerDrops;
import dev.vellum.slayer.SlayerRecap;
import java.util.List;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class VellumCommandsTest {
    @Test
    void manualSlayerFeedbackUsesDifferentColorsForAdditionsAndRemovals() {
        var additions = new SlayerDrops.ManualAdjustment("Judgement Core", "Updated drop total");
        var removals = new SlayerDrops.ManualAdjustment("Enderman", "Enderman kills: 98");
        var added = SlayerClient.manualAdjustmentFeedback(additions, 2, false).getSiblings();
        var removed = SlayerClient.manualAdjustmentFeedback(removals, -3, true).getSiblings();

        var addedText = assertInstanceOf(TranslatableContents.class, added.getFirst().getContents());
        assertEquals("command.vellum.drop.added", addedText.getKey());
        assertArrayEquals(new Object[] {2, "Judgement Core"}, addedText.getArgs());
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.GREEN), added.getFirst().getStyle().getColor());
        assertTrue(added.getFirst().getStyle().isBold());

        var removedText = assertInstanceOf(TranslatableContents.class, removed.getFirst().getContents());
        assertEquals("command.vellum.boss.removed", removedText.getKey());
        assertArrayEquals(new Object[] {3, "Enderman"}, removedText.getArgs());
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.LIGHT_PURPLE), removed.getFirst().getStyle().getColor());
        assertTrue(removed.getFirst().getStyle().isBold());
        assertEquals(" Enderman kills: 98", removed.getLast().getString());
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.GRAY), removed.getLast().getStyle().getColor());
        var singular = SlayerClient.manualAdjustmentFeedback(removals, 1, true).getSiblings().getFirst();
        assertEquals("command.vellum.boss.added_one",
                assertInstanceOf(TranslatableContents.class, singular.getContents()).getKey());
    }

    @Test
    void bothRootsSuggestCommandsAndOfferSlayerBossNames() {
        var dispatcher = new CommandDispatcher<FabricClientCommandSource>();
        VellumClient.registerCommands(dispatcher);
        var source = mock(FabricClientCommandSource.class);
        for (String root : List.of("vel", "vellum")) {
            assertEquals(List.of("boss", "burrow", "drop", "fiesta", "party", "reloadrei", "slayer", "test"),
                    suggestions(dispatcher, source, root + " "));
            assertThrows(CommandSyntaxException.class, () -> dispatcher.execute(root + " mobs", source));
            assertEquals(List.of("blaze", "enderman", "spider", "sven", "vampire", "wolf", "zombie"),
                    suggestions(dispatcher, source, root + " slayer "));
            for (String action : List.of("add", "remove")) {
                var bossSuggestions = suggestions(dispatcher, source, root + " boss " + action + " ");
                assertEquals(List.of("blaze", "enderman", "spider", "vampire", "wolf", "zombie"), bossSuggestions);
                for (String arguments : List.of("boss " + action + " \"Sven Packmaster\" 100",
                        "boss " + action + " wolf 100",
                        "drop " + action + " \"Judgement Core\" 1", "drop " + action + " jc 1")) {
                    var parse = dispatcher.parse(root + " " + arguments, source);
                    assertFalse(parse.getReader().canRead(), arguments);
                    assertNotNull(parse.getContext().getCommand(), arguments);
                }
            }
            assertNotNull(dispatcher.parse(root + " drop add hw 68 4", source).getContext().getCommand());
            assertEquals(List.of("positional"), suggestions(dispatcher, source, root + " test "));
            assertThrows(CommandSyntaxException.class, () -> dispatcher.execute(root + " test", source));
            assertThrows(CommandSyntaxException.class, () -> dispatcher.execute(root + " test dragon", source));
        }
    }

    @Test
    void positionalPreviewTogglesWithLocalFeedback() throws Exception {
        var dispatcher = new CommandDispatcher<FabricClientCommandSource>();
        VellumClient.registerCommands(dispatcher);
        var source = mock(FabricClientCommandSource.class);
        assertEquals(1, dispatcher.execute("vellum test positional", source));
        assertEquals(1, dispatcher.execute("vel test positional", source));
        var feedback = inOrder(source);
        feedback.verify(source).sendFeedback(Component.translatable("command.vellum.test.positional.on"));
        feedback.verify(source).sendFeedback(Component.translatable("command.vellum.test.positional.off"));
    }

    @Test
    void bothPartyCommandsShowLocalFeedbackWithAnEmptyRoster() throws Exception {
        var dispatcher = new CommandDispatcher<FabricClientCommandSource>();
        VellumClient.registerCommands(dispatcher);
        var source = mock(FabricClientCommandSource.class);
        var client = mock(Minecraft.class);
        when(source.getClient()).thenReturn(client);
        assertEquals(1, dispatcher.execute("vel party", source));
        assertEquals(1, dispatcher.execute("vellum party", source));
        verify(source, times(2)).sendFeedback(Component.translatable("command.vellum.party.empty"));
    }

    @Test
    void partyFeedbackListsObservedMembersAndTracksWhoLeaves() {
        var party = new PartySleep();
        party.observe("You joined [MVP+] Henchoo's party!", "Sam");
        party.observe("Alex joined the party.", "Sam");
        var populated = Component.empty().append("Sam").append(", ")
                .append(Component.translatable("command.vellum.party.leader", "Henchoo")).append(", ").append("Alex");
        assertEquals(Component.translatable("command.vellum.party.roster", 3, populated),
                VellumClient.partyRosterFeedback(party));
        party.observe("Alex has left the party.", "Sam");
        var names = Component.empty().append("Sam").append(", ")
                .append(Component.translatable("command.vellum.party.leader", "Henchoo"));
        assertEquals(Component.translatable("command.vellum.party.roster", 2, names),
                VellumClient.partyRosterFeedback(party));
        party.observe("You left the party.", "Sam");
        assertEquals(Component.translatable("command.vellum.party.empty"), VellumClient.partyRosterFeedback(party));
    }

    @Test
    void reloadReiReportsMissingOptionalMod() throws Exception {
        var dispatcher = new CommandDispatcher<FabricClientCommandSource>();
        VellumClient.registerCommands(dispatcher);
        var source = mock(FabricClientCommandSource.class);
        assertEquals(0, dispatcher.execute("vellum reloadrei", source));
        verify(source).sendError(Component.translatable("command.vellum.reloadrei.missing"));
    }

    @Test
    void pickerLinksAndTypedShortcutsOpenTheSameRecap() throws Exception {
        var dispatcher = new CommandDispatcher<FabricClientCommandSource>();
        VellumClient.registerCommands(dispatcher);
        var source = mock(FabricClientCommandSource.class);
        assertEquals(1, dispatcher.execute("vel slayer", source));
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
                String link = "/vel slayer " + type.command();
                assertTrue(choices.contains(link));
                assertEquals(1, dispatcher.execute(link.substring(1), source));
                assertEquals(1, dispatcher.execute("vellum slayer " + type.command().charAt(0), source));
                assertEquals(1, dispatcher.execute("vel " + type.command(), source));
                recaps.verify(() -> SlayerClient.show(source, type), times(3));
            }
            assertEquals(1, dispatcher.execute("vel slayer sven", source));
            recaps.verify(() -> SlayerClient.show(source, SlayerRecap.Type.WOLF), times(4));
        }
        assertEquals(0, dispatcher.execute("vel slayer invalid", source));
        verify(source).sendError(Component.translatable("command.vellum.slayer.unknown", "invalid"));
    }

    private static List<String> suggestions(CommandDispatcher<FabricClientCommandSource> dispatcher,
                                            FabricClientCommandSource source, String input) {
        return dispatcher.getCompletionSuggestions(dispatcher.parse(input, source)).join().getList().stream()
                .map(Suggestion::getText).toList();
    }
}
