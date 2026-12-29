package it.axonos.check.client.gui;

import it.axonos.check.AxonCheckCommon;
import it.axonos.check.analysis.Finding;
import it.axonos.check.client.AxonCheckClient;
import it.axonos.check.client.ItemIcons;
import it.axonos.core.client.gui.AxonButton;
import it.axonos.core.client.gui.AxonDrawHelper;
import it.axonos.core.client.gui.AxonScreen;
import it.axonos.core.client.gui.AxonScrollList;
import it.axonos.core.client.gui.AxonSearchBox;
import it.axonos.core.client.gui.AxonTabBar;
import it.axonos.core.client.gui.AxonTheme;
import it.axonos.core.platform.ModInfo;
import it.axonos.core.platform.Services;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;


public final class CheckScreen extends AxonScreen {

    private static final int PAD = AxonTheme.GRID * 2;
    private static final int GAP = AxonTheme.GRID;
    private static final int ROW = 26;
    private static final int ICON = 16;
    private static final int INDENT = 12;
    private static final Finding.Kind[] KINDS = Finding.Kind.values();

    private record Row(Finding finding, String detail) {

        boolean isRecipe() {
            return !detail.isEmpty();
        }

        String recipe() {
            return detail.substring(0, detail.indexOf(Finding.SEPARATOR));
        }

        String icon() {
            return detail.substring(detail.indexOf(Finding.SEPARATOR) + 1);
        }
    }

    private String query = "";
    private String error = "";
    private int tab;
    private boolean showIgnored;
    private double scroll;
    private int mouseX;
    private int mouseY;
    @Nullable
    private Row selected;
    @Nullable
    private AxonScrollList<Row> list;
    @Nullable
    private AxonTabBar tabs;
    @Nullable
    private AxonButton runButton;
    @Nullable
    private AxonButton ignoredButton;
    @Nullable
    private AxonButton ignoreButton;
    @Nullable
    private AxonButton ignoreModButton;
    @Nullable
    private AxonButton openButton;

    public CheckScreen() {
        super(Component.literal(AxonCheckCommon.MOD_NAME), AxonTheme.ACCENT_CORE);
        if (!AxonCheckClient.isChecked()) {
            AxonCheckClient.run();
        }
    }

    public void onResults(String message) {
        error = message;
        selected = null;
        rebuildWidgets();
    }

    @Override
    protected String historyModule() {
        return "check";
    }

    @Override
    public void onHistoryChanged() {
        AxonCheckClient.run();
        rebuildWidgets();
    }

    private static MutableComponent text(String key, Object... args) {
        return Component.translatable(AxonCheckCommon.MOD_ID + "." + key, args);
    }

    private List<Finding> visible(Finding.Kind kind, boolean ignored) {
        List<Finding> result = new ArrayList<>();
        for (Finding finding : AxonCheckClient.findings()) {
            if (finding.kind() == kind && finding.isIgnored(AxonCheckClient.ignored()) == ignored) {
                result.add(finding);
            }
        }
        return result;
    }

    private boolean matches(Finding finding) {
        String text = query.trim().toLowerCase(Locale.ROOT);
        if (text.isEmpty()) {
            return true;
        }
        if (text.startsWith("@")) {
            String mod = text.substring(1);
            return finding.mods().stream().anyMatch(name -> name.contains(mod)) || finding.subject().contains(mod + ":")
                || finding.details().stream().anyMatch(detail -> detail.startsWith(mod));
        }
        if (finding.subject().toLowerCase(Locale.ROOT).contains(text)
            || finding.kind() == Finding.Kind.UNOBTAINABLE && ItemIcons.name(finding.subject()).toLowerCase(Locale.ROOT).contains(text)) {
            return true;
        }
        for (String detail : finding.details()) {
            int icon = detail.indexOf(Finding.SEPARATOR);
            if (detail.contains(text) || icon >= 0 && ItemIcons.name(detail.substring(icon + 1)).toLowerCase(Locale.ROOT).contains(text)) {
                return true;
            }
        }
        return false;
    }

    private List<Row> rows() {
        List<Row> rows = new ArrayList<>();
        for (Finding finding : visible(KINDS[tab], showIgnored)) {
            if (matches(finding)) {
                rows.add(new Row(finding, ""));
                if (finding.kind() == Finding.Kind.CLASH) {
                    finding.details().forEach(detail -> rows.add(new Row(finding, detail)));
                }
            }
        }
        return rows;
    }

    @Override
    protected void initContent() {
        int x = contentX() + PAD;
        int width = contentWidth() - 2 * PAD;
        int y = contentY() + PAD;
        tabs = new AxonTabBar(x, y, width, accentColor);
        for (Finding.Kind kind : KINDS) {
            tabs.addTab(new AxonTabBar.Tab(text("tab." + kind.name().toLowerCase(Locale.ROOT)), visible(kind, showIgnored).size()));
        }
        tabs.setSelected(tab);
        tabs.onSelect(index -> {
            tab = index;
            scroll = 0;
            selected = null;
            rebuildWidgets();
        });
        addRenderableWidget(tabs);
        y += AxonTheme.CONTROL_HEIGHT + GAP;

        ignoredButton = AxonButton.secondary(ignoredLabel(), button -> {
            showIgnored = !showIgnored;
            scroll = 0;
            selected = null;
            rebuildWidgets();
        });
        ignoredButton.setPosition(x + width - ignoredButton.getWidth(), y);
        addRenderableWidget(ignoredButton);
        AxonSearchBox search = new AxonSearchBox(font, x, y, width - ignoredButton.getWidth() - GAP, text("search"));
        search.setValue(query);
        search.onQueryChanged(value -> {
            query = value;
            if (list != null) {
                list.setItems(rows());
                list.setScroll(0);
            }
        });
        addRenderableWidget(search);
        y += AxonTheme.CONTROL_HEIGHT + GAP;

        list = new AxonScrollList<>(x, y, width, contentY() + contentHeight() - PAD - y, ROW, accentColor, this::renderRow);
        list.onSelect(this::select);
        addRenderableWidget(list);

        runButton = addActionLeft(AxonButton.secondary(text(AxonCheckClient.isRunning() ? "running" : "run"), button -> {
            error = "";
            AxonCheckClient.run();
            rebuildWidgets();
        }));
        runButton.active = !AxonCheckClient.isRunning();
        ignoreModButton = addActionRight(AxonButton.secondary(text(showIgnored ? "restore_mod" : "ignore_mod"), button -> changeIgnored(true)));
        ignoreButton = addActionRight(AxonButton.secondary(text(showIgnored ? "restore" : "ignore"), button -> changeIgnored(false)));
        openButton = addActionRight(AxonButton.primary(text(KINDS[tab] == Finding.Kind.UNOBTAINABLE ? "create_recipe" : "open_editor"),
            accentColor, button -> openEditor()));
        list.setItems(rows());
        list.setScroll(scroll);
        list.setSelected(selected);
        updateButtons();
    }

    private Component ignoredLabel() {
        int count = 0;
        for (Finding.Kind kind : KINDS) {
            count += visible(kind, true).size();
        }
        return showIgnored ? text("back") : text("show_ignored", count);
    }

    private void select(@Nullable Row row) {
        selected = row;
        if (list != null) {
            scroll = list.getScroll();
        }
        updateButtons();
    }

    @Nullable
    private String module() {
        return selected == null ? null : selected.finding().kind() == Finding.Kind.UNOBTAINABLE ? "recipes" : selected.finding().module();
    }

    private void updateButtons() {
        if (ignoreButton == null || ignoreModButton == null || openButton == null) {
            return;
        }
        ignoreButton.active = selected != null && (!showIgnored || AxonCheckClient.ignored().contains(selected.finding().ignoreKey()));
        ignoreModButton.setVisible(KINDS[tab] != Finding.Kind.BROKEN_EDIT);
        String mod = selected == null ? null : modToIgnore(selected);
        ignoreModButton.active = mod != null && (!showIgnored || AxonCheckClient.ignored().contains(Finding.ignoreMod(mod)));
        ignoreModButton.setTooltip(mod == null ? null : Tooltip.create(Component.literal(modName(mod))));
        String module = module();
        boolean installed = module != null && AxonCheckClient.hasModule(module);
        openButton.active = installed && (selected.finding().kind() != Finding.Kind.CLASH || selected.isRecipe());
        openButton.setTooltip(module == null || installed ? null
            : Tooltip.create(text("needs_module", "AxonOS " + title(module))));
    }

    @Nullable
    private static String modToIgnore(Row row) {
        if (row.isRecipe()) {
            return Finding.namespace(row.recipe());
        }
        return row.finding().mods().size() == 1 ? row.finding().mods().iterator().next() : null;
    }

    private void changeIgnored(boolean wholeMod) {
        if (selected == null) {
            return;
        }
        String mod = modToIgnore(selected);
        String key = !wholeMod ? selected.finding().ignoreKey() : mod == null ? "" : Finding.ignoreMod(mod);
        if (!key.isEmpty()) {
            AxonCheckClient.setIgnored(key, !showIgnored);
        }
    }

    private void openEditor() {
        if (selected == null) {
            return;
        }
        Finding finding = selected.finding();
        switch (finding.kind()) {
            case UNOBTAINABLE -> AxonCheckClient.openEditor("recipes", "new", finding.subject());
            case CLASH -> AxonCheckClient.openEditor("recipes", "edit", selected.recipe());
            case BROKEN_EDIT -> AxonCheckClient.openEditor(finding.module(), "edit", finding.target());
        }
    }

    private static String modName(String mod) {
        return Services.PLATFORM.getModInfo(mod).map(ModInfo::displayName).orElse(mod);
    }

    private static String title(String id) {
        String text = id.substring(id.indexOf(':') + 1).replace('_', ' ').replace('/', ' ');
        return text.isEmpty() ? id : Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    private static ItemStack icon(Finding finding) {
        return switch (finding.kind()) {
            case UNOBTAINABLE -> ItemIcons.icon(finding.subject());
            case CLASH -> ItemStack.EMPTY;
            case BROKEN_EDIT -> new ItemStack(switch (finding.module()) {
                case "loot" -> Items.CHEST;
                case "stages" -> Items.BOOK;
                case "items" -> Items.BARRIER;
                case "unify" -> Items.COPPER_INGOT;
                default -> Items.CRAFTING_TABLE;
            });
        };
    }

    private static Component name(Finding finding) {
        return switch (finding.kind()) {
            case UNOBTAINABLE -> Component.literal(ItemIcons.name(finding.subject()));
            case CLASH -> text("clash_title", title(finding.subject()), modName(Finding.namespace(finding.subject())), finding.details().size());
            case BROKEN_EDIT -> Component.literal(title(finding.module()) + ": " + finding.subject());
        };
    }

    private static Component explanation(Finding finding) {
        return finding.blocked() == 0 ? reason(finding) : text("blocked", reason(finding), finding.blocked());
    }

    private static Component reason(Finding finding) {
        String key = "reason." + finding.reason().name().toLowerCase(Locale.ROOT);
        return switch (finding.reason()) {
            case MISSING_INGREDIENT -> text(key, String.join(", ", finding.details().stream().map(ItemIcons::name).toList()));
            case MISSING_MOD, MISSING_CONTENT -> text(key, String.join(", ", finding.details()));
            default -> text(key);
        };
    }

    private void renderRow(GuiGraphicsExtractor graphics, Row row, int x, int y, int width, int height, boolean hovered, boolean isSelected) {
        Finding finding = row.finding();
        int left = x + GAP + (row.isRecipe() ? INDENT : 0);
        ItemStack stack = row.isRecipe() ? ItemIcons.icon(row.icon()) : icon(finding);
        if (!stack.isEmpty()) {
            AxonDrawHelper.drawItem(graphics, stack, left, y + (height - ICON) / 2);
            left += ICON + GAP;
        }
        int right = x + width - GAP;
        String title = row.isRecipe() ? ItemIcons.name(row.icon()) : name(finding).getString();
        String below = row.isRecipe() ? row.recipe() : explanation(finding).getString();
        int titleY = y + (height - 2 * AxonTheme.FONT_HEIGHT - GAP) / 2 + 1;
        int belowY = titleY + AxonTheme.FONT_HEIGHT + GAP - 1;
        if (finding.kind() == Finding.Kind.UNOBTAINABLE || row.isRecipe()) {
            String mod = modName(Finding.namespace(row.isRecipe() ? row.icon() : finding.subject()));
            int modWidth = Math.min(font.width(mod), width / 3);
            AxonDrawHelper.drawFittedText(graphics, font, mod, right - modWidth, titleY, modWidth, AxonTheme.TEXT_MUTED, mouseX, mouseY);
            right -= modWidth + GAP;
        }
        AxonDrawHelper.drawFittedText(graphics, font, title, left, titleY, right - left, AxonTheme.TEXT_PRIMARY, mouseX, mouseY);
        AxonDrawHelper.drawFittedText(graphics, font, below, left, belowY, x + width - GAP - left, AxonTheme.TEXT_SECONDARY, mouseX, mouseY);
    }

    @Override
    protected void renderContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        this.mouseX = mouseX;
        this.mouseY = mouseY;
        if (list == null || !list.getItems().isEmpty()) {
            return;
        }
        Component message;
        if (!error.isEmpty()) {
            message = Component.literal(error);
        } else if (AxonCheckClient.isRunning()) {
            message = text("checking");
        } else {
            message = text(!query.isBlank() ? "no_match" : showIgnored ? "nothing_ignored" : "no_problems");
        }
        AxonDrawHelper.drawCenteredText(graphics, font, message.getString(), width / 2, list.getY() + list.getHeight() / 2,
            AxonTheme.TEXT_SECONDARY);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
