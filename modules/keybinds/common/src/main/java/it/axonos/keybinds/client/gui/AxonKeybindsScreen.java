package it.axonos.keybinds.client.gui;

import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import com.mojang.blaze3d.platform.InputConstants;
import it.axonos.core.client.gui.AxonButton;
import it.axonos.core.client.gui.AxonDrawHelper;
import it.axonos.core.client.gui.AxonScreen;
import it.axonos.core.client.gui.AxonSearchBox;
import it.axonos.core.client.gui.AxonTabBar;
import it.axonos.core.client.gui.AxonTheme;
import it.axonos.keybinds.AxonKeybindsCommon;
import it.axonos.keybinds.model.KeyChange;
import it.axonos.keybinds.model.KeybindEntry;
import it.axonos.keybinds.model.KeybindSession;
import it.axonos.keybinds.model.KeybindStats;
import it.axonos.keybinds.profile.AppliedState;
import it.axonos.keybinds.profile.KeybindProfile;
import it.axonos.keybinds.profile.ProfileManager;
import it.axonos.core.client.gui.AxonScrollList;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.sdl.SDLScancode;

import java.io.IOException;
import java.nio.file.Path;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

 
public class AxonKeybindsScreen extends AxonScreen {

    private static final int TAB_ALL = 0;
    private static final int TAB_CONFLICTS = 1;
    private static final int TAB_UNASSIGNED = 2;
    private static final int TAB_MODIFIED = 3;
    private static final int TAB_PRESETS = 4;

    private static final int VIEW_KEYBOARD = 0;
    private static final int VIEW_LIST = 1;

     
    private static final int STACKED_MIN_HEIGHT = 300;
     
    private static final int ROW_CONTROL = 20;
     
    private static final int MIN_TABLE = KeybindTableWidget.HEADER_HEIGHT + 4 * KeybindTableWidget.ROW_HEIGHT + 2;

    private KeybindSession session;
    private final String profileLabel;

    private int filterTab = TAB_ALL;
    private int viewTab = VIEW_KEYBOARD;
    private String query = "";
    @Nullable
    private InputConstants.Key keyFilter;
    @Nullable
    private KeybindEntry selectedEntry;
    private double tableScroll;
    @Nullable
    private KeybindEntry listening;
    @Nullable
    private String selectedPreset;
    private String presetName = "";

     
    @Nullable
    private String toast;
    private long toastUntil;
     
    private long resetArmedUntil;
    private static final long TOAST_MS = 5000;
    private static final long CONFIRM_MS = 3000;

    @Nullable
    private AxonTabBar filterTabs;
    @Nullable
    private KeybindTableWidget table;

     
    private int pad;
    private int stripX;
    private int stripY;
    private int stripRight;
    private boolean stripVisible;
    private int bodyX;
    private int bodyY;
    private int bodyW;
    private int bodyH;

    public AxonKeybindsScreen(@Nullable Screen parent) {
        super(Component.literal(AxonKeybindsCommon.MOD_NAME), AxonTheme.ACCENT_KEYBINDS, parent);
        this.session = KeybindSession.capture();
        this.profileLabel = describeProfile();
    }

    private static String describeProfile() {
        ProfileManager profiles = ProfileManager.get();
        Optional<KeybindProfile> defaults = profiles.readDefaults();
        if (defaults.isEmpty()) {
            return "none";
        }
        Optional<AppliedState> state = profiles.readAppliedState();
        String version = defaults.get().version();
        String applied = state.map(s -> s.appliedVersion).orElse("");
        return ProfileManager.DEFAULTS_FILE + " v" + version + (applied.equals(version) ? "" : " (not applied)");
    }

     

    private boolean useViewTabs() {
        return isCompactMode() || height < STACKED_MIN_HEIGHT;
    }

    private boolean matches(KeybindEntry entry) {
        return matches(entry, true);
    }

     
    private boolean matches(KeybindEntry entry, boolean withKeyFilter) {
        switch (filterTab) {
            case TAB_CONFLICTS -> {
                if (!entry.hasConflict()) {
                    return false;
                }
            }
            case TAB_UNASSIGNED -> {
                if (!entry.isUnbound() || entry.external() != null) {
                    return false;
                }
            }
            case TAB_MODIFIED -> {
                if (!entry.isModified()) {
                    return false;
                }
            }
            default -> {
            }
        }
        if (withKeyFilter && keyFilter != null && !entry.stagedKey().equals(keyFilter)) {
            return false;
        }
        if (query.isEmpty()) {
            return true;
        }
        String q = query.toLowerCase(Locale.ROOT);
        return entry.label().toLowerCase(Locale.ROOT).contains(q)
            || entry.modName().toLowerCase(Locale.ROOT).contains(q)
            || entry.id().toLowerCase(Locale.ROOT).contains(q)
            || (!entry.isUnbound() && entry.displayKeyName().toLowerCase(Locale.ROOT).contains(q));
    }

    private List<KeybindEntry> filteredRows() {
        List<KeybindEntry> rows = new ArrayList<>();
        for (KeybindEntry entry : session.entries()) {
            if (matches(entry)) {
                rows.add(entry);
            }
        }
        rows.sort(Comparator
            .comparing((KeybindEntry e) -> !"Minecraft".equals(e.modName()))
            .thenComparing(e -> e.modName().toLowerCase(Locale.ROOT))
            .thenComparingInt(KeybindEntry::order));
        return rows;
    }

     
    @Nullable
    private java.util.function.Predicate<InputConstants.Key> keyboardFocus() {
        if (filterTab == TAB_UNASSIGNED) {
            return key -> session.index().isFree(key);
        }
        if (filterTab == TAB_ALL && query.isEmpty()) {
            return null;
        }
        java.util.Set<InputConstants.Key> keys = new java.util.HashSet<>();
        for (KeybindEntry entry : session.entries()) {
            if (!entry.isUnbound() && matches(entry, false)) {
                keys.add(entry.stagedKey());
            }
        }
        return keys::contains;
    }

    private void refreshRows() {
        if (table != null) {
            table.setRows(filteredRows());
            table.setSelected(selectedEntry);
        }
        if (filterTabs != null) {
            KeybindStats stats = session.stats();
            filterTabs.setCount(TAB_ALL, stats.total());
            filterTabs.setCount(TAB_CONFLICTS, stats.conflictingBinds());
            filterTabs.setCount(TAB_UNASSIGNED, stats.unassigned());
            filterTabs.setCount(TAB_MODIFIED, stats.modified());
        }
        updateStatusHint();
    }

    private void showToast(String message) {
        toast = message;
        toastUntil = Util.getMillis() + TOAST_MS;
        updateStatusHint();
    }

    private void updateStatusHint() {
        if (listening != null) {
            setStatusHint(Component.literal("Press a key or mouse button for \"" + listening.label()
                + "\" - Esc unbinds, click outside to cancel"));
        } else if (toast != null && Util.getMillis() < toastUntil) {
            setStatusHint(Component.literal(toast));
        } else if (keyFilter != null) {
            setStatusHint(Component.literal("Showing actions on " + keyFilter.getDisplayName().getString()
                + " - click the key again to clear"));
        } else {
            setStatusHint(Component.literal("Modpack defaults: config/axonos/keybinds/" + ProfileManager.DEFAULTS_FILE));
        }
    }

     
    private List<InputConstants.Key> selectedKeys() {
        List<InputConstants.Key> keys = new ArrayList<>(2);
        if (keyFilter != null) {
            keys.add(keyFilter);
        }
        if (selectedEntry != null && !selectedEntry.isUnbound()) {
            keys.add(selectedEntry.stagedKey());
        }
        return keys;
    }

    private void onKeyboardClick(InputConstants.Key key) {
        if (listening != null) {
            assignListening(key);
            return;
        }
        keyFilter = key.equals(keyFilter) ? null : key;
        tableScroll = 0;
        if (keyFilter != null && useViewTabs()) {
             
            viewTab = VIEW_LIST;
            rebuildWidgets();
            return;
        }
        if (table != null) {
            table.setScroll(0);
        }
        refreshRows();
    }

     

    private void startListening(KeybindEntry entry) {
        listening = entry;
        if (table != null) {
            table.setListening(entry);
        }
        updateStatusHint();
    }

    private void stopListening() {
        listening = null;
        if (table != null) {
            table.setListening(null);
        }
        updateStatusHint();
    }

    private void assignListening(InputConstants.Key key) {
        KeybindEntry entry = listening;
        if (entry == null) {
            return;
        }
        listening = null;
        session.stage(entry, key);
        selectedEntry = entry;
        if (entry.hasConflict()) {
            showToast(entry.label() + " -> " + keyName(key) + ": conflicts with "
                + entry.conflictPartners() + " action(s)");
        } else {
            showToast(entry.label() + " -> " + keyName(key) + " (click Save changes to apply)");
        }
        afterChange();
    }

    private static String keyName(InputConstants.Key key) {
        return key.getValue() == -1 ? "None" : key.getDisplayName().getString();
    }

     
    private void afterChange() {
        rebuildWidgets();
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int keyCode = event.key();
        int modifiers = event.modifiers();
        if (listening != null) {
            assignListening(keyCode == SDLScancode.SDL_SCANCODE_ESCAPE ? InputConstants.UNKNOWN
                : InputConstants.getKey(event));
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();
        int button = event.button();
        if (listening != null && button == InputConstants.MOUSE_BUTTON_LEFT && closeButton != null
            && closeButton.isMouseOver(mouseX, mouseY)) {
             
            stopListening();
            return super.mouseClicked(event, doubleClick);
        }
        if (listening != null) {
            boolean onKeyboard = false;
            for (var child : children()) {
                if (child instanceof VirtualKeyboardWidget && child.isMouseOver(mouseX, mouseY)) {
                    onKeyboard = true;
                }
            }
            if (onKeyboard && button == InputConstants.MOUSE_BUTTON_LEFT) {
                 
                return super.mouseClicked(event, doubleClick);
            }
            boolean onTable = table != null && table.isMouseOver(mouseX, mouseY);
            if (onTable || button > InputConstants.MOUSE_BUTTON_RIGHT) {
                assignListening(InputConstants.Type.MOUSE.getOrCreate(button));
            } else {
                stopListening();
            }
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public void onClose() {
        if (listening != null) {
            stopListening();
            return;
        }
        if (session.isDirty() && minecraft != null) {
             
             
            minecraft.gui.setScreen(new UnsavedChangesScreen(this));
            return;
        }
        super.onClose();
    }

     
    @Override
    protected String historyModule() {
        return AxonKeybindsCommon.MODULE_NAME;
    }

    @Override
    public void onHistoryChanged() {
        KeybindSession fresh = KeybindSession.capture();
        for (KeybindEntry entry : session.entries()) {
            if (entry.isDirty()) {
                fresh.entry(entry.id()).ifPresent(same -> same.stage(entry.stagedKey()));
            }
        }
        fresh.refresh();
        session = fresh;
        selectedEntry = selectedEntry == null ? null : fresh.entry(selectedEntry.id()).orElse(null);
        afterChange();
    }

    private void closeAfterPrompt(boolean saveChanges) {
        if (saveChanges) {
            session.commit();
        } else {
            session.discardAll();
        }
        super.onClose();
    }

     
    private static final class UnsavedChangesScreen extends net.minecraft.client.gui.screens.ConfirmScreen {

        private final AxonKeybindsScreen parent;

        UnsavedChangesScreen(AxonKeybindsScreen parent) {
            super(parent::closeAfterPrompt, Component.literal("Unsaved keybind changes"),
                Component.literal("Save your keybind changes before closing?"),
                Component.literal("Save and close"), Component.literal("Discard changes"));
            this.parent = parent;
        }

        @Override
        public boolean keyPressed(KeyEvent event) {
        int keyCode = event.key();
        int modifiers = event.modifiers();
            if (keyCode == SDLScancode.SDL_SCANCODE_ESCAPE && minecraft != null) {
                minecraft.gui.setScreen(parent);
                return true;
            }
            return super.keyPressed(event);
        }
    }

    private void resolveConflicts() {
        int before = session.stats().conflictingBinds();
        List<KeyChange> changes = session.resolveConflicts();
        if (changes.isEmpty()) {
            showToast(before == 0 ? "No conflicts to resolve" : "Remaining conflicts only involve protected vanilla keys");
        } else {
            long unbound = changes.stream().filter(c -> c.to().getValue() == -1).count();
            showToast("Resolved " + changes.size() + " conflict(s)" + (unbound > 0 ? ", " + unbound + " unbound" : "")
                + " - click Save changes to apply");
        }
        afterChange();
    }

    private void autoBind() {
        if (session.stats().unassigned() == 0) {
            showToast("Every action already has a key");
            return;
        }
        List<KeyChange> changes = session.autoBindUnassigned(this::matches);
        showToast(changes.isEmpty() ? "No free safe keys left (or no unassigned action in this view)"
            : "Bound " + changes.size() + " action(s) to free keys - click Save changes to apply");
        afterChange();
    }

    private void exportDefaults() {
        try {
            Path file = ProfileManager.get().exportDefaults(session.stagedBindings(false));
            showToast("Exported " + session.entries().size() + " bindings to config/axonos/keybinds/"
                + file.getFileName());
        } catch (IOException e) {
            AxonKeybindsCommon.LOGGER.error("Could not export keybind defaults", e);
            showToast("Export failed: " + e.getMessage());
        }
    }

    private void resetAll() {
        if (Util.getMillis() > resetArmedUntil) {
            resetArmedUntil = Util.getMillis() + CONFIRM_MS;
            showToast("Click Reset all again to restore every default key");
            rebuildWidgets();
            return;
        }
        resetArmedUntil = 0;
        session.resetAllToDefault();
        showToast("All keys reset to defaults - click Save changes to apply");
        afterChange();
    }

    private void save() {
        int saved = session.commit();
        showToast(saved == 0 ? "Nothing to save" : "Saved " + saved + " keybind change(s)");
        afterChange();
    }

    private void loadPreset() {
        if (selectedPreset == null) {
            showToast("Select a preset first");
            return;
        }
        if (selectedPreset.equals(ProfileManager.DEFAULTS_FILE)) {
            applyModpackDefaults();
            return;
        }
        Optional<KeybindProfile> preset = ProfileManager.get().loadPreset(selectedPreset);
        if (preset.isEmpty()) {
            showToast("Could not read presets/" + selectedPreset + ".json");
            return;
        }
        int staged = session.stageProfile(preset.get());
        showToast("Loaded preset " + selectedPreset + " (" + staged + " bindings) - click Save changes to apply");
        afterChange();
    }

    private void applyModpackDefaults() {
        Optional<KeybindProfile> defaults = ProfileManager.get().readDefaults();
        if (defaults.isEmpty()) {
            showToast("No config/axonos/keybinds/" + ProfileManager.DEFAULTS_FILE + " found");
            return;
        }
        int staged = session.stageProfile(defaults.get());
        showToast("Staged " + staged + " modpack default bindings - click Save changes to apply");
        afterChange();
    }

    private void savePreset() {
        String name = presetName.trim();
        if (name.isEmpty()) {
            showToast("Type a preset name first");
            return;
        }
        try {
            Path file = ProfileManager.get().savePreset(name, session.stagedBindings(false));
            String slug = file.getFileName().toString().replace(".json", "");
            selectedPreset = slug;
            presetName = "";
            showToast("Saved preset presets/" + file.getFileName());
        } catch (IOException e) {
            AxonKeybindsCommon.LOGGER.error("Could not save keybind preset", e);
            showToast("Saving the preset failed: " + e.getMessage());
        }
        rebuildWidgets();
    }

     

    @Override
    protected void initContent() {
        filterTabs = null;
        table = null;
        pad = height < STACKED_MIN_HEIGHT ? 4 : 8;
        boolean viewTabs = useViewTabs();

         
        int headerLeft = headerCenterLeft();
        int headerAvailable = headerCenterRight() - headerLeft;
        boolean searchInHeader = headerAvailable >= 480;
        int tabsX = headerLeft;
        if (searchInHeader) {
            int searchW = Math.max(120, Math.min(200, headerAvailable * 35 / 100));
            addSearch(headerLeft, headerControlY(), searchW, AxonTheme.CONTROL_HEIGHT);
            tabsX = headerLeft + searchW + 8;
        }
        int tabsW = headerCenterRight() - tabsX;
        if (tabsW >= 120) {
            filterTabs = buildFilterTabs(tabsX, headerControlY(), tabsW);
            addRenderableWidget(filterTabs);
        }

         
        int x = contentX() + pad;
        int y = contentY() + pad;
        int w = contentWidth() - 2 * pad;
        int rowX = x;
        boolean rowHasControls = viewTabs || !searchInHeader;
        if (viewTabs) {
            int viewW = Math.min(176, w * 40 / 100);
            AxonTabBar views = new AxonTabBar(rowX, y, viewW, ROW_CONTROL, accentColor)
                .addTab(new AxonTabBar.Tab(Component.literal("Keyboard")))
                .addTab(new AxonTabBar.Tab(Component.literal("List")));
            views.setSelected(viewTab);
            views.onSelect(index -> {
                viewTab = index;
                rebuildWidgets();
            });
            addRenderableWidget(views);
            rowX += viewW + 8;
        }
        if (!searchInHeader) {
            int searchW = Math.max(80, Math.min(180, x + w - rowX));
            addSearch(rowX, y, searchW, ROW_CONTROL);
            rowX += searchW + 8;
        }
        stripX = rowX;
        stripY = y + (rowHasControls ? (ROW_CONTROL - AxonTheme.FONT_HEIGHT) / 2 : 0);
        stripRight = x + w;
        stripVisible = true;
        int rowH = rowHasControls ? ROW_CONTROL : AxonTheme.FONT_HEIGHT + 4;

        bodyX = x;
        bodyY = y + rowH + pad;
        bodyW = w;
        bodyH = Math.max(0, contentY() + contentHeight() - pad - bodyY);

        if (filterTab == TAB_PRESETS) {
            initPresetsPanel(bodyX, bodyY, bodyW, bodyH);
        } else if (viewTabs) {
            if (viewTab == VIEW_KEYBOARD) {
                addKeyboard(bodyX, bodyY, bodyW, bodyH);
            } else {
                addTable(bodyX, bodyY, bodyW, bodyH);
            }
        } else {
            int keyboardH = Math.min(VirtualKeyboardWidget.preferredHeight(bodyW), bodyH - MIN_TABLE - pad);
            keyboardH = Math.max(keyboardH, bodyH * 45 / 100);
            addKeyboard(bodyX, bodyY, bodyW, keyboardH);
            addTable(bodyX, bodyY + keyboardH + pad, bodyW, bodyH - keyboardH - pad);
        }

        initActionBar();
        refreshRows();
    }

    private void addSearch(int x, int y, int w, int h) {
        AxonSearchBox search = new AxonSearchBox(font, x, y, w, h, Component.literal("Search keybinds, mods, actions..."));
        search.setValue(query);
        search.onQueryChanged(value -> {
            query = value.trim();
            if (table != null) {
                table.setScroll(0);
            }
            refreshRows();
        });
        addRenderableWidget(search);
    }

    private AxonTabBar buildFilterTabs(int x, int y, int w) {
        KeybindStats stats = session.stats();
         
        int fullWidth = font.width("AllConflictsUnassignedModifiedPresets") + 5 * 2 * AxonTabBar.PADDING_X
            + 4 * AxonTabBar.GAP + 2 * 12;
        boolean shortLabels = w < fullWidth;
        AxonTabBar tabs = new AxonTabBar(x, y, w, accentColor)
            .addTab(new AxonTabBar.Tab(Component.literal("All"), stats.total()))
            .addTab(new AxonTabBar.Tab(Component.literal(shortLabels ? "Confl" : "Conflicts"), stats.conflictingBinds(),
                AxonTheme.STATUS_CONFLICT))
            .addTab(new AxonTabBar.Tab(Component.literal(shortLabels ? "Unset" : "Unassigned"), stats.unassigned(),
                AxonTheme.STATUS_OK))
            .addTab(new AxonTabBar.Tab(Component.literal(shortLabels ? "Edited" : "Modified"), stats.modified()))
            .addTab(new AxonTabBar.Tab(Component.literal(shortLabels ? "Preset" : "Presets")));
        tabs.setSelected(filterTab);
        tabs.onSelect(index -> {
            boolean layoutChanges = (index == TAB_PRESETS) != (filterTab == TAB_PRESETS);
            filterTab = index;
            if (layoutChanges) {
                rebuildWidgets();
            } else {
                if (table != null) {
                    table.setScroll(0);
                }
                refreshRows();
            }
        });
        return tabs;
    }

    private void addKeyboard(int x, int y, int w, int h) {
        VirtualKeyboardWidget keyboard = new VirtualKeyboardWidget(x, y, w, h, accentColor, session::index,
            this::selectedKeys, this::keyboardFocus);
        keyboard.onKeyClick(this::onKeyboardClick);
        keyboard.onLayoutChange(this::rebuildWidgets);
        addRenderableWidget(keyboard);
    }

    private void addTable(int x, int y, int w, int h) {
        table = new KeybindTableWidget(x, y, w, h, accentColor);
        table.onSelect(entry -> selectedEntry = entry);
        table.onKeyCellClick(this::startListening);
        table.onResetClick(entry -> {
            session.resetToDefault(entry);
            showToast(entry.label() + " reset to " + keyName(entry.defaultKey()) + " - click Save changes to apply");
            afterChange();
        });
        table.setListening(listening);
        table.setRows(filteredRows());
        table.setSelected(selectedEntry);
        table.setScroll(tableScroll);
        addRenderableWidget(table);
    }

    private void initActionBar() {
        boolean shortLabels = width < 760;
        KeybindStats stats = session.stats();
        String resolve = shortLabels ? "Resolve (" + stats.conflictingKeys() + ")"
            : "Resolve conflicts (" + stats.conflictingKeys() + ")";
        AxonButton resolveButton = addActionLeft(AxonButton.danger(Component.literal(resolve), b -> resolveConflicts()));
        resolveButton.active = stats.conflictingBinds() > 0;
        AxonButton autoBind = addActionLeft(AxonButton.secondary(
            Component.literal(shortLabels ? "Auto-bind" : "Auto-bind unassigned"), b -> autoBind()));
        autoBind.setAccentColor(AxonTheme.STATUS_OK);
        autoBind.active = stats.unassigned() > 0;
        if (width >= 640) {
            AxonButton vanilla = addActionLeft(AxonButton.secondary(Component.literal("Vanilla"), b -> {
                if (minecraft != null) {
                    it.axonos.keybinds.client.AxonKeybindsClient.openVanillaScreen(minecraft, parent);
                }
            }));
            vanilla.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(
                "Open the vanilla Key Binds list (or hold Shift when clicking Key Binds...)")));
        }
        addActionRight(AxonButton.secondary(
            Component.literal(shortLabels ? "Export" : "Export defaults (.json)"), b -> exportDefaults()));
        boolean resetArmed = Util.getMillis() < resetArmedUntil;
        String resetLabel = resetArmed ? (shortLabels ? "Confirm" : "Confirm reset") : shortLabels ? "Reset" : "Reset all";
        AxonButton reset = addActionRight(resetArmed ? AxonButton.danger(Component.literal(resetLabel), b -> resetAll())
            : AxonButton.secondary(Component.literal(resetLabel), b -> resetAll()));
        reset.setAccentColor(accentColor);
        AxonButton save = addActionRight(AxonButton.primary(
            Component.literal(shortLabels ? "Save" : "Save changes"), accentColor, b -> save()));
        save.active = session.isDirty();
    }

    @Override
    public void resize(int width, int height) {
        if (table != null) {
            tableScroll = table.getScroll();
        }
        super.resize(width, height);
    }

    @Override
    protected void rebuildWidgets() {
        if (table != null) {
            tableScroll = table.getScroll();
        }
        super.rebuildWidgets();
    }

     

    @Override
    protected void renderContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        if (stripVisible) {
            renderTelemetry(graphics);
        }
        if (filterTab == TAB_PRESETS) {
            renderPresetsPanel(graphics);
        }
    }

     
    private void renderTelemetry(GuiGraphicsExtractor graphics) {
        KeybindStats stats = session.stats();
        int available = stripRight - stripX;
        boolean wide = available >= 300;
        String[][] counters = {
            {wide ? "Total bindings: " : "Total ", String.valueOf(stats.total())},
            {wide ? "Conflicts: " : "Confl ", String.valueOf(stats.conflictingBinds())},
            {wide ? "Unassigned: " : "Unset ", String.valueOf(stats.unassigned())},
        };
        int[] valueColors = {AxonTheme.TEXT_PRIMARY,
            stats.conflictingBinds() > 0 ? AxonTheme.STATUS_CONFLICT : AxonTheme.TEXT_PRIMARY, AxonTheme.TEXT_PRIMARY};
        String separator = "  |  ";

        int countersW = 0;
        for (int i = 0; i < counters.length; i++) {
            countersW += font.width(counters[i][0]) + font.width(counters[i][1]) + (i > 0 ? font.width(separator) : 0);
        }
        if (countersW > available) {
            return;
        }
        int x = stripX;
        for (int i = 0; i < counters.length; i++) {
            if (i > 0) {
                x = AxonDrawHelper.drawText(graphics, font, separator, x, stripY, AxonTheme.BORDER_FOCUS);
            }
            x = AxonDrawHelper.drawText(graphics, font, counters[i][0], x, stripY, AxonTheme.TEXT_SECONDARY);
            x = AxonDrawHelper.drawText(graphics, font, counters[i][1], x, stripY, valueColors[i]);
        }

        int right = stripRight;
        String profile = profileLabel + (session.isDirty() ? " (modified)" : "");
        int profileW = font.width("Profile: ") + font.width(profile);
        if (right - profileW >= x + 16) {
            int px = right - profileW;
            px = AxonDrawHelper.drawText(graphics, font, "Profile: ", px, stripY, AxonTheme.TEXT_SECONDARY);
            AxonDrawHelper.drawText(graphics, font, profile, px, stripY, AxonTheme.TEXT_PRIMARY);
            right -= profileW + 16;
        }

        String[] legend = {"Selected", "Free", "Conflict", "Assigned"};
         
        int[] legendColors = {0xFFFFFF55, AxonTheme.STATUS_OK, AxonTheme.STATUS_CONFLICT, AxonTheme.TEXT_PRIMARY};
        int legendW = 0;
        for (String label : legend) {
            legendW += font.width(label) + 8;
        }
        legendW -= 8;
        if (right - legendW >= x + 16) {
            int lx = right - legendW;
            for (int i = 0; i < legend.length; i++) {
                lx = AxonDrawHelper.drawText(graphics, font, legend[i], lx, stripY, legendColors[i]) + 8;
            }
        }
    }

    private void initPresetsPanel(int x, int y, int w, int h) {
        int inner = 8;
        int cx = x + inner;
        int cw = w - 2 * inner;
        int cy = y + inner + 12;
        boolean narrow = cw < 360;

         
        AxonButton saveAs = AxonButton.secondary(Component.literal(narrow ? "Save as" : "Save current as preset"),
            b -> savePreset());
        saveAs.setAccentColor(accentColor);
        int fieldW = Math.max(60, cw - saveAs.getWidth() - 8);
        AxonSearchBox name = new AxonSearchBox(font, cx, cy, fieldW, ROW_CONTROL, Component.literal("Preset name..."));
        name.setIconVisible(false);
        name.setValue(presetName);
        name.onQueryChanged(value -> presetName = value);
        addRenderableWidget(name);
        saveAs.setPosition(cx + fieldW + 8, cy);
        saveAs.setHeight(ROW_CONTROL);
        addRenderableWidget(saveAs);

         
        int buttonsY = y + h - inner - ROW_CONTROL;
        AxonButton load = AxonButton.primary(Component.literal("Load"), accentColor, b -> loadPreset());
        load.setPosition(cx, buttonsY);
        load.setHeight(ROW_CONTROL);
        load.active = selectedPreset != null;
        addRenderableWidget(load);
        AxonButton applyDefaults = AxonButton.secondary(
            Component.literal(narrow ? "Modpack defaults" : "Apply modpack defaults"), b -> applyModpackDefaults());
        applyDefaults.setAccentColor(accentColor);
        applyDefaults.setPosition(cx + load.getWidth() + 8, buttonsY);
        applyDefaults.setHeight(ROW_CONTROL);
        applyDefaults.active = ProfileManager.get().readDefaults().isPresent();
        addRenderableWidget(applyDefaults);

         
        int listY = cy + ROW_CONTROL + 8;
        int listH = buttonsY - 8 - listY;
        if (listH < 20) {
            return;
        }
        List<String> items = new ArrayList<>();
        if (ProfileManager.get().readDefaults().isPresent()) {
            items.add(ProfileManager.DEFAULTS_FILE);
        }
        items.addAll(ProfileManager.get().listPresets());
        AxonScrollList<String> list = new AxonScrollList<>(cx, listY, cw, listH, 16, accentColor,
            (g, item, rx, ry, rw, rh, hovered, selected) -> {
                boolean defaults = item.equals(ProfileManager.DEFAULTS_FILE);
                String label = defaults ? "Modpack defaults (" + profileLabel + ")" : item;
                AxonDrawHelper.drawText(g, font, AxonDrawHelper.ellipsize(font, label, rw - 16), rx + 8,
                    ry + (rh - AxonTheme.FONT_HEIGHT) / 2, defaults ? AxonTheme.TEXT_SECONDARY : AxonTheme.TEXT_PRIMARY);
            });
        list.setItems(items);
        list.setSelected(selectedPreset);
        list.onSelect(item -> {
            selectedPreset = item;
            rebuildWidgets();
        });
        addRenderableWidget(list);
    }

    private void renderPresetsPanel(GuiGraphicsExtractor graphics) {
        AxonDrawHelper.drawPanel(graphics, bodyX, bodyY, bodyW, bodyH, AxonTheme.BG_SURFACE, AxonTheme.BORDER_SUBTLE);
        AxonDrawHelper.drawText(graphics, font, "Presets  -  config/axonos/keybinds/presets/", bodyX + 8, bodyY + 8,
            AxonTheme.TEXT_SECONDARY);
        if (ProfileManager.get().listPresets().isEmpty() && ProfileManager.get().readDefaults().isEmpty()) {
            AxonDrawHelper.drawCenteredText(graphics, font, "No presets yet: name one and click Save",
                bodyX + bodyW / 2, bodyY + bodyH / 2, AxonTheme.TEXT_MUTED);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        float partialTick = graphics.partialTicks();
        if (toast != null && Util.getMillis() >= toastUntil) {
            toast = null;
        }
        if (resetArmedUntil != 0 && Util.getMillis() >= resetArmedUntil) {
            resetArmedUntil = 0;
            rebuildWidgets();
        }
        updateStatusHint();
        super.extractRenderState(graphics);
    }
}
