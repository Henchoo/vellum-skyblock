package dev.vellum.client;

import dev.vellum.mobtracker.MobTrackerSettings;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MobTrackerClientTest extends HeadlessScreenTest {
    @TempDir Path config;

    @Test
    void resolvesSelectedNamesWithinRangeAndSkipsAmbiguousTags() throws Exception {
        var file = config.resolve("tracker.properties");
        var settings = new MobTrackerSettings(file);
        settings.setTracked("crypt ghoul", true);
        settings.setTracked("lapis zombie", true);
        settings.setRange(20);
        settings.save();
        settings = new MobTrackerSettings(file);
        assertEquals(20, settings.range());

        var level = mock(ClientLevel.class);
        var player = mock(Entity.class);
        var ghoul = zombie("§c[Lv 30] Crypt Ghoul 2,000/2,000❤");
        var unselected = zombie("[Lv 5] Graveyard Zombie 100❤");
        var tagged = zombie(null);
        var other = zombie(null);
        var tag = mock(ArmorStand.class);
        when(tag.isAlive()).thenReturn(true);
        when(tag.getCustomName()).thenReturn(Component.literal("[Lv 7] Lapis Zombie 200❤"));
        when(tag.position()).thenReturn(new Vec3(0, 2, 0));
        when(tag.getY()).thenReturn(2.0);
        when(level.entitiesForRendering()).thenReturn(List.of(ghoul, unselected, tagged, tag));
        when(player.distanceToSqr(ghoul)).thenReturn(400.0, 400.01);
        when(player.distanceToSqr(tagged)).thenReturn(100.0);
        when(level.getEntitiesOfClass(eq(Mob.class), any(), any())).thenAnswer(call -> {
            Predicate<Mob> eligible = call.getArgument(2);
            return List.of(tagged).stream().filter(eligible).toList();
        }).thenAnswer(call -> {
            Predicate<Mob> eligible = call.getArgument(2);
            return List.of(tagged, other).stream().filter(eligible).toList();
        });

        assertEquals(Set.of(ghoul, tagged), Set.copyOf(MobTrackerClient.findTargets(level, player, settings)));
        assertTrue(MobTrackerClient.findTargets(level, player, settings).isEmpty());
    }

    private static Mob zombie(String name) {
        var mob = mock(Mob.class);
        doReturn(BuiltInRegistries.ENTITY_TYPE.getOptional(Identifier.withDefaultNamespace("zombie")).orElseThrow())
                .when(mob).getType();
        when(mob.isAlive()).thenReturn(true);
        when(mob.getBbHeight()).thenReturn(1.95f);
        if (name != null) when(mob.getCustomName()).thenReturn(Component.literal(name));
        return mob;
    }
}
