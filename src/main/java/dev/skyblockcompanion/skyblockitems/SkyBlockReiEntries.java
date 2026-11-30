package dev.skyblockcompanion.skyblockitems;

import dev.architectury.event.CompoundEventResult;
import me.shedaniel.rei.api.common.display.DisplaySerializerRegistry;
import me.shedaniel.rei.api.common.entry.type.EntryTypeRegistry;
import me.shedaniel.rei.api.common.entry.type.VanillaEntryTypes;
import me.shedaniel.rei.api.common.plugins.REICommonPlugin;

import java.util.stream.Stream;

public final class SkyBlockReiEntries implements REICommonPlugin {
    @Override
    public void registerEntryTypes(EntryTypeRegistry registry) {
        registry.register(SkyBlockEntry.ID, SkyBlockEntry.INSTANCE);
        registry.registerBridge(VanillaEntryTypes.ITEM, SkyBlockEntry.TYPE, entry ->
                SkyBlockItemIcons.customItemId(entry.getValue())
                        .map(id -> CompoundEventResult.interruptTrue(Stream.of(
                                SkyBlockEntry.of(new SkyBlockCatalog.Ingredient(id, entry.getValue().getCount())))))
                        .orElseGet(CompoundEventResult::pass));
    }

    @Override
    public void registerDisplaySerializer(DisplaySerializerRegistry registry) {
        registry.register(SkyBlockReiPlugin.RECIPE_ID, SkyBlockReiPlugin.RECIPE_SERIALIZER);
    }
}
