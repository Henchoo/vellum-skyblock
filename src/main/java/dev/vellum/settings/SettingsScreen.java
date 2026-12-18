package dev.vellum.settings;

import dev.vellum.chatcopy.ChatCopyOption;
import dev.vellum.client.VellumClient;
import dev.vellum.dungeons.PositionMessageSettings;
import dev.vellum.dungeons.PositionalMessages.Trigger;
import dev.vellum.helditem.HeldItemOption;
import dev.vellum.modelscale.ModelScales;
import dev.vellum.modelscale.ModelScales.Target;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractScrollArea;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineTextWidget;
import net.minecraft.client.gui.components.ScrollableLayout;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.layouts.FrameLayout;
import net.minecraft.client.gui.layouts.LayoutElement;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.layouts.SpacerElement;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

public final class SettingsScreen extends SliderSettingsScreen {
    private static final String SETTINGS = "screen.vellum.settings.";
    private static final String HELD_ITEM = "screen.vellum.held_item.";
    private static final String CHAT = "screen.vellum.chat";
    private static final String PARTY = SETTINGS + "party_commands.";
    private static final int INSET = 12;
    private static final int CONTENT_TOP = 36;
    private static final int STAR_WIDTH = 20;

    private enum Section {
        PLAYER(SETTINGS + "player_sizing", ChatCopyOption.PLAYER_SIZING),
        ROTATION(HELD_ITEM + "rotation", ChatCopyOption.ITEM_ROTATION),
        TRANSFORM(HELD_ITEM + "size_and_position", ChatCopyOption.ITEM_TRANSFORM),
        SWING(HELD_ITEM + "swing", ChatCopyOption.ITEM_SWING),
        CHAT(SettingsScreen.CHAT, ChatCopyOption.CHAT),
        PARTY(SETTINGS + "party_commands", ChatCopyOption.PARTY_COMMANDS),
        PETS(SETTINGS + "active_pet_highlight", ChatCopyOption.ACTIVE_PET_HIGHLIGHT),
        SLOT_LOCKING(SETTINGS + "slot_locking", ChatCopyOption.SLOT_LOCKING),
        SLOT_BINDING(SETTINGS + "slot_binding", ChatCopyOption.SLOT_BINDING),
        MISSING_ENCHANTS(SETTINGS + "missing_enchants", ChatCopyOption.MISSING_ENCHANTS),
        ENCHANTMENT_UPGRADES(SETTINGS + "enchantment_upgrades", ChatCopyOption.ENCHANTMENT_UPGRADES),
        DUNGEONS(SETTINGS + "dungeons", ChatCopyOption.DUNGEONS),
        DUNGEON_EXTRAS(SETTINGS + "dungeon_extras", null),
        ALWAYS_NIGHT(SETTINGS + "always_night", ChatCopyOption.ALWAYS_NIGHT);

        private final String labelKey;
        private final ChatCopyOption master;

        Section(String labelKey, ChatCopyOption master) {
            this.labelKey = labelKey;
            this.master = master;
        }

        private Component label() {
            return Component.translatable(labelKey);
        }

        private boolean heldItem() {
            return this == ROTATION || this == TRANSFORM || this == SWING;
        }
    }

    private final ModelScales scales = VellumClient.modelScales();
    private final IntegerSettings<HeldItemOption> heldItems = VellumClient.heldItemSettings();
    private final IntegerSettings<ChatCopyOption> chatCopy = VellumClient.chatCopySettings();
    private final SettingFavorites favorites = VellumClient.settingFavorites();
    private final SettingsPreset preset = new SettingsPreset(scales, heldItems, chatCopy, favorites);
    private final EnumMap<Section, LinearLayout> sections = new EnumMap<>(Section.class);
    private final List<FrameLayout> rows = new ArrayList<>();
    private final List<Runnable> refreshControls = new ArrayList<>();
    private final List<HexColorField> colorFields = new ArrayList<>();
    private final List<DungeonSetting> dungeonExtras =
            FabricLoader.getInstance().getEntrypoints("vellum_dungeon_settings", DungeonSetting.class);
    private PartyDropdown partyDropdown;

    private record PartyDropdown(int x, int y, int width, int height, List<Checkbox> choices) {
        boolean contains(double mouseX, double mouseY) {
            return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
        }
    }
    private EditBox search;
    private Button favoritesLink;
    private Button newFeaturesLink;
    private boolean newFeaturesOnly;
    private final String version = VellumClient.version();
    private LinearLayout favoriteRows;
    private LinearLayout favoriteGroup;
    private AbstractScrollArea pane;
    private String query = "";
    private Component presetStatus = Component.empty();
    private int sidebarWidth;
    private int contentLeft;
    private int rowWidth;
    private int controlWidth;
    private int contentHeight;
    private int heldItemLabelY;

    public SettingsScreen(Screen parent) {
        super(parent, Component.translatable("screen.vellum.settings"));
    }

    @Override
    protected void init() {
        closePartyDropdown();
        double previousScroll = pane == null ? 0 : pane.scrollAmount();
        pane = null;
        sidebarWidth = Math.clamp(width / 4, 114, 164);
        contentLeft = sidebarWidth + INSET;
        rowWidth = Math.max(1, Math.min(720, width - contentLeft - INSET - 12));
        controlWidth = Math.min(Math.max(1, rowWidth - STAR_WIDTH - 16), Math.clamp(rowWidth * 2 / 5, 82, 210));
        contentHeight = Math.max(1, height - CONTENT_TOP - 34);
        int navigationWidth = sidebarWidth - 2 * INSET;
        Component searchLabel = Component.translatable(SETTINGS + "search");
        search = addRenderableWidget(new EditBox(font, INSET, CONTENT_TOP, navigationWidth, 20, searchLabel));
        search.setHint(searchLabel);
        search.setValue(query);
        search.setResponder(value -> {
            query = value;
            rebuildOptions();
        });

        int y = CONTENT_TOP + 26;
        int sectionCount = Section.values().length - (dungeonExtras.isEmpty() ? 1 : 0);
        int step = Math.clamp((height - y - 30) / (sectionCount + 3), 9, 22);
        newFeaturesLink = addRenderableWidget(Button.builder(Component.translatable(SETTINGS + "new_features"), button -> {
            newFeaturesOnly = !newFeaturesOnly;
            resetSearch();
            pane.setScrollAmount(0);
        }).bounds(INSET, y, navigationWidth, step).build());
        y += step;
        favoritesLink = addRenderableWidget(Button.builder(Component.translatable(SETTINGS + "favorites"), button -> {
            newFeaturesOnly = false;
            resetSearch();
            pane.setScrollAmount(0);
        }).bounds(INSET, y, navigationWidth, step).build());
        y += step;
        for (Section section : Section.values()) {
            if (section == Section.DUNGEON_EXTRAS && dungeonExtras.isEmpty()) continue;
            if (section == Section.ROTATION) {
                heldItemLabelY = y + (step - font.lineHeight) / 2;
                y += step;
            }
            int indent = section.heldItem() ? 8 : 0;
            addRenderableWidget(new SectionLink(INSET + indent, y, navigationWidth - indent, step, section));
            y += step;
        }

        rebuildOptions();
        pane.setScrollAmount(previousScroll);
        addRenderableWidget(Button.builder(Component.translatable(SETTINGS + "presets"), button ->
                        minecraft.gui.setScreen(new PresetsScreen(this, preset, new SavedPresets(
                                FabricLoader.getInstance().getConfigDir().resolve("vellum-presets.properties")))))
                .bounds(width - INSET - 80, 8, 80, 20)
                .build());
        addRenderableWidget(Button.builder(Component.translatable("screen.vellum.keybinds"), button ->
                        minecraft.gui.setScreen(new VellumKeybindsScreen(this, minecraft.options)))
                .bounds(INSET, height - 26, 96, 20)
                .build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose())
                .bounds(width - INSET - 64, height - 26, 64, 20)
                .build());
    }

    void presetApplied() {
        queueAutosave();
        presetStatus = Component.translatable(SETTINGS + "preset_applied");
    }

    private void rebuildOptions() {
        closePartyDropdown();
        if (pane != null) {
            if (getFocused() == pane) {
                clearFocus();
            }
            removeWidget(pane);
        }
        sections.clear();
        rows.clear();
        refreshControls.clear();
        colorFields.clear();
        LinearLayout options = LinearLayout.vertical();
        options.defaultCellSetting().alignHorizontallyLeft();
        favoriteRows = LinearLayout.vertical();
        favoriteGroup = LinearLayout.vertical();
        favoriteGroup.addChild(label(Component.translatable(SETTINGS + "favorites")
                .withStyle(ChatFormatting.BOLD), rowWidth - 12, COPPER), cell -> cell.padding(6));
        favoriteGroup.addChild(favoriteRows);

        addSection(options, Section.PLAYER, body -> {
            for (Target target : Target.values()) {
                Component label = optionLabel(SETTINGS + "scale.", target);
                if (matches(Section.PLAYER, label)) {
                    addRow(body, Section.PLAYER, target, label, () -> slider(label, "%", target,
                            () -> scales.get(target), value -> scales.set(target, value)), Section.PLAYER.master::enabled);
                }
            }
        });
        addSection(options, Section.ROTATION, body -> addHeldItemSliders(body, Section.ROTATION,
                "°", HeldItemOption.ROLL, HeldItemOption.YAW, HeldItemOption.PITCH));
        addSection(options, Section.TRANSFORM, body -> {
            addHeldItemSliders(body, Section.TRANSFORM, "%", HeldItemOption.SCALE);
            addHeldItemSliders(body, Section.TRANSFORM, "", HeldItemOption.X, HeldItemOption.Y, HeldItemOption.Z);
        });
        addSection(options, Section.SWING, body -> {
            addHeldItemSliders(body, Section.SWING, "%", HeldItemOption.SWING_SPEED);
            HeldItemOption option = HeldItemOption.IGNORE_HASTE;
            Component label = optionLabel(HELD_ITEM, option);
            if (matches(Section.SWING, label)) {
                addRow(body, Section.SWING, option, label, () -> toggle(label, CycleButton.onOffBuilder(false),
                        () -> heldItems.get(option) == 1, enabled -> heldItems.set(option, enabled ? 1 : 0)),
                        Section.SWING.master::enabled);
            }
        });
        addSection(options, Section.CHAT, this::addChatOptions);
        addSection(options, Section.PARTY, body -> {
            addPartyGroup(body, "general", List.of(ChatCopyOption.PARTY_HELP, ChatCopyOption.PARTY_VERSION,
                    ChatCopyOption.PARTY_SLEEP, ChatCopyOption.PARTY_REJOIN));
            addPartyGroup(body, "profile", List.of(ChatCopyOption.PARTY_LEVEL, ChatCopyOption.PARTY_MAGICAL_POWER));
            addPartyGroup(body, "mining_fiesta", List.of(ChatCopyOption.PARTY_GLOSSY, ChatCopyOption.PARTY_MINERALS));
            var slayer = ChatCopyOption.PARTY_SLAYER;
            Component label = optionLabel(PARTY, slayer);
            if (matches(Section.PARTY, label)) {
                addRow(body, Section.PARTY, slayer, label, () -> chatToggle(label, slayer), Section.PARTY.master::enabled);
            }
        });
        addSection(options, Section.PETS, body -> {
            var option = ChatCopyOption.PET_HIGHLIGHT_COLOR;
            Component label = optionLabel(Section.PETS.labelKey + ".", option);
            if (matches(Section.PETS, label)) {
                addRow(body, Section.PETS, option, label, () -> petHighlightColor(label), Section.PETS.master::enabled);
            }
        });
        addSection(options, Section.SLOT_LOCKING, body -> {});
        addSection(options, Section.SLOT_BINDING, body -> {});
        addSection(options, Section.MISSING_ENCHANTS, body -> {
            var option = ChatCopyOption.ENCHANTS_REQUIRE_SHIFT;
            Component label = optionLabel(SETTINGS, option);
            if (matches(Section.MISSING_ENCHANTS, label)) {
                addRow(body, Section.MISSING_ENCHANTS, option, label, () -> chatToggle(label, option),
                        () -> ChatCopyOption.MISSING_ENCHANTS.enabled() || ChatCopyOption.ENCHANTMENT_UPGRADES.enabled());
            }
        });
        addSection(options, Section.ENCHANTMENT_UPGRADES, body -> {});
        addSection(options, Section.DUNGEONS, body -> {
            for (var option : List.of(ChatCopyOption.GLOWING_DRAGONS, ChatCopyOption.DRAGON_AIM_WAYPOINTS,
                    ChatCopyOption.ARROW_STACK_WAYPOINTS)) {
                Component label = optionLabel(SETTINGS + "dungeons.", option);
                if (matches(Section.DUNGEONS, label)) {
                    addRow(body, Section.DUNGEONS, option, label, () -> chatToggle(label, option),
                            Section.DUNGEONS.master::enabled);
                }
            }
            addPositionalMessages(body);
        });
        addSection(options, Section.DUNGEON_EXTRAS, body -> {
            for (var setting : dungeonExtras) {
                String key = setting.translationKey();
                Component label = Component.translatable(key);
                if (matches(Section.DUNGEON_EXTRAS, label) && (!newFeaturesOnly || version.equals(setting.addedInVersion()))) {
                    addSetting(body, key, label, () -> switch (setting.control()) {
                        case TOGGLE -> toggle(label, CycleButton.onOffBuilder(false),
                                () -> setting.value().getAsInt() == 1, enabled -> setting.update().accept(enabled ? 1 : 0));
                        case COLOR -> hexColor(label, setting.value(), setting.update(), () -> true);
                    }, () -> true, TEXT);
                }
            }
        });
        addSection(options, Section.ALWAYS_NIGHT, body -> {});
        boolean hasHighlights = newFeaturesOnly && addReleaseHighlights(options);

        favoriteRows.arrangeElements();
        if (favoriteRows.getHeight() > 0) {
            LinearLayout withFavorites = LinearLayout.vertical();
            withFavorites.addChild(favoriteGroup, cell -> cell.paddingBottom(8));
            withFavorites.addChild(options);
            options = withFavorites;
        } else {
            favoriteGroup = null;
        }
        favoritesLink.active = favorites.hasFavorites();
        newFeaturesLink.setMessage(Component.translatable(SETTINGS + (newFeaturesOnly ? "all_settings" : "new_features")));

        if (sections.isEmpty() && !hasHighlights) {
            options.addChild(label(Component.translatable(SETTINGS + "no_results"), rowWidth, MUTED));
        } else if (!newFeaturesOnly && query.isBlank()) {
            // Give the last section enough room to reach the top when selected in the sidebar.
            var last = sections.get(Section.ALWAYS_NIGHT);
            last.arrangeElements();
            options.addChild(SpacerElement.height(Math.max(0, contentHeight - last.getHeight() - 8)));
        }

        refresh();
        ScrollableLayout scrollable = new ScrollableLayout(minecraft, options, contentHeight,
                ScrollableLayout.ReserveStrategy.RIGHT);
        scrollable.arrangeElements();
        scrollable.setX(contentLeft);
        scrollable.setY(CONTENT_TOP);
        scrollable.visitWidgets(widget -> pane = (AbstractScrollArea) addRenderableWidget(widget));
    }

    private void addPositionalMessages(LinearLayout body) {
        var option = ChatCopyOption.POSITIONAL_MESSAGES;
        String prefix = SETTINGS + "dungeons.";
        Component title = optionLabel(prefix, option);
        boolean matchesTitle = matches(Section.DUNGEONS, title);
        if (matchesTitle) {
            addRow(body, Section.DUNGEONS, option, title, () -> chatToggle(title, option),
                    Section.DUNGEONS.master::enabled);
        }
        for (var trigger : Trigger.values()) {
            Component label = optionLabel(prefix, trigger);
            if (matchesTitle || matches(Section.DUNGEONS, label)) {
                addRow(body, Section.DUNGEONS, trigger, label, () -> positionMessage(trigger, label), option::enabled);
            }
        }
    }

    private LayoutElement positionMessage(Trigger trigger, Component label) {
        var messages = VellumClient.positionMessages();
        var enabled = toggle(label, CycleButton.onOffBuilder(true), () -> messages.enabled(trigger),
                value -> messages.setEnabled(trigger, value));
        enabled.setWidth(Math.min(36, Math.max(1, (controlWidth - 4) / 2)));
        var field = new EditBox(font, 0, 0, Math.max(1, controlWidth - enabled.getWidth() - 4), 20, label);
        field.setMaxLength(PositionMessageSettings.MAX_MESSAGE_LENGTH);
        field.setValue(messages.get(trigger));
        field.setResponder(value -> {
            messages.set(trigger, value);
            refresh();
            queueAutosave();
        });
        refreshControls.add(() -> {
            field.setEditable(ChatCopyOption.POSITIONAL_MESSAGES.enabled());
            String saved = messages.get(trigger);
            if (!field.isFocused() && !saved.equals(field.getValue())) field.setValue(saved);
        });
        var controls = LinearLayout.horizontal().spacing(4);
        controls.addChild(enabled);
        controls.addChild(field);
        return controls;
    }

    private void addPartyGroup(LinearLayout body, String group, List<ChatCopyOption> choices) {
        Component title = Component.translatable(PARTY + group);
        if (newFeaturesOnly && choices.stream().noneMatch(option -> ReleaseFeatures.includes(version, option))) return;
        if (!matches(Section.PARTY, title) && choices.stream().noneMatch(option -> matches(Section.PARTY,
                optionLabel(PARTY, option)))) return;
        addSetting(body, PARTY + group, title, () -> {
            var button = Button.builder(Component.empty(), anchor -> openPartyDropdown(anchor, choices))
                    .size(Math.min(controlWidth, 82), 20).build();
            refreshControls.add(() -> {
                long selected = choices.stream().filter(option -> chatCopy.get(option) == 1).count();
                button.setMessage(Component.translatable(PARTY + "group", selected, choices.size()));
            });
            return button;
        }, Section.PARTY.master::enabled, TEXT);
    }

    private void openPartyDropdown(Button anchor, List<ChatCopyOption> options) {
        int padding = 6;
        int popupWidth = Math.min(width - 2 * padding, Math.max(anchor.getWidth(), 180));
        int x = Math.clamp(anchor.getX(), padding, width - popupWidth - padding);
        var choices = new ArrayList<Checkbox>();
        int popupHeight = padding;
        for (var option : options) {
            Component label = optionLabel(PARTY, option);
            var choice = Checkbox.builder(label, font).maxWidth(popupWidth - 2 * padding)
                    .selected(chatCopy.get(option) == 1)
                    .onValueChange((checkbox, checked) -> {
                        chatCopy.set(option, checked ? 1 : 0);
                        refresh();
                        queueAutosave();
                    }).build();
            choice.setTooltip(Tooltip.create(Component.translatable(PARTY
                    + option.name().toLowerCase(Locale.ROOT) + ".tooltip")));
            choices.add(choice);
            popupHeight += choice.getHeight() + padding;
        }
        int below = anchor.getY() + anchor.getHeight() + 2;
        int y = below + popupHeight <= height - padding ? below : anchor.getY() - popupHeight - 2;
        y = Math.clamp(y, padding, Math.max(padding, height - popupHeight - padding));
        int choiceY = y + padding;
        for (var choice : choices) {
            choice.setPosition(x + padding, choiceY);
            choiceY += choice.getHeight() + padding;
            addWidget(choice);
        }
        partyDropdown = new PartyDropdown(x, y, popupWidth, popupHeight, choices);
    }

    private void closePartyDropdown() {
        if (partyDropdown == null) return;
        if (partyDropdown.choices().contains(getFocused())) clearFocus();
        partyDropdown.choices().forEach(this::removeWidget);
        partyDropdown = null;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (partyDropdown == null) return super.mouseClicked(event, doubleClick);
        if (!partyDropdown.contains(event.x(), event.y())) {
            closePartyDropdown();
        } else {
            for (var choice : partyDropdown.choices()) {
                if (choice.mouseClicked(event, doubleClick)) {
                    setFocused(choice);
                    break;
                }
            }
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (partyDropdown != null) return true;
        if (pane != null && pane.isMouseOver(mouseX, mouseY)) {
            for (var field : colorFields) {
                if (field.mouseScrolled(mouseX, mouseY, horizontal, vertical)) return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, horizontal, vertical);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (partyDropdown == null) return super.keyPressed(event);
        var choices = partyDropdown.choices();
        if (event.isEscape()) {
            closePartyDropdown();
        } else if (event.isCycleFocus()) {
            int current = choices.indexOf(getFocused());
            int next = current < 0 ? (event.hasShiftDown() ? choices.size() - 1 : 0)
                    : Math.floorMod(current + (event.hasShiftDown() ? -1 : 1), choices.size());
            setFocused(choices.get(next));
        } else if (getFocused() instanceof Checkbox choice) {
            choice.keyPressed(event);
        }
        return true;
    }

    private boolean addReleaseHighlights(LinearLayout options) {
        String term = query.strip().toLowerCase(Locale.ROOT);
        var heading = Component.translatable("screen.vellum.release.highlights");
        var details = ReleaseFeatures.highlights(version).stream().map(Component::translatable)
                .filter(detail -> contains(detail, term) || contains(heading, term)).toList();
        if (details.isEmpty()) return false;
        LinearLayout group = LinearLayout.vertical().spacing(4);
        int textWidth = rowWidth - 12;
        group.addChild(label(heading.withStyle(ChatFormatting.BOLD), textWidth, COPPER));
        for (var detail : details) {
            group.addChild(label(detail, textWidth, TEXT));
        }
        options.addChild(group, cell -> cell.paddingLeft(6).paddingRight(6).paddingBottom(8));
        return true;
    }

    private void addSection(LinearLayout options, Section section, Consumer<LinearLayout> populate) {
        LinearLayout body = LinearLayout.vertical();
        int previousRows = rows.size();
        populate.accept(body);
        if (rows.size() != previousRows || section.master != null && matches(section, section.label())
                && (!newFeaturesOnly || ReleaseFeatures.includes(version, section.master))) {
            LinearLayout group = LinearLayout.vertical();
            Component title = section.label();
            if (section.master == null) {
                group.addChild(label(title.copy().withStyle(ChatFormatting.BOLD), rowWidth - 12, COPPER), cell -> cell.padding(6));
            } else {
                addSetting(group, section.labelKey, title, () -> toggle(title, CycleButton.onOffBuilder(false),
                        section.master::enabled, enabled -> chatCopy.set(section.master, enabled ? 1 : 0)), () -> true, COPPER);
            }
            group.addChild(body);
            options.addChild(group, cell -> cell.paddingBottom(8));
            sections.put(section, group);
        }
    }

    private void addHeldItemSliders(LinearLayout body, Section section, String unit, HeldItemOption... group) {
        for (HeldItemOption option : group) {
            Component label = optionLabel(HELD_ITEM, option);
            if (matches(section, label)) {
                addRow(body, section, option, label, () -> slider(label, unit, option,
                        () -> heldItems.get(option), value -> heldItems.set(option, value)), section.master::enabled);
            }
        }
    }

    private void addChatOptions(LinearLayout body) {
        for (ChatCopyOption option : ChatCopyOption.values()) {
            if (outsideChatOptions(option)) {
                continue;
            }
            Component label = optionLabel(CHAT + ".", option);
            if (!matches(Section.CHAT, label)) {
                continue;
            }
            switch (option) {
                case CHAT_ARCHIVE -> addRow(body, Section.CHAT, option, label, () -> chatToggle(label, option),
                        () -> true);
                case COPY_SINGLE_LINE -> addRow(body, Section.CHAT, option, label,
                        () -> chatToggle(label, option), ChatCopyOption.CTRL_CLICK_COPY::enabled);
                case DUPLICATE_DISTANCE -> addRow(body, Section.CHAT, option, label,
                        () -> slider(label, "", option, () -> chatCopy.get(option),
                                value -> chatCopy.set(option, value)),
                        () -> Section.CHAT.master.enabled() && ChatCopyOption.COMPACT_DUPLICATES.enabled());
                default -> addRow(body, Section.CHAT, option, label, () -> chatToggle(label, option),
                        () -> Section.CHAT.master.enabled());
            }
        }
    }

    private static boolean outsideChatOptions(ChatCopyOption option) {
        return switch (option) {
            case PLAYER_SIZING, ITEM_ROTATION, ITEM_TRANSFORM, ITEM_SWING, CHAT, DUNGEONS,
                    GLOWING_DRAGONS, DRAGON_AIM_WAYPOINTS, ARROW_STACK_WAYPOINTS, ALWAYS_NIGHT,
                    SLOT_LOCKING, SLOT_BINDING, MISSING_ENCHANTS, ENCHANTMENT_UPGRADES, ENCHANTS_REQUIRE_SHIFT,
                    ACTIVE_PET_HIGHLIGHT, PET_HIGHLIGHT_COLOR, PET_HIGHLIGHT_ALPHA, PARTY_COMMANDS, PARTY_HELP, PARTY_VERSION, PARTY_SLEEP, PARTY_REJOIN,
                    PARTY_LEVEL, PARTY_MAGICAL_POWER, PARTY_FIESTA, PARTY_GLOSSY, PARTY_MINERALS, PARTY_SLAYER,
                    POSITIONAL_MESSAGES -> true;
            default -> false;
        };
    }

    private static Component optionLabel(String prefix, Enum<?> option) {
        return Component.translatable(prefix + option.name().toLowerCase(Locale.ROOT));
    }

    private boolean matches(Section section, Component label) {
        String term = query.strip().toLowerCase(Locale.ROOT);
        return contains(label, term) || contains(section.label(), term)
                || section.heldItem() && contains(Component.translatable(SETTINGS + "held_item"), term);
    }

    private static boolean contains(Component label, String term) {
        return label.getString().toLowerCase(Locale.ROOT).contains(term);
    }

    private LayoutElement slider(Component label, String unit, IntegerSettings.Option option,
                                 IntSupplier read, IntConsumer write) {
        return sliderControls(controlWidth, label, unit, option, read, value -> {
            write.accept(value);
            refresh();
        }, refreshControls::add);
    }

    private CycleButton<Boolean> chatToggle(Component label, ChatCopyOption option) {
        var builder = option == ChatCopyOption.CLOCK_TIME
                ? CycleButton.booleanBuilder(Component.translatable(SETTINGS + "clock_time"),
                        Component.translatable(SETTINGS + "time_ago"), false)
                : CycleButton.onOffBuilder(false);
        return toggle(label, builder, () -> chatCopy.get(option) == 1,
                enabled -> chatCopy.set(option, enabled ? 1 : 0));
    }

    private LayoutElement petHighlightColor(Component label) {
        return hexColor(label, ChatCopyOption::petHighlightArgb, color -> {
            chatCopy.set(ChatCopyOption.PET_HIGHLIGHT_COLOR, color & 0xFFFFFF);
            chatCopy.set(ChatCopyOption.PET_HIGHLIGHT_ALPHA, color >>> 24);
        }, Section.PETS.master::enabled);
    }

    private LayoutElement hexColor(Component label, IntSupplier read, IntConsumer update, BooleanSupplier enabled) {
        var swatch = new StringWidget(14, 14, Component.empty(), font) {
            @Override
            public void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
                int x = getX();
                int y = getY();
                graphics.fill(x, y, x + 14, y + 14, 0xFFA89384);
                graphics.fill(x + 1, y + 1, x + 13, y + 13, 0xFF555555);
                graphics.fill(x + 1, y + 1, x + 7, y + 7, 0xFF999999);
                graphics.fill(x + 7, y + 7, x + 13, y + 13, 0xFF999999);
                graphics.fill(x + 1, y + 1, x + 13, y + 13, read.getAsInt());
            }
        };
        int fieldWidth = Math.max(font.width("00000000") + 9, Math.min(controlWidth, 82) - 16);
        var field = new HexColorField(font, fieldWidth, label, read.getAsInt(), color -> {
            if (color == read.getAsInt()) return;
            update.accept(color);
            refresh();
            queueAutosave();
        });
        colorFields.add(field);
        refreshControls.add(() -> {
            field.setEditable(enabled.getAsBoolean());
            field.setColor(read.getAsInt());
        });
        var control = LinearLayout.horizontal().spacing(2);
        control.defaultCellSetting().alignVerticallyMiddle();
        control.addChild(swatch);
        control.addChild(field);
        return control;
    }

    private CycleButton<Boolean> toggle(Component label, CycleButton.Builder<Boolean> builder,
                                        BooleanSupplier read, Consumer<Boolean> update) {
        var control = builder.displayOnlyValue().create(0, 0, Math.min(controlWidth, 82), 20, label,
                (button, enabled) -> {
                    update.accept(enabled);
                    refresh();
                    queueAutosave();
                });
        refreshControls.add(() -> control.setValue(read.getAsBoolean()));
        return control;
    }

    private void addRow(LinearLayout body, Section section, Enum<?> option, Component label,
                        Supplier<LayoutElement> createControl,
                        BooleanSupplier enabled) {
        if (newFeaturesOnly && !ReleaseFeatures.includes(version, option)) return;
        String key = section.labelKey + "." + option.name().toLowerCase(Locale.ROOT);
        addSetting(body, key, label, createControl, enabled, TEXT);
    }

    private void addSetting(LinearLayout body, String key, Component label, Supplier<LayoutElement> createControl,
                            BooleanSupplier enabled, int color) {
        Component title = color == COPPER ? label.copy().withStyle(ChatFormatting.BOLD) : label;
        FrameLayout original = body.addChild(settingRow(key, label, title, createControl.get(), enabled, color));
        if (color == TEXT) {
            rows.add(original);
        }
        if (!newFeaturesOnly && query.isBlank() && favorites.contains(key)) {
            rows.add(favoriteRows.addChild(settingRow(key, label, label, createControl.get(), enabled, TEXT)));
        }
    }

    private FrameLayout settingRow(String key, Component label, Component title, LayoutElement control,
                                   BooleanSupplier enabled, int color) {
        Tooltip help = Tooltip.create(Component.translatable(key + ".tooltip"));
        control.visitWidgets(widget -> widget.setTooltip(help));
        refreshControls.add(() -> control.visitWidgets(widget -> {
            if (!(widget instanceof StringWidget)) widget.active = enabled.getAsBoolean();
        }));
        return rowLayout(title, control, star(key, label), color, help);
    }

    private Button star(String key, Component label) {
        boolean favorite = favorites.contains(key);
        Component action = Component.translatable(SETTINGS + (favorite ? "unfavorite" : "favorite"), label);
        Component hint = Component.translatable(SETTINGS + (favorite ? "unfavorite_hint" : "favorite_hint"));
        return Button.builder(Component.literal(favorite ? "★" : "☆"), button -> {
            favorites.toggle(key);
            queueAutosave();
            minecraft.schedule(() -> {
                if (minecraft.gui.screen() == this) {
                    double scroll = pane.scrollAmount();
                    rebuildOptions();
                    pane.setScrollAmount(scroll);
                }
            });
        }).size(STAR_WIDTH, 20).tooltip(Tooltip.create(hint))
                .createNarration(ignored -> action.copy()).build();
    }

    private FrameLayout rowLayout(Component title, LayoutElement control, Button star, int color, Tooltip help) {
        FrameLayout frame = new FrameLayout(rowWidth, 26);
        LinearLayout actions = LinearLayout.horizontal().spacing(4);
        actions.addChild(control);
        actions.addChild(star);
        int labelWidth = rowWidth - controlWidth - STAR_WIDTH - 22;
        MultiLineTextWidget titleWidget = label(title, labelWidth < 76 ? rowWidth - 12 : labelWidth, color);
        titleWidget.setTooltip(help);
        if (labelWidth < 76) {
            var stack = LinearLayout.vertical().spacing(4);
            stack.addChild(titleWidget);
            stack.addChild(actions);
            frame.addChild(stack, cell -> cell.padding(6).alignHorizontallyLeft());
        } else {
            frame.addChild(titleWidget, cell -> cell.paddingLeft(6).alignHorizontallyLeft());
            frame.addChild(actions, cell -> cell.paddingRight(6).alignHorizontallyRight());
        }
        return frame;
    }

    private MultiLineTextWidget label(Component text, int width, int color) {
        return new MultiLineTextWidget(text.copy().withColor(color), font).setMaxWidth(Math.max(1, width));
    }

    private void refresh() {
        refreshControls.forEach(Runnable::run);
    }

    private void resetSearch() {
        if (query.isEmpty()) rebuildOptions();
        else search.setValue("");
    }

    private void jumpTo(Section section) {
        if (newFeaturesOnly || !query.isEmpty()) {
            newFeaturesOnly = false;
            resetSearch();
        }
        pane.setScrollAmount((int) pane.scrollAmount() + sections.get(section).getY() - CONTENT_TOP);
    }

    private Section currentSection() {
        Section current = Section.PLAYER;
        for (var entry : sections.entrySet()) {
            if (entry.getValue().getY() <= CONTENT_TOP) {
                current = entry.getKey();
            }
        }
        return current;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        drawSettingsBackground(graphics, width, height, sidebarWidth);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        graphics.text(font, title.copy().withStyle(ChatFormatting.BOLD), INSET, 15, TEXT);
        graphics.text(font, Component.translatable(SETTINGS + "held_item"), INSET + 4, heldItemLabelY, MUTED);
        graphics.enableScissor(contentLeft, CONTENT_TOP, width, CONTENT_TOP + contentHeight);
        if (favoriteGroup != null) {
            drawGroup(graphics, favoriteGroup);
        }
        sections.values().forEach(group -> drawGroup(graphics, group));
        for (FrameLayout row : rows) {
            graphics.fill(contentLeft + 6, row.getY(), contentLeft + rowWidth - 6, row.getY() + 1, 0xFF473834);
        }
        graphics.disableScissor();
        super.extractRenderState(graphics, partyDropdown == null ? mouseX : -1,
                partyDropdown == null ? mouseY : -1, delta);
        if (hasSaveFailure()) {
            graphics.text(font, Component.translatable(SETTINGS + "save_failed"), INSET, height - 19, 0xFFFF8B81);
        } else {
            graphics.text(font, font.plainSubstrByWidth(presetStatus.getString(), Math.max(0, width - 3 * INSET - 64)),
                    INSET, height - 19, TEXT);
        }
        if (partyDropdown != null) {
            graphics.nextStratum();
            int x = partyDropdown.x();
            int y = partyDropdown.y();
            int w = partyDropdown.width();
            int h = partyDropdown.height();
            graphics.fill(x, y, x + w, y + h, 0xFF292320);
            graphics.outline(x, y, w, h, 0xFF634539);
            for (var choice : partyDropdown.choices()) choice.extractRenderState(graphics, mouseX, mouseY, delta);
        }
    }

    private void drawGroup(GuiGraphicsExtractor graphics, LinearLayout group) {
        int y = group.getY();
        graphics.fill(contentLeft, y, contentLeft + rowWidth, y + group.getHeight(), 0x752A2422);
        graphics.fill(contentLeft, y, contentLeft + 2, y + group.getHeight(), 0xFF634539);
    }

    @Override
    protected void saveSettings() throws IOException {
        scales.save();
        heldItems.save();
        chatCopy.save();
        VellumClient.positionMessages().save();
        favorites.save();
    }

    private final class SectionLink extends Button {
        private final Section section;

        private SectionLink(int x, int y, int width, int height, Section section) {
            super(x, y, width, height, section.label(), button -> jumpTo(section), DEFAULT_NARRATION);
            this.section = section;
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
            boolean selected = !newFeaturesOnly && query.isBlank() && section == currentSection();
            boolean focused = isHoveredOrFocused();
            int x = getX();
            int y = getY();
            if (selected || focused) {
                graphics.fill(x, y, x + getWidth(), y + getHeight(), selected ? 0xFF53372E : 0xFF392E2A);
                graphics.fill(x, y, x + 2, y + getHeight(), selected ? COPPER : MUTED);
            }
            var text = font.plainSubstrByWidth(getMessage().getString(), getWidth() - 9);
            graphics.text(font, text, x + 4, y + (getHeight() - font.lineHeight) / 2,
                    selected ? COPPER : focused ? TEXT : MUTED);
        }
    }
}
