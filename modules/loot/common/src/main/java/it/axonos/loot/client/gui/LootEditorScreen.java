package it.axonos.loot.client.gui;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.input.MouseButtonEvent;
import it.axonos.core.client.gui.AxonButton;
import it.axonos.core.client.gui.AxonDrawHelper;
import it.axonos.core.client.gui.AxonScreen;
import it.axonos.core.client.gui.AxonScrollList;
import it.axonos.core.client.gui.AxonSearchBox;
import it.axonos.core.client.gui.AxonTabBar;
import it.axonos.core.client.gui.AxonTheme;
import it.axonos.core.config.AxonConfigManager;
import it.axonos.loot.AxonLootCommon;
import it.axonos.loot.client.AxonLootClient;
import it.axonos.loot.client.LootClientListener;
import it.axonos.loot.client.gui.widget.LootGui;
import it.axonos.loot.client.gui.widget.LootItemPicker;
import it.axonos.loot.model.LootEditDefinition;
import it.axonos.loot.model.LootEditMode;
import it.axonos.loot.model.LootEntryDefinition;
import it.axonos.loot.model.LootPoolDefinition;
import it.axonos.loot.network.LootCatalogPayload;
import it.axonos.loot.network.SaveLootEditPayload;
import it.axonos.loot.sim.LootCategory;
import it.axonos.loot.sim.LootTableView;
import net.minecraft.util.Util;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

 
public final class LootEditorScreen extends AxonScreen implements LootClientListener {

    private static final int PAD = AxonTheme.GRID * 2;
    private static final int GAP = AxonTheme.GRID;
    private static final int SMALL_CONTROL = 20;
    private static final int FIELD_HEIGHT = 14;
    private static final int MIN_COLUMNS_HEIGHT = 360;
    private static final int BROWSER_ROW = 28;
    private static final int ENTRY_ROW = 32;
    private static final long CONFIRM_MS = 3000;

    private static final int CAT_ALL = 0;
    private static final int CAT_CHESTS = 1;
    private static final int CAT_ENTITIES = 2;
    private static final int CAT_BLOCKS = 3;
    private static final int CAT_MODIFIED = 4;
    private static final int SRC_ALL = 0;
    private static final int SRC_MODDED = 1;
    private static final int SRC_VANILLA = 2;
    private static final int TAB_BROWSER = 0;
    private static final int TAB_EDITOR = 1;

    private record Rect(int x, int y, int w, int h) {
        int right() {
            return x + w;
        }

        int bottom() {
            return y + h;
        }
    }

     
    private record PoolRef(boolean original, int index) {
    }

     
    private record Hit(Rect rect, Runnable action) {
    }

     

    private String query = "";
    private int category = CAT_ALL;
    private int source = SRC_ALL;
    private int compactTab = TAB_BROWSER;
    @Nullable
    private String selectedId;
    @Nullable
    private AxonLootClient.TableDetail detail;
    @Nullable
    private LootEditDefinition draft;
    private boolean dirty;
    private boolean saving;
    private int poolIndex;
    private int entryScroll;
    private boolean pickerOpen;
    private final LootItemPicker picker = new LootItemPicker();
    private String toast = "";
    private long toastUntil;
    @Nullable
    private String pendingSwitch;
    private long pendingSwitchUntil;
    private long resetConfirmUntil;
    private long closeConfirmUntil;

     

    @Nullable
    private Rect browserRect;
    @Nullable
    private Rect editorRect;
    @Nullable
    private Rect entryListRect;
    @Nullable
    private Rect rollsRect;
    @Nullable
    private AxonScrollList<LootCatalogPayload.Row> browserList;
    private boolean searchInHeader;
     
    private boolean shortEditor;
    private boolean categoriesInHeader;
    private final List<Hit> hits = new ArrayList<>();

    public LootEditorScreen(@Nullable Screen parent, String focus) {
        super(Component.literal(AxonLootCommon.MOD_NAME), LootGui.ACCENT, parent);
        if (AxonLootClient.catalog().stream().anyMatch(row -> row.id().equals(focus))) {
            selectedId = focus;
            compactTab = TAB_EDITOR;
            AxonLootClient.requestDetail(focus);
        }
    }

     

    private boolean useTabs() {
        return isCompactMode() || height < MIN_COLUMNS_HEIGHT;
    }

    private List<LootCatalogPayload.Row> filteredRows(int forCategory) {
        String q = query.trim().toLowerCase(Locale.ROOT);
        List<LootCatalogPayload.Row> rows = new ArrayList<>();
        for (LootCatalogPayload.Row row : AxonLootClient.catalog()) {
            Identifier id = Identifier.tryParse(row.id());
            if (id == null) {
                continue;
            }
            boolean vanilla = id.getNamespace().equals("minecraft");
            if ((source == SRC_MODDED && vanilla) || (source == SRC_VANILLA && !vanilla)) {
                continue;
            }
            boolean matches = switch (forCategory) {
                case CAT_CHESTS -> LootCategory.of(id) == LootCategory.CHESTS;
                case CAT_ENTITIES -> LootCategory.of(id) == LootCategory.ENTITIES;
                case CAT_BLOCKS -> LootCategory.of(id) == LootCategory.BLOCKS;
                case CAT_MODIFIED -> row.flags() != 0;
                default -> true;
            };
            if (!matches) {
                continue;
            }
            if (!q.isEmpty() && !row.id().contains(q) && !LootGui.friendlyName(id).toLowerCase(Locale.ROOT).contains(q)) {
                continue;
            }
            rows.add(row);
        }
        return rows;
    }

    @Nullable
    private LootCatalogPayload.Row selectedRow() {
        for (LootCatalogPayload.Row row : AxonLootClient.catalog()) {
            if (row.id().equals(selectedId)) {
                return row;
            }
        }
        return null;
    }

    private List<PoolRef> pools() {
        List<PoolRef> pools = new ArrayList<>();
        if (detail == null || draft == null) {
            return pools;
        }
        if (draft.mode() == LootEditMode.MODIFY) {
            for (int i = 0; i < detail.original().pools().size(); i++) {
                pools.add(new PoolRef(true, i));
            }
        }
        for (int i = 0; i < draft.addPools().size(); i++) {
            pools.add(new PoolRef(false, i));
        }
        return pools;
    }

    @Nullable
    private PoolRef currentPool() {
        List<PoolRef> pools = pools();
        if (pools.isEmpty()) {
            return null;
        }
        poolIndex = Math.max(0, Math.min(poolIndex, pools.size() - 1));
        return pools.get(poolIndex);
    }

    private boolean isRemoved(LootTableView.Entry entry) {
        return draft != null && draft.removeItems().contains(entry.removalKey());
    }

     
    private int keptWeight(LootTableView.Pool pool) {
        int total = 0;
        for (LootTableView.Entry entry : pool.entries()) {
            if (!isRemoved(entry)) {
                total += Math.max(0, entry.weight());
            }
        }
        return total;
    }

    private int entryCount(@Nullable PoolRef ref) {
        if (ref == null || detail == null || draft == null) {
            return 0;
        }
        return ref.original() ? detail.original().pools().get(ref.index()).entries().size()
            : draft.addPools().get(ref.index()).entries().size();
    }

    private boolean draftIsEmpty() {
        return draft == null || (draft.mode() == LootEditMode.MODIFY && draft.removeItems().isEmpty() && draft.addPools().isEmpty());
    }

    private void markDirty() {
        dirty = true;
    }

    private void resetDraft() {
        if (detail == null) {
            draft = null;
            return;
        }
        draft = detail.edit() != null ? detail.edit().copy() : LootEditDefinition.create(detail.tableId(), LootEditMode.MODIFY);
        draft.targetTable = detail.tableId();
        dirty = false;
        poolIndex = Math.min(poolIndex, Math.max(0, pools().size() - 1));
        entryScroll = 0;
    }

    private void setToast(String message) {
        toast = message;
        toastUntil = Util.getMillis() + 6000;
        setStatusHint(Component.literal(statusText()));
    }

    private String statusText() {
        if (!toast.isEmpty()) {
            return toast;
        }
        long modified = AxonLootClient.catalog().stream().filter(row -> row.modified() || row.override()).count();
        long disabled = AxonLootClient.catalog().stream().filter(LootCatalogPayload.Row::disabled).count();
        String state = saving ? "Saving..." : dirty ? "Unsaved changes" : "Unchanged";
        return "Status: " + state + "  |  " + modified + " active edit" + (modified == 1 ? "" : "s")
            + (disabled > 0 ? "  |  " + disabled + " disabled" : "");
    }

     

    private void selectTable(String id) {
        if (id.equals(selectedId)) {
            return;
        }
        long now = Util.getMillis();
        if (dirty && !(id.equals(pendingSwitch) && now < pendingSwitchUntil)) {
            pendingSwitch = id;
            pendingSwitchUntil = now + CONFIRM_MS;
            setToast("Unsaved changes: select the table again to discard them");
            if (browserList != null) {
                browserList.setSelected(selectedRow());
            }
            return;
        }
        pendingSwitch = null;
        selectedId = id;
        detail = AxonLootClient.detail(id);
        poolIndex = 0;
        entryScroll = 0;
        pickerOpen = false;
        resetDraft();
        if (detail == null) {
            AxonLootClient.requestDetail(id);
        }
        toast = "";
        if (useTabs()) {
            compactTab = TAB_EDITOR;
        }
        rebuildWidgets();
    }

    private void setMode(LootEditMode mode) {
        if (draft == null || detail == null || draft.mode() == mode) {
            return;
        }
        if (mode == LootEditMode.OVERRIDE) {
            LootEditDefinition next = LootEditDefinition.create(draft.targetTable, LootEditMode.OVERRIDE);
            int skipped = 0;
             
            LootTableView current = detail.original().withEdit(draft);
            for (LootTableView.Pool pool : current.pools()) {
                LootPoolDefinition copy = new LootPoolDefinition();
                copy.name = pool.name();
                copy.rollsMin = pool.rollsMin();
                copy.rollsMax = pool.rollsMax();
                copy.bonusRolls = pool.bonusRolls();
                for (LootTableView.Entry entry : pool.entries()) {
                    if (entry.kind() != LootTableView.Kind.ITEM && entry.kind() != LootTableView.Kind.TAG) {
                        skipped++;
                        continue;
                    }
                    LootEntryDefinition def = LootEntryDefinition.item(entry.id(), entry.weight(), entry.countMin(), entry.countMax());
                    def.type = entry.kind() == LootTableView.Kind.TAG ? LootEntryDefinition.TYPE_TAG : LootEntryDefinition.TYPE_ITEM;
                    def.chance = entry.chance();
                    def.killedByPlayerOnly = entry.killedByPlayerOnly();
                    def.lootingBonus = entry.lootingBonus();
                    copy.entries().add(def);
                }
                if (!copy.entries().isEmpty()) {
                    next.addPools().add(copy);
                }
            }
            draft = next;
            setToast(skipped > 0 ? "Full override: " + skipped + " custom/modded entries could not be copied" : "Full override: the table is replaced on save");
        } else {
            draft = detail.edit() != null && detail.edit().mode() == LootEditMode.MODIFY ? detail.edit().copy()
                : LootEditDefinition.create(draft.targetTable, LootEditMode.MODIFY);
            setToast("Modify (safe): original pools kept, other mods' additions preserved");
        }
        poolIndex = 0;
        entryScroll = 0;
        markDirty();
        rebuildWidgets();
    }

    private void addPool() {
        if (draft == null) {
            return;
        }
        LootPoolDefinition pool = new LootPoolDefinition();
        pool.name = "axonos_pool_" + (draft.addPools().size() + 1);
        draft.addPools().add(pool);
        poolIndex = pools().size() - 1;
        entryScroll = 0;
        markDirty();
        rebuildWidgets();
    }

    private void removeCurrentPool() {
        PoolRef ref = currentPool();
        if (draft == null || ref == null || ref.original()) {
            return;
        }
        draft.addPools().remove(ref.index());
        poolIndex = Math.max(0, poolIndex - 1);
        entryScroll = 0;
        markDirty();
        rebuildWidgets();
    }

     
    private void addEntry(String id, boolean tag) {
        if (draft == null) {
            return;
        }
        PoolRef ref = currentPool();
        LootPoolDefinition pool;
        if (ref == null || ref.original()) {
            pool = new LootPoolDefinition();
            pool.name = "axonos_pool_" + (draft.addPools().size() + 1);
            draft.addPools().add(pool);
            poolIndex = pools().size() - 1;
            if (ref != null) {
                setToast("Added in a new pool: Modify keeps the original pools unchanged");
            }
        } else {
            pool = draft.addPools().get(ref.index());
        }
        LootEntryDefinition entry = LootEntryDefinition.item(id, 10, 1, 1);
        entry.type = tag ? LootEntryDefinition.TYPE_TAG : LootEntryDefinition.TYPE_ITEM;
        pool.entries().add(entry);
        entryScroll = Integer.MAX_VALUE;
        pickerOpen = false;
        markDirty();
        rebuildWidgets();
    }

    private void toggleRemoved(LootTableView.Entry entry) {
        if (draft == null) {
            return;
        }
        String key = entry.removalKey();
        if (!draft.removeItems().remove(key)) {
            draft.removeItems().add(key);
        }
        markDirty();
        rebuildWidgets();
    }

    private void save() {
        if (draft == null || detail == null || saving) {
            return;
        }
        if (draftIsEmpty()) {
            if (detail.edit() != null) {
                send(SaveLootEditPayload.Action.RESET);
            } else {
                setToast("Nothing to save");
            }
            return;
        }
        List<String> problems = draft.validate();
        if (!problems.isEmpty()) {
            setToast("Not saved: " + problems.get(0));
            return;
        }
        saving = true;
        AxonLootClient.save(draft);
        setToast("Saving and reloading...");
    }

    private void send(SaveLootEditPayload.Action action) {
        if (selectedId == null || saving) {
            return;
        }
        saving = true;
        AxonLootClient.send(action, selectedId);
        setToast("Saving and reloading...");
    }

    private void resetTable() {
        if (detail == null) {
            return;
        }
        if (detail.edit() == null) {
            resetDraft();
            setToast(dirty ? "Changes discarded" : "This table has no saved edit");
            rebuildWidgets();
            return;
        }
        long now = Util.getMillis();
        if (now > resetConfirmUntil) {
            resetConfirmUntil = now + CONFIRM_MS;
            setToast("Click Reset again to delete the saved edit of this table");
            return;
        }
        resetConfirmUntil = 0;
        send(SaveLootEditPayload.Action.RESET);
    }

    private void exportJson() {
        if (draft == null || minecraft == null) {
            return;
        }
        minecraft.keyboardHandler.setClipboard(AxonConfigManager.GSON.toJson(draft));
        setToast("JSON copied to the clipboard");
    }

    @Override
    public void onClose() {
        if (pickerOpen) {
            pickerOpen = false;
            rebuildWidgets();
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
    protected String historyModule() {
        return AxonLootCommon.CONFIG_NAME;
    }

    @Override
    public void onHistoryChanged() {
        AxonLootClient.forgetDetails();
        if (selectedId != null) {
            AxonLootClient.requestDetail(selectedId);
        }
        rebuildWidgets();
    }

    @Override
    public void onCatalog() {
        rebuildWidgets();
    }

    @Override
    public void onTableDetail(String tableId) {
        if (!tableId.equals(selectedId)) {
            return;
        }
        detail = AxonLootClient.detail(tableId);
        if (!dirty || saving) {
            resetDraft();
        }
        rebuildWidgets();
    }

    @Override
    public void onResult(String tableId, boolean success, String message) {
        saving = false;
        if (success && tableId.equals(selectedId)) {
            dirty = false;
        }
        setToast((success ? "" : "Error: ") + message);
    }

     

    @Override
    protected void initContent() {
        hits.clear();
        browserRect = editorRect = entryListRect = rollsRect = null;
        browserList = null;
        setStatusHint(Component.literal(statusText()));

        initHeader();
        Rect area = new Rect(contentX() + PAD, contentY() + PAD, contentWidth() - 2 * PAD, contentHeight() - 2 * PAD);
        if (useTabs()) {
            AxonTabBar modes = new AxonTabBar(area.x(), area.y(), area.w(), SMALL_CONTROL, accentColor)
                .addTab(new AxonTabBar.Tab(Component.literal("Browser")))
                .addTab(new AxonTabBar.Tab(Component.literal("Editor")));
            modes.setSelected(compactTab);
            modes.onSelect(index -> {
                compactTab = index;
                rebuildWidgets();
            });
            addRenderableWidget(modes);
            int top = SMALL_CONTROL + GAP;
            Rect panel = new Rect(area.x(), area.y() + top, area.w(), area.h() - top);
            if (compactTab == TAB_BROWSER) {
                initBrowser(panel);
            } else {
                initEditor(panel);
            }
        } else {
             
            int columns = area.w() - PAD;
            int leftW = columns * 36 / 100;
            int centerW = columns - leftW;
            initBrowser(new Rect(area.x(), area.y(), leftW, area.h()));
            initEditor(new Rect(area.x() + leftW + PAD, area.y(), centerW, area.h()));
        }
        initActionBar();
    }

    private void initHeader() {
        int left = headerCenterLeft();
        int available = headerCenterRight() - left;
        searchInHeader = available >= 480;
        categoriesInHeader = available >= 140;
        int x = left;
        if (searchInHeader) {
            int searchW = Math.max(100, Math.min(220, available * 35 / 100));
            AxonSearchBox search = new AxonSearchBox(font, x, headerControlY(), searchW,
                Component.literal("Search loot tables, mobs, chests..."));
            bindSearch(search);
            x += searchW + PAD;
        }
        if (categoriesInHeader) {
            addRenderableWidget(categoryTabs(x, headerControlY(), headerCenterRight() - x, AxonTheme.CONTROL_HEIGHT));
        }
    }

    private void bindSearch(AxonSearchBox search) {
        search.setValue(query);
        search.onQueryChanged(value -> {
            query = value;
            refreshBrowser();
        });
        addRenderableWidget(search);
    }

    private AxonTabBar categoryTabs(int x, int y, int w, int h) {
        AxonTabBar tabs = new AxonTabBar(x, y, w, h, accentColor)
            .addTab(new AxonTabBar.Tab(Component.literal("All"), filteredRows(CAT_ALL).size()))
            .addTab(new AxonTabBar.Tab(Component.literal("Chests"), filteredRows(CAT_CHESTS).size()))
            .addTab(new AxonTabBar.Tab(Component.literal("Entities"), filteredRows(CAT_ENTITIES).size()))
            .addTab(new AxonTabBar.Tab(Component.literal("Blocks"), filteredRows(CAT_BLOCKS).size()))
            .addTab(new AxonTabBar.Tab(Component.literal("Modified"), filteredRows(CAT_MODIFIED).size(), LootGui.ACCENT));
        tabs.setSelected(category);
        tabs.onSelect(index -> {
            category = index;
            refreshBrowser();
        });
        return tabs;
    }

     
    private void refreshBrowser() {
        if (browserList != null) {
            browserList.setItems(filteredRows(category));
            browserList.setSelected(selectedRow());
        }
    }

    private void initBrowser(Rect r) {
        browserRect = r;
        int x = r.x() + PAD;
        int w = r.w() - 2 * PAD;
        int y = r.y() + PAD + (useTabs() ? 0 : 20);
        if (!searchInHeader) {
            AxonSearchBox search = new AxonSearchBox(font, x, y, w, SMALL_CONTROL, Component.literal("Search filter..."));
            bindSearch(search);
            y += SMALL_CONTROL + GAP;
        }
        if (!categoriesInHeader) {
            addRenderableWidget(categoryTabs(x, y, w, SMALL_CONTROL));
            y += SMALL_CONTROL + GAP;
        }
        AxonTabBar sources = new AxonTabBar(x, y, Math.min(w, 200), SMALL_CONTROL, accentColor)
            .addTab(new AxonTabBar.Tab(Component.literal("All")))
            .addTab(new AxonTabBar.Tab(Component.literal("Modded")))
            .addTab(new AxonTabBar.Tab(Component.literal("Vanilla")));
        sources.setSelected(source);
        sources.onSelect(index -> {
            source = index;
            rebuildWidgets();
        });
        addRenderableWidget(sources);
        y += SMALL_CONTROL + PAD;

        AxonScrollList<LootCatalogPayload.Row> list = new AxonScrollList<>(x, y, w, Math.max(BROWSER_ROW, r.bottom() - PAD - y),
            BROWSER_ROW, accentColor, this::renderBrowserRow);
        list.setItems(filteredRows(category));
        list.setSelected(selectedRow());
        list.onSelect(row -> selectTable(row.id()));
        list.scrollToSelected();
        browserList = addRenderableWidget(list);
    }

    private void initEditor(Rect r) {
        editorRect = r;
        if (pickerOpen && draft != null) {
            int top = r.y() + PAD + (useTabs() ? 0 : 20);
            picker.init(this::addRenderableWidget, font, new LootItemPicker.Frame(r.x() + PAD, top, r.w() - 2 * PAD, r.bottom() - PAD - top), accentColor,
                this::addEntry, () -> {
                    pickerOpen = false;
                    rebuildWidgets();
                });
            return;
        }
        if (detail == null || draft == null) {
            return;
        }
        int x = r.x() + PAD;
        int w = r.w() - 2 * PAD;
        int y = r.y() + PAD + (useTabs() ? 0 : 28);
        shortEditor = r.h() < 220;

         
        boolean override = draft.mode() == LootEditMode.OVERRIDE;
        String modifyLabel = w < 260 || shortEditor ? "Modify" : "Modify (safe)";
        String overrideLabel = w < 260 || shortEditor ? "Override" : "Full override";
        AxonButton modify = modeButton(modifyLabel, !override, b -> setMode(LootEditMode.MODIFY));
        modify.setTooltip(Tooltip.create(Component.literal(
            "Keeps the original pools and every addition made by other mods: removes the items you mark and appends your pools.")));
        modify.setPosition(x, y);
        AxonButton full = modeButton(overrideLabel, override, b -> setMode(LootEditMode.OVERRIDE));
        full.setTooltip(Tooltip.create(Component.literal(
            "Replaces the whole table with your pools. Other mods that add to this table lose their additions.")));
        full.setPosition(x + modify.getWidth(), y);
        addRenderableWidget(modify);
        addRenderableWidget(full);
        int stripX = x;
        int stripW = w;
        if (shortEditor) {
            stripX = full.getX() + full.getWidth() + PAD;
            stripW = x + w - stripX;
        } else {
            y += SMALL_CONTROL + PAD;
        }

         
        List<PoolRef> pools = pools();
        AxonButton addPool = new AxonButton(0, 0, 0, SMALL_CONTROL, Component.literal(stripW < 260 ? "+ Pool" : "+ Add pool"),
            AxonButton.Variant.SECONDARY, AxonTheme.BORDER_FOCUS, b -> addPool());
        addPool.setWidth(AxonButton.preferredWidth(addPool.getMessage()));
        addPool.setPosition(x + w - addPool.getWidth(), y);
        addRenderableWidget(addPool);
        if (!pools.isEmpty() && stripW - addPool.getWidth() - GAP >= 40) {
            AxonTabBar strip = new AxonTabBar(stripX, y, stripW - addPool.getWidth() - GAP, SMALL_CONTROL, accentColor);
            boolean shortLabels = (stripW - addPool.getWidth() - GAP) / pools.size() < 64;
            for (int i = 0; i < pools.size(); i++) {
                String label = (shortLabels ? "P" : "Pool ") + (i + 1);
                strip.addTab(new AxonTabBar.Tab(Component.literal(label), -1, pools.get(i).original() ? 0 : accentColor));
            }
            strip.setSelected(Math.min(poolIndex, pools.size() - 1));
            strip.onSelect(index -> {
                poolIndex = index;
                entryScroll = 0;
                rebuildWidgets();
            });
            addRenderableWidget(strip);
        }
        y += SMALL_CONTROL + GAP;

         
        PoolRef ref = currentPool();
        AxonButton add = new AxonButton(x, 0, w, SMALL_CONTROL, Component.literal(shortEditor ? "+ Item" : "+ Add item / tag"),
            AxonButton.Variant.SECONDARY, accentColor, b -> {
            picker.reset();
            pickerOpen = true;
            rebuildWidgets();
        });
        int rollsW = w;
        if (shortEditor) {
            add.setWidth(AxonButton.preferredWidth(add.getMessage()));
            add.setPosition(x + w - add.getWidth(), y);
            rollsW = w - add.getWidth() - GAP;
        }
        rollsRect = new Rect(x, y, rollsW, SMALL_CONTROL);
        w = rollsW;
        if (ref != null && !ref.original()) {
            LootPoolDefinition pool = draft.addPools().get(ref.index());
            int fx = x + font.width("Rolls") + GAP;
            numberField(fx, y + 3, 32, String.valueOf(pool.rollsMin), value -> pool.rollsMin = parseInt(value, pool.rollsMin, 0));
            fx += 32 + font.width(" - ") + 2;
            numberField(fx, y + 3, 32, String.valueOf(pool.rollsMax), value -> pool.rollsMax = parseInt(value, pool.rollsMax, 0));
            fx += 32 + PAD;
            int bonusX = fx + font.width("Bonus") + GAP;
            if (bonusX + 36 + PAD + 20 <= x + w) {
                numberField(bonusX, y + 3, 36, trimFloat(pool.bonusRolls), value -> pool.bonusRolls = parseFloat(value, pool.bonusRolls, 0));
            }
            AxonButton delete = AxonButton.danger(Component.literal("X"), b -> removeCurrentPool());
            delete.setTooltip(Tooltip.create(Component.literal("Remove this added pool")));
            delete.setWidth(20);
            delete.setHeight(FIELD_HEIGHT);
            delete.setPosition(x + w - 20, y + 3);
            addRenderableWidget(delete);
        }
        y += SMALL_CONTROL + GAP;
        w = r.w() - 2 * PAD;

         
        int addY = shortEditor ? r.bottom() - PAD + GAP : r.bottom() - PAD - SMALL_CONTROL;
        Rect list = new Rect(x, y, w, Math.max(0, addY - GAP - y));
        entryListRect = list;
        int visible = Math.max(1, (list.h() + GAP) / (ENTRY_ROW + GAP));
        int count = entryCount(ref);
        entryScroll = Math.max(0, Math.min(entryScroll, count - visible));
        if (ref != null) {
            for (int i = 0; i < visible && entryScroll + i < count; i++) {
                int rowY = list.y() + i * (ENTRY_ROW + GAP);
                if (rowY + ENTRY_ROW > list.bottom()) {
                    break;
                }
                initEntryRow(ref, entryScroll + i, new Rect(list.x(), rowY, list.w() - (count > visible ? 4 : 0), ENTRY_ROW));
            }
        }
        if (!shortEditor) {
            add.setY(addY);
        }
        addRenderableWidget(add);
    }

    private AxonButton modeButton(String label, boolean selected, AxonButton.OnPress onPress) {
        Component text = Component.literal(label);
        AxonButton button = new AxonButton(0, 0, AxonButton.preferredWidth(text), SMALL_CONTROL, text,
            selected ? AxonButton.Variant.PRIMARY : AxonButton.Variant.SECONDARY, selected ? accentColor : AxonTheme.BORDER_FOCUS, onPress);
        return button;
    }

     
    private record RowLayout(int weightX, int percentX, int countX, int removeX, int line1Y, int line2Y, boolean compact) {
    }

    private RowLayout rowLayout(Rect row) {
        int removeX = row.right() - GAP - 20;
        int countX = removeX - GAP - 40;
        int percentX = countX - GAP - font.width("(99.9%)");
        int weightX = percentX - GAP - 36;
        boolean compact = row.w() < 300;
        return new RowLayout(weightX, percentX, countX, removeX, row.y() + 2, row.y() + 18, compact);
    }

    private void initEntryRow(PoolRef ref, int index, Rect row) {
        RowLayout layout = rowLayout(row);
        if (ref.original()) {
            LootTableView.Entry entry = detail.original().pools().get(ref.index()).entries().get(index);
            if (entry.kind() == LootTableView.Kind.ITEM || entry.kind() == LootTableView.Kind.TAG) {
                boolean removed = isRemoved(entry);
                AxonButton toggle = removed ? AxonButton.secondary(Component.literal("+"), b -> toggleRemoved(entry))
                    : AxonButton.danger(Component.literal("X"), b -> toggleRemoved(entry));
                toggle.setTooltip(Tooltip.create(Component.literal(removed ? "Restore " + entry.removalKey()
                    : "Remove " + entry.removalKey() + " from this table (every pool, saved in removeItems)")));
                toggle.setWidth(20);
                toggle.setHeight(FIELD_HEIGHT);
                toggle.setPosition(layout.removeX(), layout.line1Y() + 7);
                addRenderableWidget(toggle);
            }
            return;
        }
        LootEntryDefinition entry = draft.addPools().get(ref.index()).entries().get(index);
        numberField(layout.weightX(), layout.line1Y(), 36, String.valueOf(entry.weight), value -> entry.weight = parseInt(value, entry.weight, 1))
            .setTooltip(Tooltip.create(Component.literal("Weight")));
        String count = entry.countMin == entry.countMax ? String.valueOf(entry.countMin) : entry.countMin + "-" + entry.countMax;
        numberField(layout.countX(), layout.line1Y(), 40, count, value -> {
            int[] range = parseRange(value, entry.countMin, entry.countMax);
            entry.countMin = range[0];
            entry.countMax = range[1];
        }).setTooltip(Tooltip.create(Component.literal("Count (min-max)")));
        AxonButton remove = AxonButton.danger(Component.literal("X"), b -> {
            draft.addPools().get(ref.index()).entries().remove(index);
            markDirty();
            rebuildWidgets();
        });
        remove.setWidth(20);
        remove.setHeight(FIELD_HEIGHT);
        remove.setPosition(layout.removeX(), layout.line1Y() + 7);
        addRenderableWidget(remove);
         
        int chanceX = layout.countX();
        numberField(chanceX, layout.line2Y(), 36, trimFloat(entry.chance * 100), value -> entry.chance = parseFloat(value, entry.chance * 100, 0) / 100F)
            .setTooltip(Tooltip.create(Component.literal("Random chance % (100 = always)")));
    }

    private AxonSearchBox numberField(int x, int y, int w, String value, java.util.function.Consumer<String> onChange) {
        AxonSearchBox field = new AxonSearchBox(font, x, y, w, FIELD_HEIGHT, Component.empty());
        field.setIconVisible(false);
        field.setMaxLength(8);
        field.setValue(value);
        field.onQueryChanged(text -> {
            onChange.accept(text);
            markDirty();
            setStatusHint(Component.literal(statusText()));
        });
        return addRenderableWidget(field);
    }

    private void initActionBar() {
        boolean compact = isCompactMode();
        boolean disabled = detail != null && detail.disabled();
        AxonButton reset = AxonButton.secondary(Component.literal(compact ? "Reset" : "Reset table"), b -> resetTable());
        AxonButton disable = AxonButton.danger(Component.literal((disabled ? "Enable" : "Disable") + (compact ? "" : " table")),
            b -> send(disabled ? SaveLootEditPayload.Action.ENABLE : SaveLootEditPayload.Action.DISABLE));
        AxonButton export = AxonButton.secondary(Component.literal(compact ? "Export" : "Export JSON"), b -> exportJson());
        AxonButton save = AxonButton.primary(Component.literal(compact ? "Save" : "Save & reload"), accentColor, b -> save());
        reset.active = disable.active = export.active = save.active = detail != null;
        addActionLeft(reset);
        addActionLeft(disable);
        addActionRight(export);
        addActionRight(save);
    }

     

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();
        int button = event.button();
        if (button == InputConstants.MOUSE_BUTTON_LEFT && pickerOpen && picker.mouseClicked(mouseX, mouseY)) {
            return true;
        }
        if (button == InputConstants.MOUSE_BUTTON_LEFT) {
            for (Hit hit : hits) {
                Rect r = hit.rect();
                if (AxonDrawHelper.isInside(mouseX, mouseY, r.x(), r.y(), r.w(), r.h())) {
                    hit.action().run();
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (pickerOpen && picker.mouseScrolled(mouseX, mouseY, scrollY)) {
            return true;
        }
        Rect list = entryListRect;
        if (!pickerOpen && list != null && AxonDrawHelper.isInside(mouseX, mouseY, list.x(), list.y(), list.w(), list.h())) {
            int before = entryScroll;
            entryScroll = Math.max(0, entryScroll - (int) Math.signum(scrollY));
            if (entryScroll != before || scrollY < 0) {
                rebuildWidgets();
            }
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

     

    @Override
    protected void renderContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        hits.clear();
        if (!toast.isEmpty() && Util.getMillis() > toastUntil && !saving) {
            toast = "";
            setStatusHint(Component.literal(statusText()));
        }
        if (browserRect != null) {
            renderBrowser(graphics, browserRect, mouseX, mouseY);
        }
        if (editorRect != null) {
            renderEditor(graphics, editorRect, mouseX, mouseY);
        }
    }

    private void panel(GuiGraphicsExtractor graphics, Rect r, @Nullable String title, int mouseX, int mouseY) {
        AxonDrawHelper.drawPanel(graphics, r.x(), r.y(), r.w(), r.h(), AxonTheme.BG_SURFACE, AxonTheme.BORDER_SUBTLE);
        if (title != null && !useTabs()) {
            AxonDrawHelper.drawFittedText(graphics, font, title, r.x() + PAD, r.y() + PAD, r.w() - 2 * PAD, AxonTheme.TEXT_PRIMARY, mouseX, mouseY);
        }
    }

    private void renderBrowser(GuiGraphicsExtractor graphics, Rect r, int mouseX, int mouseY) {
        int count = browserList != null ? browserList.getItems().size() : 0;
        panel(graphics, r, "Loot table browser (" + count + ")", mouseX, mouseY);
        if (AxonLootClient.catalog().isEmpty() && browserList != null) {
            AxonDrawHelper.drawText(graphics, font, "No loot tables received", browserList.getX(), browserList.getY() + GAP, AxonTheme.TEXT_MUTED);
        }
    }

    private void renderBrowserRow(GuiGraphicsExtractor graphics, LootCatalogPayload.Row row, int x, int y, int w, int h, boolean hovered, boolean selected) {
        Identifier id = Identifier.tryParse(row.id());
        if (id == null) {
            return;
        }
        AxonDrawHelper.drawItem(graphics, LootGui.tableIcon(id), x + GAP, y + (h - 16) / 2);
        int textX = x + GAP + 16 + GAP + 2;
        int badgeRight = x + w - GAP;
        String badge = row.disabled() ? "Disabled" : row.override() ? "Override" : row.modified() ? "Modified" : null;
        if (badge != null && w >= 160) {
            int color = row.disabled() ? AxonTheme.STATUS_CONFLICT : row.override() ? AxonTheme.STATUS_WARN : LootGui.ACCENT;
            int bw = AxonDrawHelper.badgeWidth(font, badge);
            badgeRight -= bw;
            AxonDrawHelper.drawBadge(graphics, font, badge, badgeRight, y + (h - AxonTheme.BADGE_HEIGHT) / 2, color, false);
            badgeRight -= GAP;
        } else if (badge != null) {
            int color = row.disabled() ? AxonTheme.STATUS_CONFLICT : row.override() ? AxonTheme.STATUS_WARN : LootGui.ACCENT;
            badgeRight -= 6;
            AxonDrawHelper.drawDot(graphics, badgeRight, y + (h - 6) / 2, 6, color);
            badgeRight -= GAP;
        }
        int maxText = badgeRight - textX;
        AxonDrawHelper.drawText(graphics, font, AxonDrawHelper.ellipsize(font, LootGui.friendlyName(id), maxText), textX, y + 4,
            selected ? AxonTheme.TEXT_PRIMARY : AxonTheme.TEXT_PRIMARY);
        AxonDrawHelper.drawText(graphics, font, AxonDrawHelper.ellipsize(font, row.id(), maxText), textX, y + 16, AxonTheme.TEXT_SECONDARY);
    }

    private void renderEditor(GuiGraphicsExtractor graphics, Rect r, int mouseX, int mouseY) {
        if (pickerOpen && draft != null) {
            panel(graphics, r, "Add item / tag", mouseX, mouseY);
            picker.extractRenderState(graphics, font, mouseX, mouseY);
            return;
        }
        PoolRef ref = currentPool();
        String title = "Pool & entry editor";
        if (ref != null) {
            title += " - pool " + (poolIndex + 1) + " (" + entryCount(ref) + " items)";
        }
        panel(graphics, r, title, mouseX, mouseY);
        int x = r.x() + PAD;
        int w = r.w() - 2 * PAD;
        if (selectedId == null) {
            AxonDrawHelper.drawText(graphics, font, "Select a loot table in the browser", x, r.y() + PAD + (useTabs() ? 0 : 28), AxonTheme.TEXT_MUTED);
            return;
        }
        if (detail == null || draft == null) {
            AxonDrawHelper.drawText(graphics, font, "Loading " + selectedId + "...", x, r.y() + PAD + (useTabs() ? 0 : 28), AxonTheme.TEXT_MUTED);
            return;
        }
        if (!useTabs()) {
            String sub = "ID: " + selectedId + "  |  Mode: " + (draft.mode() == LootEditMode.OVERRIDE ? "Full override" : "Modify (safe)");
            AxonDrawHelper.drawFittedText(graphics, font, sub, x, r.y() + PAD + 12, w, AxonTheme.TEXT_SECONDARY, mouseX, mouseY);
        }

        Rect rolls = rollsRect;
        if (rolls != null && ref != null) {
            w = rolls.w();
            int ty = rolls.y() + (SMALL_CONTROL - AxonTheme.FONT_HEIGHT) / 2;
            if (ref.original()) {
                LootTableView.Pool pool = detail.original().pools().get(ref.index());
                String text = "Rolls: " + pool.rollsMin() + (pool.rollsMax() != pool.rollsMin() ? " - " + pool.rollsMax() : "")
                    + (pool.bonusRolls() > 0 ? "   Bonus: " + trimFloat(pool.bonusRolls()) : "")
                    + (pool.chance() < 1 ? "   Chance: " + LootGui.percent(pool.chance() * 100) : "");
                int tx = x + AxonDrawHelper.drawText(graphics, font, AxonDrawHelper.ellipsize(font, text, w), x, ty, AxonTheme.TEXT_SECONDARY) + PAD;
                String badge = pool.custom() ? "Original - custom rules kept" : "Original pool";
                if (tx + AxonDrawHelper.badgeWidth(font, badge) <= x + w) {
                    AxonDrawHelper.drawBadge(graphics, font, badge, tx, rolls.y() + (SMALL_CONTROL - AxonTheme.BADGE_HEIGHT) / 2,
                        AxonTheme.TEXT_MUTED, false);
                }
            } else {
                AxonDrawHelper.drawText(graphics, font, "Rolls", x, ty, AxonTheme.TEXT_SECONDARY);
                int fx = x + font.width("Rolls") + GAP + 32;
                AxonDrawHelper.drawText(graphics, font, " - ", fx + 1, ty, AxonTheme.TEXT_SECONDARY);
                int bonusX = fx + font.width(" - ") + 2 + 32 + PAD;
                if (bonusX + font.width("Bonus") + GAP + 36 + PAD + 20 <= x + w) {
                    AxonDrawHelper.drawText(graphics, font, "Bonus", bonusX, ty, AxonTheme.TEXT_SECONDARY);
                }
            }
        }

        Rect list = entryListRect;
        if (list == null || ref == null) {
            if (ref == null && list != null) {
                AxonDrawHelper.drawText(graphics, font, "No pools: + Add pool or + Add item", list.x(), list.y() + GAP, AxonTheme.TEXT_MUTED);
            }
            return;
        }
        int count = entryCount(ref);
        int visible = Math.max(1, (list.h() + GAP) / (ENTRY_ROW + GAP));
        AxonDrawHelper.enableScissor(graphics, list.x(), list.y(), list.w(), list.h());
        for (int i = 0; i < visible && entryScroll + i < count; i++) {
            int rowY = list.y() + i * (ENTRY_ROW + GAP);
            if (rowY + ENTRY_ROW > list.bottom()) {
                break;
            }
            Rect row = new Rect(list.x(), rowY, list.w() - (count > visible ? 4 : 0), ENTRY_ROW);
            renderEntryRow(graphics, ref, entryScroll + i, row, mouseX, mouseY);
        }
        AxonDrawHelper.disableScissor(graphics);
        if (count > visible) {
            int trackH = list.h();
            int thumbH = Math.max(8, trackH * visible / count);
            int thumbY = list.y() + (trackH - thumbH) * entryScroll / Math.max(1, count - visible);
            AxonDrawHelper.fillRounded(graphics, list.right() - 2, list.y(), 2, trackH, AxonTheme.BORDER_SUBTLE);
            AxonDrawHelper.fillRounded(graphics, list.right() - 2, thumbY, 2, thumbH, AxonTheme.BORDER_FOCUS);
        }
        if (count == 0) {
            AxonDrawHelper.drawText(graphics, font, "Empty pool: + Add item / tag", list.x(), list.y() + GAP, AxonTheme.TEXT_MUTED);
        }
    }

    private void renderEntryRow(GuiGraphicsExtractor graphics, PoolRef ref, int index, Rect row, int mouseX, int mouseY) {
        RowLayout layout = rowLayout(row);
        boolean hovered = AxonDrawHelper.isInside(mouseX, mouseY, row.x(), row.y(), row.w(), row.h());
        if (ref.original()) {
            LootTableView.Pool pool = detail.original().pools().get(ref.index());
            LootTableView.Entry entry = pool.entries().get(index);
            boolean removed = isRemoved(entry);
            AxonDrawHelper.drawPanel(graphics, row.x(), row.y(), row.w(), row.h(), hovered ? AxonTheme.BG_HOVER : AxonTheme.BG_ELEVATED,
                removed ? AxonTheme.withAlpha(AxonTheme.STATUS_CONFLICT, 0x99) : AxonTheme.BORDER_SUBTLE);
            ItemStack icon = LootGui.iconOf(entry);
            if (!icon.isEmpty()) {
                AxonDrawHelper.drawItem(graphics, icon, row.x() + GAP, row.y() + (row.h() - 16) / 2);
            }
            int textX = row.x() + GAP + 16 + GAP + 2;
            int keptTotal = keptWeight(pool);
            String stats = removed ? "Removed" : "w" + entry.weight() + " (" + LootGui.percent(keptTotal <= 0 ? 0 : 100.0 * entry.weight() / keptTotal) + ")"
                + "  x" + (entry.countMin() == entry.countMax() ? String.valueOf(entry.countMin()) : entry.countMin() + "-" + entry.countMax());
            int statsW = font.width(stats);
            int statsX = layout.removeX() - PAD - statsW;
            AxonDrawHelper.drawText(graphics, font, stats, statsX, layout.line1Y() + 3, removed ? AxonTheme.STATUS_CONFLICT : AxonTheme.TEXT_SECONDARY);
            int nameColor = removed ? AxonTheme.TEXT_MUTED : AxonTheme.TEXT_PRIMARY;
            AxonDrawHelper.drawFittedText(graphics, font, LootGui.nameOf(entry), textX, layout.line1Y() + 3, statsX - PAD - textX, nameColor, mouseX, mouseY);
             
            List<String> badges = new ArrayList<>();
            if (entry.kind() == LootTableView.Kind.CUSTOM || entry.custom()) {
                badges.add(layout.compact() ? "Custom - kept" : "Custom modded entry - preserved");
            }
            if (entry.killedByPlayerOnly()) {
                badges.add(layout.compact() ? "Pk" : "Player kill");
            }
            if (entry.chance() < 1) {
                badges.add((layout.compact() ? "" : "Chance ") + LootGui.percent(entry.chance() * 100));
            }
            if (entry.lootingBonus() > 0) {
                badges.add((layout.compact() ? "Lt +" : "Looting +") + trimFloat(entry.lootingBonus()));
            }
            int bx = layout.removeX() - PAD;
            for (String badge : badges) {
                int bw = AxonDrawHelper.badgeWidth(font, badge);
                if (bx - bw < textX + 40) {
                    break;
                }
                bx -= bw;
                AxonDrawHelper.drawBadge(graphics, font, badge, bx, layout.line2Y() + 1, AxonTheme.TEXT_MUTED, false);
                bx -= GAP;
            }
            String idText = entry.kind() == LootTableView.Kind.TAG ? "#" + entry.id() : entry.id();
            AxonDrawHelper.drawText(graphics, font, AxonDrawHelper.ellipsize(font, idText, bx - PAD - textX), textX, layout.line2Y() + 3, AxonTheme.TEXT_MUTED);
            return;
        }
        LootPoolDefinition pool = draft.addPools().get(ref.index());
        LootEntryDefinition entry = pool.entries().get(index);
        AxonDrawHelper.drawPanel(graphics, row.x(), row.y(), row.w(), row.h(), hovered ? AxonTheme.BG_HOVER : AxonTheme.BG_ELEVATED,
            AxonTheme.withAlpha(LootGui.ACCENT, 0x88));
        String key = entry.isTag() ? "#" + entry.cleanId() : entry.cleanId();
        ItemStack icon = LootGui.iconOf(key);
        if (!icon.isEmpty()) {
            AxonDrawHelper.drawItem(graphics, icon, row.x() + GAP, row.y() + (row.h() - 16) / 2);
        }
        int textX = row.x() + GAP + 16 + GAP + 2;
        int total = pool.totalWeight();
        String percent = "(" + LootGui.percent(total <= 0 ? 0 : 100.0 * Math.max(0, entry.weight) / total) + ")";
        AxonDrawHelper.drawText(graphics, font, percent, layout.percentX(), layout.line1Y() + 3, AxonTheme.TEXT_SECONDARY);
        AxonDrawHelper.drawFittedText(graphics, font, LootGui.nameOf(key), textX, layout.line1Y() + 3, layout.weightX() - PAD - textX,
            AxonTheme.TEXT_PRIMARY, mouseX, mouseY);
         
        int bx;
        String chanceLabel = "%";
        AxonDrawHelper.drawText(graphics, font, chanceLabel, layout.countX() + 37, layout.line2Y() + 3, AxonTheme.TEXT_SECONDARY);
        bx = layout.countX() - GAP;
        String looting = (layout.compact() ? "Lt +" : "Looting: +") + trimFloat(entry.lootingBonus);
        String kill = (layout.compact() ? "Pk: " : "Player kill: ") + (entry.killedByPlayerOnly ? "On" : "Off");
        bx = clickableBadge(graphics, looting, bx, layout.line2Y() + 1, entry.lootingBonus > 0, textX, () -> {
            entry.lootingBonus = entry.lootingBonus >= 3 ? 0 : (float) Math.floor(entry.lootingBonus) + 1;
            markDirty();
        }, mouseX, mouseY);
        bx = clickableBadge(graphics, kill, bx, layout.line2Y() + 1, entry.killedByPlayerOnly, textX, () -> {
            entry.killedByPlayerOnly = !entry.killedByPlayerOnly;
            markDirty();
        }, mouseX, mouseY);
        AxonDrawHelper.drawText(graphics, font, AxonDrawHelper.ellipsize(font, key, bx - PAD - textX), textX, layout.line2Y() + 3, AxonTheme.TEXT_MUTED);
    }

     
    private int clickableBadge(GuiGraphicsExtractor graphics, String label, int right, int y, boolean on, int minX, Runnable action, int mouseX, int mouseY) {
        int bw = AxonDrawHelper.badgeWidth(font, label);
        int x = right - bw;
        if (x < minX + 40) {
            return right;
        }
        boolean hover = AxonDrawHelper.isInside(mouseX, mouseY, x, y, bw, AxonTheme.BADGE_HEIGHT);
        int color = on ? LootGui.ACCENT : hover ? AxonTheme.TEXT_SECONDARY : AxonTheme.TEXT_MUTED;
        AxonDrawHelper.drawBadge(graphics, font, label, x, y, color, false);
        hits.add(new Hit(new Rect(x, y, bw, AxonTheme.BADGE_HEIGHT), action));
        return x - GAP;
    }

     
    private String expectedPath() {
        if (detail == null || draft == null) {
            return "-";
        }
        String saved = detail.filePath();
        boolean savedOverride = saved.contains("/overrides/");
        boolean wantOverride = draft.mode() == LootEditMode.OVERRIDE;
        if (savedOverride == wantOverride) {
            return saved;
        }
        return wantOverride ? saved.replace("/modifiers/", "/overrides/") : saved.replace("/overrides/", "/modifiers/");
    }

     

    private static int parseInt(String text, int fallback, int min) {
        try {
            return Math.max(min, Integer.parseInt(text.trim()));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static float parseFloat(String text, float fallback, float min) {
        try {
            return Math.max(min, Float.parseFloat(text.trim().replace(',', '.').replace("%", "")));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

     
    private static int[] parseRange(String text, int min, int max) {
        String value = text.trim();
        int dash = value.indexOf('-', 1);
        try {
            if (dash < 0) {
                int single = Math.max(0, Integer.parseInt(value));
                return new int[]{single, single};
            }
            int a = Math.max(0, Integer.parseInt(value.substring(0, dash).trim()));
            int b = Math.max(a, Integer.parseInt(value.substring(dash + 1).trim()));
            return new int[]{a, b};
        } catch (NumberFormatException e) {
            return new int[]{min, max};
        }
    }

    private static String trimFloat(float value) {
        return value == Math.round(value) ? String.valueOf(Math.round(value)) : String.format(Locale.ROOT, "%.2f", value).replaceAll("0+$", "");
    }
}
