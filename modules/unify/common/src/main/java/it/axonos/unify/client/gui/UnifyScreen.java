package it.axonos.unify.client.gui;

import it.axonos.core.client.gui.AxonButton;
import it.axonos.core.client.gui.AxonDrawHelper;
import it.axonos.core.client.gui.AxonScreen;
import it.axonos.core.client.gui.AxonSearchBox;
import it.axonos.core.client.gui.AxonTheme;
import it.axonos.core.platform.ModInfo;
import it.axonos.core.platform.Services;
import it.axonos.unify.client.AxonUnifyClient;
import it.axonos.unify.client.ClientUnify;
import it.axonos.unify.model.MaterialGroup;
import it.axonos.unify.model.MaterialGroups;
import it.axonos.unify.model.UnifySettings;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;


public final class UnifyScreen extends AxonScreen implements MaterialList.Choices {

    static final int ACCENT = AxonTheme.ACCENT_CORE;
    private static final int PAD = AxonTheme.GRID * 2;
    private static final int MAX_WIDTH = 560;

    private enum Filter {
        ALL("Show: all"),
        OPEN("Show: to choose"),
        CHOSEN("Show: chosen");

        private final String label;

        Filter(String label) {
            this.label = label;
        }
    }

    private UnifySettings draft = ClientUnify.settings().copy();
    private UnifySettings base = draft.copy();
    private String focus;
    private String query = "";
    private Filter filter = Filter.ALL;
    private double scroll;
    private boolean applying;
    private Map<String, Integer> modCounts = Map.of();
    @Nullable
    private MaterialList list;
    @Nullable
    private AxonButton applyButton;

    public UnifyScreen(@Nullable Screen parent, String focus) {
        super(Component.literal("Unify materials"), ACCENT, parent);
        this.focus = focus;
    }

    public static void onSettingsChanged(@Nullable Screen screen) {
        UnifyScreen editor = editorOf(screen);
        if (editor != null && editor.applying) {
            editor.draft = ClientUnify.settings().copy();
            editor.base = editor.draft.copy();
            editor.refresh();
        }
    }

    public static void onApplied(@Nullable Screen screen, boolean success) {
        UnifyScreen editor = editorOf(screen);
        if (editor != null) {
            editor.applying = false;
            editor.refresh();
        }
    }

    @Nullable
    private static UnifyScreen editorOf(@Nullable Screen screen) {
        return screen instanceof UnifyScreen editor ? editor
            : screen instanceof UnifyOptionsScreen options ? options.editor()
            : screen instanceof PreferModScreen mods ? mods.editor() : null;
    }

    UnifySettings draft() {
        return draft;
    }

    static String modName(String id) {
        return Services.PLATFORM.getLoadedMods().stream().filter(mod -> mod.modId().equals(id)).map(ModInfo::displayName).findFirst()
            .orElse(id.equals("minecraft") ? "Minecraft" : id);
    }

    @Override
    protected void initContent() {
        modCounts = MaterialGroups.countByMod(ClientUnify.groups());
        int panelWidth = Math.min(MAX_WIDTH, width - 2 * PAD);
        int x = (width - panelWidth) / 2;
        int y = contentY() + PAD;
        int filterWidth = 0;
        for (Filter value : Filter.values()) {
            filterWidth = Math.max(filterWidth, AxonButton.preferredWidth(Component.literal(value.label)));
        }
        AxonSearchBox search = new AxonSearchBox(font, x, y, panelWidth - filterWidth - PAD, Component.literal("Search, or @mod"));
        search.setValue(query);
        search.onQueryChanged(text -> {
            query = text;
            focus = "";
            refresh();
        });
        addRenderableWidget(search);
        addRenderableWidget(AxonButton.secondary(Component.literal(filter.label), button -> {
            filter = Filter.values()[(filter.ordinal() + 1) % Filter.values().length];
            focus = "";
            button.setMessage(Component.literal(filter.label));
            refresh();
        }).at(x + panelWidth - filterWidth, y).size(filterWidth, AxonTheme.CONTROL_HEIGHT));

        int top = y + AxonTheme.CONTROL_HEIGHT + PAD;
        if (list != null) {
            scroll = list.getScroll();
        }
        list = addRenderableWidget(new MaterialList(x, top, panelWidth, contentY() + contentHeight() - PAD - top, ACCENT, this));

        addActionLeft(AxonButton.secondary(Component.literal("Fill the rest"), button -> fillTheRest()));
        addActionLeft(AxonButton.secondary(Component.literal("Prefer a mod"), button -> open(new PreferModScreen(this))));
        addActionLeft(AxonButton.secondary(Component.literal("Options"), button -> open(new UnifyOptionsScreen(this))));
        applyButton = addActionRight(AxonButton.primary(Component.literal("Applying..."), ACCENT, button -> apply()));
        refresh();
        list.setScroll(scroll);
        if (!focus.isEmpty()) {
            ClientUnify.groups().stream().filter(group -> group.tag().equals(focus)).findFirst().ifPresent(group -> {
                list.setSelected(group);
                list.scrollToSelected();
            });
        }
    }

    private void open(Screen screen) {
        if (minecraft != null) {
            minecraft.gui.setScreen(screen);
        }
    }

    void refresh() {
        if (list == null || applyButton == null) {
            return;
        }
        String text = query.trim().toLowerCase(Locale.ROOT);
        list.setItems(ClientUnify.groups().stream().filter(this::passesFilter).filter(group -> matches(group, text)).toList());
        applyButton.active = !applying && hasChanges();
        applyButton.setMessage(Component.literal(applying ? "Applying..." : "Apply"));
        long chosen = ClientUnify.groups().stream().filter(group -> chosen(group) != null).count();
        setStatusHint(Component.literal(chosen + " of " + ClientUnify.groups().size() + " chosen"));
    }

    private boolean passesFilter(MaterialGroup group) {
        return filter == Filter.ALL || filter == Filter.CHOSEN == (chosen(group) != null);
    }

    private static boolean matches(MaterialGroup group, String text) {
        if (text.startsWith("@")) {
            String mod = text.substring(1);
            return group.items().stream().map(MaterialGroup::namespace)
                .anyMatch(id -> id.contains(mod) || modName(id).toLowerCase(Locale.ROOT).contains(mod));
        }
        String name = (group.materialName() + " " + group.formName() + " " + group.tag()).toLowerCase(Locale.ROOT);
        return List.of(text.split("\\s+")).stream().allMatch(word -> name.contains(word)
            || group.items().stream().anyMatch(item -> MaterialList.icon(item).getHoverName().getString().toLowerCase(Locale.ROOT).contains(word)));
    }

    private boolean hasChanges() {
        return !draft.sameAs(ClientUnify.settings());
    }

    private void fillTheRest() {
        for (MaterialGroup group : ClientUnify.groups()) {
            if (chosen(group) == null && MaterialGroups.isClearCut(group)) {
                draft.choices.put(group.tag(), MaterialGroups.suggest(group, modCounts));
            }
        }
        refresh();
    }

    void preferMod(String mod) {
        for (MaterialGroup group : ClientUnify.groups()) {
            itemOf(group, mod).ifPresent(item -> draft.choices.put(group.tag(), item));
        }
        refresh();
    }

    private static java.util.Optional<String> itemOf(MaterialGroup group, String mod) {
        return group.items().stream().filter(item -> MaterialGroup.namespace(item).equals(mod)).findFirst();
    }

    @Override
    protected String historyModule() {
        return "unify";
    }

    @Override
    public void onHistoryChanged() {
        UnifySettings fresh = ClientUnify.settings().copy();
        for (MaterialGroup group : ClientUnify.groups()) {
            String wanted = draft.choices.get(group.tag());
            if (!Objects.equals(wanted, base.choices.get(group.tag()))) {
                if (wanted == null) {
                    fresh.choices.remove(group.tag());
                } else {
                    fresh.choices.put(group.tag(), wanted);
                }
            }
        }
        if (draft.hideInViewers != base.hideInViewers) {
            fresh.hideInViewers = draft.hideInViewers;
        }
        if (draft.convertInventories != base.convertInventories) {
            fresh.convertInventories = draft.convertInventories;
        }
        draft = fresh;
        base = ClientUnify.settings().copy();
        refresh();
    }

    private void apply() {
        applying = true;
        refresh();
        AxonUnifyClient.apply(draft);
    }

    @Override
    @Nullable
    public String chosen(MaterialGroup group) {
        String item = draft.choices.get(group.tag());
        return item != null && group.items().contains(item) ? item : null;
    }

    @Override
    public void choose(MaterialGroup group, @Nullable String item, boolean everyForm) {
        if (applying) {
            return;
        }
        if (item == null) {
            draft.choices.remove(group.tag());
        } else {
            draft.choices.put(group.tag(), item);
        }
        if (everyForm && item != null) {
            String mod = MaterialGroup.namespace(item);
            ClientUnify.groups().stream().filter(other -> !other.tag().equals(group.tag()) && other.material().equals(group.material()))
                .forEach(other -> itemOf(other, mod).ifPresent(same -> draft.choices.put(other.tag(), same)));
        }
        refresh();
    }

    @Override
    public void showTooltip(GuiGraphicsExtractor graphics, MaterialGroup group, String item) {
        boolean isChosen = item.equals(chosen(group));
        AxonDrawHelper.showTooltip(graphics, List.of(
            MaterialList.icon(item).getHoverName(),
            Component.literal(modName(MaterialGroup.namespace(item))).withStyle(ChatFormatting.BLUE),
            Component.literal(isChosen ? "Kept. Click to leave this material as it was." : "Click to keep this one.").withStyle(ChatFormatting.GRAY),
            Component.literal("Shift + click: same mod for all " + group.materialName().toLowerCase(Locale.ROOT) + ".").withStyle(ChatFormatting.GRAY)));
    }

    @Override
    protected void renderContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        if (list != null && list.getItems().isEmpty()) {
            String text = ClientUnify.groups().isEmpty() ? "No material comes from more than one mod." : "Nothing matches.";
            AxonDrawHelper.drawCenteredText(graphics, font, text, width / 2, list.getY() + list.getHeight() / 2, AxonTheme.TEXT_SECONDARY);
        }
    }

    @Override
    public void onClose() {
        if (!applying && hasChanges() && minecraft != null) {
            minecraft.gui.setScreen(new ConfirmScreen(leave -> {
                if (leave) {
                    super.onClose();
                } else {
                    minecraft.gui.setScreen(this);
                }
            }, Component.literal("Leave without applying?"), Component.literal("The choices you just made will be lost."),
                Component.literal("Leave"), CommonComponents.GUI_BACK));
            return;
        }
        super.onClose();
    }
}
