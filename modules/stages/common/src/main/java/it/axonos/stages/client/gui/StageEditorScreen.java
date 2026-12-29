package it.axonos.stages.client.gui;

import it.axonos.core.client.gui.AxonButton;
import it.axonos.core.client.gui.AxonDrawHelper;
import it.axonos.core.client.gui.AxonScreen;
import it.axonos.core.client.gui.AxonScrollList;
import it.axonos.core.client.gui.AxonSearchBox;
import it.axonos.core.client.gui.AxonTabBar;
import it.axonos.core.client.gui.AxonTheme;
import it.axonos.core.client.gui.AxonToggle;
import it.axonos.stages.AxonStagesCommon;
import it.axonos.stages.client.AxonStagesClient;
import it.axonos.stages.client.ClientStages;
import it.axonos.stages.client.Machines;
import it.axonos.stages.client.StageClientListener;
import it.axonos.stages.client.gui.StageCandidates.Candidate;
import it.axonos.stages.client.gui.StageCandidates.Source;
import it.axonos.stages.model.LockType;
import it.axonos.stages.model.Selector;
import it.axonos.stages.model.StageDefinition;
import it.axonos.stages.model.UnlockCondition;
import it.axonos.stages.network.StageEditPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;


public final class StageEditorScreen extends AxonScreen implements StageClientListener {

    private static final int PAD = AxonTheme.GRID * 2;
    private static final int GAP = AxonTheme.GRID;
    private static final int CONTROL = AxonTheme.CONTROL_HEIGHT;
    private static final int ROW = 24;
    private static final int STAGE_ROW = 28;
    private static final int LABEL_WIDTH = 66;
    private static final long CONFIRM_MS = 3000;
    private static final long TOAST_MS = 6000;

    private static final int TAB_GENERAL = 0;
    private static final int TAB_LOCKS = 1;
    private static final int TAB_UNLOCK = 2;

    private enum Picking {
        NONE,
        LOCK,
        CONDITION,
        ICON,
        REQUIRES
    }

    private record Rect(int x, int y, int w, int h) {
        int right() {
            return x + w;
        }

        int bottom() {
            return y + h;
        }
    }

    private record Label(String text, int x, int y, int w) {
    }

    private String query = "";
    private boolean showEditor;
    private int tab = TAB_GENERAL;
    private LockType lockType = LockType.RECIPES;
    @Nullable
    private StageDefinition draft;
    private boolean isNew;
    private boolean dirty;
    private boolean saving;
    private Picking picking = Picking.NONE;
    private String pickQuery = "";
    private int pickTab;
    private String pickMod = "";
    private String queryBeforeMods = "";
    private boolean choosingMod;
    private int selectedLock = -1;
    private int selectedCondition = -1;
    private String toast = "";
    private long toastUntil;
    @Nullable
    private String pendingSwitch;
    private long pendingSwitchUntil;
    private long deleteConfirmUntil;
    private long closeConfirmUntil;
    private final Map<Source, List<Candidate>> candidates = new HashMap<>();

    @Nullable
    private AxonScrollList<StageDefinition> stageList;
    @Nullable
    private AxonScrollList<Candidate> pickList;
    private double pickScroll;
    @Nullable
    private Rect browserRect;
    @Nullable
    private Rect editorRect;
    private List<Machines.Process> hoveredMachines = List.of();
    private final List<Label> labels = new ArrayList<>();

    public StageEditorScreen(@Nullable Screen parent) {
        super(Component.literal(AxonStagesCommon.MOD_NAME), StageIcons.ACCENT, parent);
    }

    public static StageEditorScreen open(@Nullable Screen parent, String focus) {
        StageEditorScreen screen = new StageEditorScreen(parent);
        StageDefinition stage = ClientStages.index().stage(focus);
        if (stage != null) {
            screen.draft = stage.copy();
            screen.showEditor = true;
            screen.tab = TAB_LOCKS;
        }
        return screen;
    }

    private List<StageDefinition> filteredStages() {
        String q = query.trim().toLowerCase(Locale.ROOT);
        List<StageDefinition> result = new ArrayList<>();
        for (StageDefinition stage : ClientStages.index().stages()) {
            if (q.isEmpty() || stage.id.contains(q) || stage.displayName().toLowerCase(Locale.ROOT).contains(q)) {
                result.add(stage);
            }
        }
        return result;
    }

    @Nullable
    private StageDefinition listedSelection() {
        return draft == null || isNew ? null : ClientStages.index().stage(draft.id);
    }

    private void setToast(String message) {
        toast = message;
        toastUntil = Util.getMillis() + TOAST_MS;
        updateStatus();
    }

    private void updateStatus() {
        int total = ClientStages.index().stages().size();
        String idle = saving ? "Saving..." : dirty ? "Unsaved changes" : total + (total == 1 ? " stage" : " stages");
        setStatusHint(Component.literal(toast.isEmpty() ? idle : toast));
    }

    private void markDirty() {
        dirty = true;
        updateStatus();
    }

    private boolean confirmDiscard(String target) {
        long now = Util.getMillis();
        if (!dirty || (target.equals(pendingSwitch) && now < pendingSwitchUntil)) {
            pendingSwitch = null;
            return true;
        }
        pendingSwitch = target;
        pendingSwitchUntil = now + CONFIRM_MS;
        setToast("Unsaved changes: click again to discard them");
        return false;
    }

    private void select(StageDefinition stage) {
        if (!confirmDiscard(stage.id)) {
            if (stageList != null) {
                stageList.setSelected(listedSelection());
            }
            return;
        }
        open(stage.copy(), false);
    }

    private void open(StageDefinition stage, boolean created) {
        draft = stage;
        isNew = created;
        dirty = created;
        picking = Picking.NONE;
        selectedLock = -1;
        selectedCondition = -1;
        showEditor = true;
        toast = "";
        if (created) {
            tab = TAB_GENERAL;
        }
        rebuildWidgets();
    }

    private void createStage() {
        if (!confirmDiscard("")) {
            return;
        }
        StageDefinition stage = new StageDefinition();
        stage.name = "New stage";
        open(stage, true);
    }

    private String newId(String name) {
        String base = StageDefinition.slug(name);
        String id = base;
        for (int i = 2; ClientStages.index().stage(id) != null; i++) {
            id = base + "_" + i;
        }
        return id;
    }

    private void save() {
        if (draft == null || saving) {
            return;
        }
        if (draft.name.isBlank()) {
            setToast("Give the stage a name first");
            return;
        }
        String id = isNew ? newId(draft.name) : draft.id;
        StageDefinition copy = draft.copy();
        copy.id = id;
        String json = copy.toJson().toString();
        if (json.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > StageEditPayload.MAX_EDIT_LENGTH) {
            setToast("Too many entries: use tags or whole mods, or split the stage");
            return;
        }
        draft.id = id;
        saving = true;
        AxonStagesClient.send(StageEditPayload.Action.SAVE, id, json);
        toast = "";
        updateStatus();
    }

    private void delete() {
        if (draft == null || saving) {
            return;
        }
        long now = Util.getMillis();
        if (now > deleteConfirmUntil) {
            deleteConfirmUntil = now + CONFIRM_MS;
            setToast("Click Delete again to remove " + draft.displayName());
            return;
        }
        deleteConfirmUntil = 0;
        if (isNew) {
            closeDraft();
            return;
        }
        saving = true;
        AxonStagesClient.send(StageEditPayload.Action.DELETE, draft.id, "");
        closeDraft();
    }

    private void closeDraft() {
        draft = null;
        dirty = false;
        isNew = false;
        showEditor = false;
        picking = Picking.NONE;
        rebuildWidgets();
    }

    @Override
    protected String historyModule() {
        return "stages";
    }

    @Override
    public void onHistoryChanged() {
        if (draft != null && !dirty && !isNew && ClientStages.index().stage(draft.id) == null) {
            closeDraft();
        }
        onStagesChanged();
    }

    @Override
    public void onStagesChanged() {
        if (draft != null && !dirty && !isNew) {
            StageDefinition fresh = ClientStages.index().stage(draft.id);
            if (fresh != null) {
                draft = fresh.copy();
            }
        }
        candidates.remove(Source.STAGES);
        rebuildWidgets();
    }

    @Override
    public void onStageResult(boolean success, String stageId, String message) {
        saving = false;
        if (success && draft != null && draft.id.equals(stageId)) {
            dirty = false;
            isNew = false;
        }
        setToast(message);
        rebuildWidgets();
    }

    @Override
    public void onClose() {
        if (picking != Picking.NONE) {
            stopPicking();
            return;
        }
        long now = Util.getMillis();
        if (dirty && now > closeConfirmUntil) {
            closeConfirmUntil = now + CONFIRM_MS;
            setToast("Unsaved changes: close again to discard them");
            return;
        }
        super.onClose();
    }

    @Override
    protected void initContent() {
        labels.clear();
        browserRect = editorRect = null;
        stageList = null;
        pickList = null;
        updateStatus();
        Rect area = new Rect(contentX() + PAD, contentY() + PAD, contentWidth() - 2 * PAD, contentHeight() - 2 * PAD);
        if (isCompactMode()) {
            if (showEditor && draft != null) {
                initEditor(area);
            } else {
                initBrowser(area);
            }
        } else {
            int left = (area.w() - PAD) * 34 / 100;
            initBrowser(new Rect(area.x(), area.y(), left, area.h()));
            initEditor(new Rect(area.x() + left + PAD, area.y(), area.w() - PAD - left, area.h()));
        }
        initActionBar();
    }

    private void initActionBar() {
        if (isCompactMode() && showEditor && draft != null) {
            addActionLeft(AxonButton.secondary(Component.literal("Back"), b -> {
                showEditor = false;
                picking = Picking.NONE;
                rebuildWidgets();
            }));
        } else {
            addActionLeft(AxonButton.secondary(Component.literal("New stage"), b -> createStage()));
        }
        AxonButton delete = AxonButton.danger(Component.literal("Delete"), b -> delete());
        AxonButton save = AxonButton.primary(Component.literal("Save"), accentColor, b -> save());
        delete.active = save.active = draft != null;
        addActionRight(delete);
        addActionRight(save);
    }

    private void initBrowser(Rect r) {
        browserRect = r;
        int x = r.x() + PAD;
        int w = r.w() - 2 * PAD;
        int y = r.y() + PAD;
        AxonSearchBox search = new AxonSearchBox(font, x, y, w, CONTROL, Component.literal("Search stages..."));
        search.setValue(query);
        search.onQueryChanged(value -> {
            query = value;
            if (stageList != null) {
                stageList.setItems(filteredStages());
            }
        });
        addRenderableWidget(search);
        y += CONTROL + GAP;
        AxonScrollList<StageDefinition> list = new AxonScrollList<>(x, y, w, Math.max(STAGE_ROW, r.bottom() - PAD - y), STAGE_ROW,
            accentColor, this::renderStageRow);
        list.setItems(filteredStages());
        list.setSelected(listedSelection());
        list.onSelect(this::select);
        list.scrollToSelected();
        stageList = addRenderableWidget(list);
    }

    private void initEditor(Rect r) {
        editorRect = r;
        if (draft == null) {
            return;
        }
        Rect inner = new Rect(r.x() + PAD, r.y() + PAD, r.w() - 2 * PAD, r.h() - 2 * PAD);
        if (picking != Picking.NONE) {
            initPicker(inner);
            return;
        }
        AxonTabBar tabs = new AxonTabBar(inner.x(), inner.y(), inner.w(), CONTROL, accentColor)
            .addTab(new AxonTabBar.Tab(Component.literal("General")))
            .addTab(new AxonTabBar.Tab(Component.literal("Locked content")))
            .addTab(new AxonTabBar.Tab(Component.literal("Unlock")));
        tabs.setSelected(tab);
        tabs.onSelect(index -> {
            tab = index;
            rebuildWidgets();
        });
        addRenderableWidget(tabs);
        Rect body = new Rect(inner.x(), inner.y() + CONTROL + GAP, inner.w(), inner.h() - CONTROL - GAP);
        switch (tab) {
            case TAB_LOCKS -> initLocks(body);
            case TAB_UNLOCK -> initUnlock(body);
            default -> initGeneral(body);
        }
    }

    private void initGeneral(Rect r) {
        int fieldX = r.x() + LABEL_WIDTH;
        int fieldW = r.w() - LABEL_WIDTH;
        int y = r.y();
        label("Name", r.x(), y);
        textField(fieldX, y, fieldW, draft.name, 64, value -> draft.name = value);
        y += CONTROL + GAP;
        label("Description", r.x(), y);
        textField(fieldX, y, fieldW, draft.description, 200, value -> draft.description = value);
        y += CONTROL + GAP;
        label("Icon", r.x(), y);
        AxonButton icon = AxonButton.secondary(Component.literal("Choose..."), b -> startPicking(Picking.ICON));
        icon.setPosition(fieldX + 24, y);
        addRenderableWidget(icon);
        int toggleX = icon.getX() + icon.getWidth() + PAD;
        AxonToggle global = new AxonToggle(toggleX, y, r.right() - toggleX, Component.literal("Whole server"), draft.global, accentColor);
        global.setTooltip(Tooltip.create(Component.literal("Once one player unlocks it, the stage is unlocked for everyone.")));
        global.onChange((toggle, value) -> {
            draft.global = value;
            markDirty();
        });
        addRenderableWidget(global);
        y += CONTROL + GAP;
        label("Requires", r.x(), y);
        Component requires = Component.literal(draft.requires.isEmpty() ? "No other stage" : requiredNames());
        AxonButton choose = AxonButton.secondary(requires, b -> startPicking(Picking.REQUIRES));
        choose.setPosition(fieldX, y);
        choose.setWidth(Math.min(fieldW, choose.getWidth()));
        addRenderableWidget(choose);
    }

    private String requiredNames() {
        List<String> names = new ArrayList<>();
        for (String id : draft.requires) {
            StageDefinition stage = ClientStages.index().stage(id);
            names.add(stage == null ? id : stage.displayName());
        }
        return String.join(", ", names);
    }

    private void initLocks(Rect r) {
        AxonTabBar types = new AxonTabBar(r.x(), r.y(), r.w(), CONTROL, accentColor);
        for (LockType type : LockType.values()) {
            types.addTab(new AxonTabBar.Tab(Component.literal(typeName(type)), draft.locks.of(type).size()));
        }
        types.setSelected(lockType.ordinal());
        types.onSelect(index -> {
            lockType = LockType.values()[index];
            selectedLock = -1;
            rebuildWidgets();
        });
        addRenderableWidget(types);
        int y = r.y() + CONTROL + GAP;
        List<String> entries = draft.locks.of(lockType);
        boolean hasSelection = selectedLock >= 0 && selectedLock < entries.size();
        boolean excluded = hasSelection && entries.get(selectedLock).startsWith("!");
        AxonButton add = AxonButton.primary(Component.literal("Add..."), accentColor, b -> startPicking(Picking.LOCK));
        AxonButton except = AxonButton.secondary(Component.literal(excluded ? "Lock" : "Exclude"), b -> {
            String entry = entries.get(selectedLock);
            entries.set(selectedLock, entry.startsWith("!") ? entry.substring(1) : "!" + entry);
            markDirty();
            rebuildWidgets();
        });
        except.setTooltip(Tooltip.create(Component.literal("An excluded entry stays free even when a tag or a mod in this list covers it.")));
        AxonButton remove = AxonButton.danger(Component.literal("Remove"), b -> {
            entries.remove(selectedLock);
            selectedLock = -1;
            markDirty();
            rebuildWidgets();
        });
        except.active = remove.active = hasSelection;
        placeRow(r.x(), y, add, except, remove);
        y += CONTROL + GAP;
        indexList(r, y, entries.size(), selectedLock, this::renderLockRow, index -> {
            selectedLock = index;
            rebuildWidgets();
        });
        if (entries.isEmpty()) {
            label("Nothing locked here yet", r.x(), y);
        }
    }

    private void initUnlock(Rect r) {
        int y = r.y();
        List<UnlockCondition> conditions = draft.unlock.conditions;
        boolean hasSelection = selectedCondition >= 0 && selectedCondition < conditions.size();
        AxonButton add = AxonButton.primary(Component.literal("Add..."), accentColor, b -> startPicking(Picking.CONDITION));
        boolean any = draft.unlock.mode == StageDefinition.Mode.ANY;
        AxonButton mode = AxonButton.secondary(Component.literal(any ? "Any of these" : "All of these"), b -> {
            draft.unlock.mode = any ? StageDefinition.Mode.ALL : StageDefinition.Mode.ANY;
            markDirty();
            rebuildWidgets();
        });
        mode.setTooltip(Tooltip.create(Component.literal("Click to switch between all conditions and at least one.")));
        AxonButton remove = AxonButton.danger(Component.literal("Remove"), b -> {
            conditions.remove(selectedCondition);
            selectedCondition = -1;
            markDirty();
            rebuildWidgets();
        });
        remove.active = hasSelection;
        int x = placeRow(r.x(), y, add, mode, remove);
        if (hasSelection && conditions.get(selectedCondition).type.counted() && x + 46 <= r.right()) {
            UnlockCondition condition = conditions.get(selectedCondition);
            AxonSearchBox count = textField(x, y, 46, String.valueOf(condition.count), 5, value -> {
                try {
                    condition.count = Math.max(1, Integer.parseInt(value.trim()));
                } catch (NumberFormatException e) {
                    condition.count = 1;
                }
            });
            count.setTooltip(Tooltip.create(Component.literal("Amount")));
        }
        y += CONTROL + GAP;
        indexList(r, y, conditions.size(), selectedCondition, this::renderConditionRow, index -> {
            selectedCondition = index;
            rebuildWidgets();
        });
        if (conditions.isEmpty()) {
            label("No conditions: unlock it with /axonos stages grant", r.x(), y);
        }
    }

    private int placeRow(int x, int y, AxonButton... buttons) {
        for (AxonButton button : buttons) {
            button.setPosition(x, y);
            addRenderableWidget(button);
            x += button.getWidth() + GAP;
        }
        return x;
    }

    private void indexList(Rect r, int y, int size, int selected, AxonScrollList.RowRenderer<Integer> renderer, Consumer<Integer> onSelect) {
        AxonScrollList<Integer> list = new AxonScrollList<>(r.x(), y, r.w(), Math.max(ROW, r.bottom() - y), ROW, accentColor, renderer);
        List<Integer> indices = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            indices.add(i);
        }
        list.setItems(indices);
        list.setSelected(selected >= 0 && selected < size ? selected : null);
        list.scrollToSelected();
        list.onSelect(onSelect);
        addRenderableWidget(list);
    }

    private void label(String text, int x, int y) {
        labels.add(new Label(text, x, y + (CONTROL - AxonTheme.FONT_HEIGHT) / 2, editorRect == null ? 0 : editorRect.right() - PAD - x));
    }

    private AxonSearchBox textField(int x, int y, int w, String value, int maxLength, Consumer<String> onChange) {
        AxonSearchBox field = new AxonSearchBox(font, x, y, w, CONTROL, Component.empty());
        field.setIconVisible(false);
        field.setMaxLength(maxLength);
        field.setValue(value);
        field.moveCursorToStart(false);
        field.onQueryChanged(text -> {
            onChange.accept(text);
            markDirty();
        });
        return addRenderableWidget(field);
    }

    private void startPicking(Picking what) {
        picking = what;
        pickQuery = "";
        pickTab = 0;
        pickMod = "";
        choosingMod = false;
        pickScroll = 0;
        rebuildWidgets();
    }

    private void stopPicking() {
        picking = Picking.NONE;
        rebuildWidgets();
    }

    private List<Source> pickSources() {
        return switch (picking) {
            case LOCK -> switch (lockType) {
                case RECIPES -> List.of(Source.OUTPUTS, Source.RECIPES, Source.PROCESSES, Source.ITEM_TAGS, Source.MODS);
                case ITEMS -> List.of(Source.ITEMS, Source.ITEM_TAGS, Source.MODS);
                case BLOCKS -> List.of(Source.BLOCKS, Source.BLOCK_TAGS, Source.MODS);
                case DIMENSIONS -> List.of(Source.DIMENSIONS);
            };
            case CONDITION -> switch (conditionType()) {
                case ADVANCEMENT -> List.of(Source.ADVANCEMENTS);
                case ITEM, CRAFT -> List.of(Source.ITEMS, Source.ITEM_TAGS);
                case KILL -> List.of(Source.ENTITIES);
                case DIMENSION -> List.of(Source.DIMENSIONS);
            };
            case REQUIRES -> List.of(Source.STAGES);
            default -> List.of(Source.ITEMS);
        };
    }

    private UnlockCondition.Type conditionType() {
        return UnlockCondition.Type.values()[Math.min(pickTab, UnlockCondition.Type.values().length - 1)];
    }

    @Nullable
    private Source filteredSource() {
        if (picking != Picking.LOCK) {
            return null;
        }
        List<Source> sources = pickSources();
        Source source = sources.get(Math.min(pickTab, sources.size() - 1));
        return source.hasModFilter() ? source : null;
    }

    private List<Candidate> modCandidates(Source source) {
        String q = pickQuery.trim().toLowerCase(Locale.ROOT);
        return StageCandidates.mods(source, candidates.computeIfAbsent(source, StageCandidates::load)).stream()
            .filter(mod -> mod.matches(q)).toList();
    }

    private List<Candidate> pickCandidates() {
        String q = pickQuery.trim().toLowerCase(Locale.ROOT);
        List<Source> sources = pickSources();
        List<Source> used = picking == Picking.CONDITION ? sources : List.of(sources.get(Math.min(pickTab, sources.size() - 1)));
        String mod = filteredSource() == null ? "" : pickMod;
        List<Candidate> result = new ArrayList<>();
        for (Source source : used) {
            for (Candidate candidate : candidates.computeIfAbsent(source, StageCandidates::load)) {
                if ((mod.isEmpty() || candidate.mod().equals(mod)) && candidate.matches(q) && !(picking == Picking.REQUIRES && candidate.value().equals(draft.id))) {
                    result.add(candidate);
                }
            }
        }
        return result;
    }

    private void chooseMod(String mod) {
        pickMod = mod;
        choosingMod = false;
        pickQuery = queryBeforeMods;
        pickScroll = 0;
        rebuildWidgets();
    }

    private void initModChooser(Rect r, Source source) {
        AxonButton all = AxonButton.secondary(Component.literal("All mods"), b -> chooseMod(""));
        all.setPosition(r.right() - all.getWidth(), r.y());
        AxonSearchBox search = new AxonSearchBox(font, r.x(), r.y(), r.w() - all.getWidth() - GAP, CONTROL, Component.literal("Search a mod..."));
        search.setValue(pickQuery);
        addRenderableWidget(search);
        addRenderableWidget(all);
        int y = r.y() + CONTROL + GAP;
        AxonScrollList<Candidate> list = new AxonScrollList<>(r.x(), y, r.w(), Math.max(ROW, r.bottom() - y), ROW, accentColor,
            (graphics, mod, x, rowY, w, h, hovered, selected) -> renderEntry(graphics, mod.icon().get(), mod.name(), mod.detail(), x, rowY, w, h));
        list.setItems(modCandidates(source));
        list.onSelect(mod -> chooseMod(mod.value()));
        search.onQueryChanged(value -> {
            pickQuery = value;
            list.setItems(modCandidates(source));
            list.setScroll(0);
        });
        addRenderableWidget(list);
    }

    private void initPicker(Rect r) {
        Source filtered = filteredSource();
        if (choosingMod && filtered != null) {
            initModChooser(r, filtered);
            return;
        }
        AxonButton done = AxonButton.secondary(Component.literal("Done"), b -> stopPicking());
        done.setPosition(r.right() - done.getWidth(), r.y());
        addRenderableWidget(done);
        int searchWidth = r.w() - done.getWidth() - GAP;
        if (filtered != null) {
            AxonButton mods = AxonButton.secondary(Component.literal(pickMod.isEmpty() ? "All mods" : StageCandidates.modName(pickMod)), b -> {
                choosingMod = true;
                queryBeforeMods = pickQuery;
                pickQuery = "";
                rebuildWidgets();
            });
            mods.setTooltip(Tooltip.create(Component.literal("Show only one mod. You can also type @mod in the search.")));
            mods.setWidth(Math.min(mods.getWidth(), 130));
            mods.setPosition(done.getX() - GAP - mods.getWidth(), r.y());
            addRenderableWidget(mods);
            searchWidth -= mods.getWidth() + GAP;
        }
        AxonSearchBox search = new AxonSearchBox(font, r.x(), r.y(), searchWidth, CONTROL,
            Component.literal(searchWidth < 140 ? "Search..." : "Search by name or ID..."));
        search.setValue(pickQuery);
        search.onQueryChanged(value -> {
            pickQuery = value;
            if (pickList != null) {
                pickList.setItems(pickCandidates());
                pickList.setScroll(0);
            }
        });
        addRenderableWidget(search);
        int y = r.y() + CONTROL + GAP;
        List<String> tabNames = new ArrayList<>();
        if (picking == Picking.CONDITION) {
            for (UnlockCondition.Type type : UnlockCondition.Type.values()) {
                tabNames.add(verb(type));
            }
        } else if (pickSources().size() > 1) {
            pickSources().forEach(source -> tabNames.add(source.label()));
        }
        if (!tabNames.isEmpty()) {
            AxonTabBar tabs = new AxonTabBar(r.x(), y, r.w(), CONTROL, accentColor);
            tabNames.forEach(name -> tabs.addTab(new AxonTabBar.Tab(Component.literal(name))));
            tabs.setSelected(pickTab);
            tabs.onSelect(index -> {
                pickTab = index;
                pickScroll = 0;
                rebuildWidgets();
            });
            addRenderableWidget(tabs);
            y += CONTROL + GAP;
        }
        AxonScrollList<Candidate> list = new AxonScrollList<>(r.x(), y, r.w(), Math.max(ROW, r.bottom() - y), ROW, accentColor,
            this::renderCandidate);
        list.setItems(pickCandidates());
        list.setScroll(pickScroll);
        list.onSelect(this::pick);
        pickList = addRenderableWidget(list);
    }

    private boolean isPicked(Candidate candidate) {
        return switch (picking) {
            case LOCK -> draft.locks.of(lockType).contains(candidate.value()) || draft.locks.of(lockType).contains("!" + candidate.value());
            case REQUIRES -> draft.requires.contains(candidate.value());
            case ICON -> draft.icon.equals(candidate.value());
            case CONDITION -> draft.unlock.conditions.stream()
                .anyMatch(condition -> condition.type == conditionType() && condition.target.equals(candidate.value()));
            default -> false;
        };
    }

    private void pick(Candidate candidate) {
        if (pickList != null) {
            pickList.setSelected(null);
        }
        boolean picked = isPicked(candidate);
        switch (picking) {
            case ICON -> {
                draft.icon = candidate.value();
                markDirty();
                stopPicking();
                return;
            }
            case LOCK -> {
                List<String> entries = draft.locks.of(lockType);
                if (picked) {
                    entries.remove(candidate.value());
                    entries.remove("!" + candidate.value());
                } else {
                    entries.add(candidate.value());
                }
                selectedLock = -1;
            }
            case REQUIRES -> {
                if (!draft.requires.remove(candidate.value())) {
                    draft.requires.add(candidate.value());
                }
            }
            case CONDITION -> {
                UnlockCondition.Type type = conditionType();
                if (picked) {
                    draft.unlock.conditions.removeIf(condition -> condition.type == type && condition.target.equals(candidate.value()));
                } else {
                    draft.unlock.conditions.add(new UnlockCondition(type, candidate.value(), 1));
                }
                selectedCondition = -1;
            }
            default -> {
            }
        }
        markDirty();
        setToast((picked ? "Removed " : "Added ") + candidate.name());
    }

    private static String typeName(LockType type) {
        return switch (type) {
            case RECIPES -> "Recipes";
            case ITEMS -> "Items";
            case BLOCKS -> "Blocks";
            case DIMENSIONS -> "Dimensions";
        };
    }

    private static String verb(UnlockCondition.Type type) {
        return switch (type) {
            case ADVANCEMENT -> "Advancement";
            case ITEM -> "Obtain";
            case CRAFT -> "Craft";
            case KILL -> "Kill";
            case DIMENSION -> "Visit";
        };
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        hoveredMachines = List.of();
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        if (!hoveredMachines.isEmpty()) {
            MachineTooltip.draw(graphics, font, hoveredMachines, mouseX, mouseY, width, height);
        }
    }

    private static int mouseX(GuiGraphicsExtractor graphics) {
        return (int) (Minecraft.getInstance().mouseHandler.xpos() * Minecraft.getInstance().getWindow().getGuiScaledWidth() / Minecraft.getInstance().getWindow().getScreenWidth());
    }

    private static int mouseY(GuiGraphicsExtractor graphics) {
        return (int) (Minecraft.getInstance().mouseHandler.ypos() * Minecraft.getInstance().getWindow().getGuiScaledHeight() / Minecraft.getInstance().getWindow().getScreenHeight());
    }

    private int renderMachines(GuiGraphicsExtractor graphics, @Nullable Selector selector, int x, int y, int w, int h) {
        List<Machines.Process> processes = Machines.of(selector);
        List<ItemStack> icons = MachineTooltip.icons(processes);
        if (icons.isEmpty()) {
            return w;
        }
        String more = icons.size() > 1 ? "+" + (icons.size() - 1) : "";
        int used = 17 + (more.isEmpty() ? 0 : font.width(more) + 2);
        int left = x + w - used - GAP;
        AxonDrawHelper.drawItem(graphics, icons.getFirst(), left, y + (h - 16) / 2);
        AxonDrawHelper.drawText(graphics, font, more, left + 18, y + (h - AxonTheme.FONT_HEIGHT) / 2 + 1, AxonTheme.TEXT_SECONDARY);
        int mouseX = mouseX(graphics);
        int mouseY = mouseY(graphics);
        if (AxonDrawHelper.isInside(mouseX, mouseY, left, y, used, h) && graphics.containsPointInScissor(mouseX, mouseY)) {
            hoveredMachines = processes;
        }
        return left - x;
    }

    @Override
    protected void renderContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        if (!toast.isEmpty() && Util.getMillis() > toastUntil) {
            toast = "";
            updateStatus();
        }
        if (pickList != null) {
            pickScroll = pickList.getScroll();
        }
        if (browserRect != null) {
            panel(graphics, browserRect);
            if (ClientStages.index().stages().isEmpty()) {
                AxonDrawHelper.drawFittedText(graphics, font, "No stages yet", browserRect.x() + PAD, browserRect.y() + PAD + CONTROL + PAD,
                    browserRect.w() - 2 * PAD, AxonTheme.TEXT_SECONDARY, mouseX, mouseY);
            }
        }
        if (editorRect != null) {
            panel(graphics, editorRect);
            if (draft != null && picking != Picking.NONE && !choosingMod && pickList != null && pickList.getItems().isEmpty()) {
                AxonDrawHelper.drawFittedText(graphics, font, picking == Picking.REQUIRES ? "No other stages yet"
                    : filteredSource() != null && !pickMod.isEmpty() ? "No results in " + StageCandidates.modName(pickMod) : "No results",
                    pickList.getX(), pickList.getY(), pickList.getWidth(), AxonTheme.TEXT_SECONDARY, mouseX, mouseY);
            }
            if (draft == null) {
                AxonDrawHelper.drawFittedText(graphics, font, "Select a stage or create a new one", editorRect.x() + PAD,
                    editorRect.y() + PAD + 6, editorRect.w() - 2 * PAD, AxonTheme.TEXT_SECONDARY, mouseX, mouseY);
            } else if (picking == Picking.NONE && tab == TAB_GENERAL) {
                AxonDrawHelper.drawItem(graphics, StageIcons.of(draft), editorRect.x() + PAD + LABEL_WIDTH + 2,
                    editorRect.y() + PAD + 3 * (CONTROL + GAP) + 2);
            }
        }
        for (Label label : labels) {
            AxonDrawHelper.drawFittedText(graphics, font, label.text(), label.x(), label.y(), label.w(), AxonTheme.TEXT_SECONDARY, mouseX, mouseY);
        }
    }

    private void panel(GuiGraphicsExtractor graphics, Rect r) {
        AxonDrawHelper.drawPanel(graphics, r.x(), r.y(), r.w(), r.h(), AxonTheme.BG_SURFACE, AxonTheme.BORDER_SUBTLE);
    }

    private void renderStageRow(GuiGraphicsExtractor graphics, StageDefinition stage, int x, int y, int w, int h, boolean hovered, boolean selected) {
        AxonDrawHelper.drawItem(graphics, StageIcons.of(stage), x + GAP, y + (h - 16) / 2);
        int locks = 0;
        for (LockType type : LockType.values()) {
            locks += stage.locks.of(type).size();
        }
        String detail = locks + " locked" + (stage.global ? ", whole server" : "");
        twoLines(graphics, stage.displayName(), detail, x + GAP + 16 + GAP + 2, y + 5, x + w - GAP);
    }

    private void twoLines(GuiGraphicsExtractor graphics, String first, String second, int x, int y, int right) {
        int mouseX = mouseX(graphics);
        int mouseY = mouseY(graphics);
        AxonDrawHelper.drawFittedText(graphics, font, first, x, y, right - x, AxonTheme.TEXT_PRIMARY, mouseX, mouseY);
        AxonDrawHelper.drawFittedText(graphics, font, second, x, y + 10, right - x, AxonTheme.TEXT_SECONDARY, mouseX, mouseY >= y && mouseY < y + 20 ? y + 10 : mouseY);
    }

    private void renderEntry(GuiGraphicsExtractor graphics, ItemStack icon, String first, String second, int x, int y, int w, int h) {
        AxonDrawHelper.drawItem(graphics, icon, x + GAP, y + (h - 16) / 2);
        twoLines(graphics, first, second, x + GAP + 16 + GAP + 2, y + 3, x + w - GAP);
    }

    private void renderLockRow(GuiGraphicsExtractor graphics, Integer index, int x, int y, int w, int h, boolean hovered, boolean selected) {
        List<String> entries = draft.locks.of(lockType);
        if (index >= entries.size()) {
            return;
        }
        String raw = entries.get(index);
        Selector selector = Selector.parse(raw);
        ItemStack icon = StageIcons.ofLock(lockType, raw);
        String name = selector == null ? "Invalid entry" : switch (selector.kind()) {
            case MOD -> (lockType == LockType.RECIPES && !selector.negated() && !selector.isMod("minecraft") ? "Recipes and machines of " : "Everything from ") + selector.value();
            case TAG -> (lockType == LockType.RECIPES ? "Recipes for tag " : "Tag ") + StageCandidates.title(selector.value());
            case OUTPUT -> (selector.negated() ? "every recipe for " : "Every recipe for ") + icon.getHoverName().getString();
            case TYPE -> "Process: " + StageCandidates.title(selector.value());
            case ID -> switch (lockType) {
                case RECIPES -> StageCandidates.recipeName(Identifier.parse(selector.value()));
                case ITEMS, BLOCKS -> icon.getHoverName().getString();
                case DIMENSIONS -> StageCandidates.title(selector.value());
            };
        };
        if (selector != null && selector.negated()) {
            name = "Except " + name;
        }
        int free = lockType == LockType.RECIPES ? renderMachines(graphics, selector, x, y, w, h) : w;
        renderEntry(graphics, icon, name, raw, x, y, free, h);
    }

    private void renderConditionRow(GuiGraphicsExtractor graphics, Integer index, int x, int y, int w, int h, boolean hovered, boolean selected) {
        if (index >= draft.unlock.conditions.size()) {
            return;
        }
        UnlockCondition condition = draft.unlock.conditions.get(index);
        ItemStack icon = StageIcons.ofCondition(condition.type, condition.target);
        String name = verb(condition.type) + (condition.type.counted() ? " " + condition.required() + " x " : ": ")
            + StageCandidates.title(condition.target);
        renderEntry(graphics, icon, name, condition.target, x, y, w, h);
    }

    private void renderCandidate(GuiGraphicsExtractor graphics, Candidate candidate, int x, int y, int w, int h, boolean hovered, boolean selected) {
        boolean picked = isPicked(candidate);
        int right = w;
        if (picking != Picking.ICON) {
            right -= AxonDrawHelper.CHECKBOX_SIZE + GAP;
            AxonDrawHelper.drawCheckbox(graphics, x + right, y + (h - AxonDrawHelper.CHECKBOX_SIZE) / 2, picked, hovered);
        }
        if (picking == Picking.LOCK && lockType == LockType.RECIPES) {
            right = renderMachines(graphics, Selector.parse(candidate.value()), x, y, right, h);
        }
        renderEntry(graphics, candidate.icon().get(), candidate.name(), candidate.detail(), x, y, right, h);
    }
}
