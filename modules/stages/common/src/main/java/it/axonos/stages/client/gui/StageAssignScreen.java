package it.axonos.stages.client.gui;

import it.axonos.core.client.gui.AxonButton;
import it.axonos.core.client.gui.AxonDrawHelper;
import it.axonos.core.client.gui.AxonScreen;
import it.axonos.core.client.gui.AxonScrollList;
import it.axonos.core.client.gui.AxonTabBar;
import it.axonos.core.client.gui.AxonTheme;
import it.axonos.core.util.AxonRegistryHelper;
import it.axonos.stages.client.AxonStagesClient;
import it.axonos.stages.client.ClientRecipes;
import it.axonos.stages.client.ClientStages;
import it.axonos.stages.client.StageClientListener;
import it.axonos.stages.model.Selector;
import it.axonos.stages.model.StageDefinition;
import it.axonos.stages.model.StageIndex;
import it.axonos.stages.network.StageEditPayload;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;


public final class StageAssignScreen extends AxonScreen implements StageClientListener {

    private static final int ROW = 24;
    private static final int GAP = AxonTheme.GRID;
    private static final int PAD = AxonTheme.GRID * 2;
    private static final int MAX_WIDTH = 320;

    private final RecipeHolder<?> recipe;
    private final String machineMod;
    private final String recipeId;
    private final ItemStack output;
    private final Map<StageDefinition, Integer> lockedRecipes = new HashMap<>();
    private List<RecipeHolder<?>> sameItem = List.of();
    private boolean everyRecipe;
    private int captionY;
    private double scroll;
    @Nullable
    private AxonScrollList<StageDefinition> list;

    public StageAssignScreen(@Nullable Screen parent, RecipeHolder<?> recipe, String machineMod) {
        super(Component.literal("Lock recipe"), StageIcons.ACCENT, parent);
        this.recipe = recipe;
        this.machineMod = machineMod;
        this.recipeId = recipe.id().identifier().toString();
        Minecraft client = Minecraft.getInstance();
        this.output = client.level == null ? ItemStack.EMPTY : StageIndex.resultOf(recipe, client.level.registryAccess());
    }

    private String entry() {
        return everyRecipe ? Selector.OUTPUT_PREFIX + AxonRegistryHelper.itemId(output.getItem()) : recipeId;
    }

    private List<RecipeHolder<?>> recipes() {
        if (!everyRecipe || minecraft == null || minecraft.level == null) {
            return List.of(recipe);
        }
        if (sameItem.isEmpty()) {
            sameItem = ClientRecipes.all().stream()
                .filter(other -> StageIndex.resultOf(other, minecraft.level.registryAccess()).is(output.getItem())).toList();
        }
        return sameItem.isEmpty() ? List.of(recipe) : sameItem;
    }

    private int panelWidth() {
        return Math.min(MAX_WIDTH, width - 2 * PAD);
    }

    private int panelX() {
        return (width - panelWidth()) / 2;
    }

    @Override
    protected void initContent() {
        lockedRecipes.clear();
        int top = contentY() + PAD + 12 + GAP;
        if (!output.isEmpty()) {
            AxonTabBar scope = new AxonTabBar(panelX(), contentY() + PAD, panelWidth(), AxonTheme.CONTROL_HEIGHT, accentColor);
            scope.addTab(new AxonTabBar.Tab(Component.literal("Only this recipe")));
            scope.addTab(new AxonTabBar.Tab(Component.literal("Every recipe for this item")));
            scope.setSelected(everyRecipe ? 1 : 0);
            scope.onSelect(index -> {
                everyRecipe = index == 1;
                rebuildWidgets();
            });
            addRenderableWidget(scope);
            top += AxonTheme.CONTROL_HEIGHT + GAP;
        }
        captionY = top - 12 - GAP;
        AxonScrollList<StageDefinition> stages = new AxonScrollList<>(panelX(), top, panelWidth(),
            Math.max(ROW, contentY() + contentHeight() - PAD - top), ROW, accentColor, this::renderRow);
        stages.setItems(ClientStages.index().stages());
        stages.setScroll(scroll);
        stages.onSelect(stage -> {
            stages.setSelected(null);
            toggle(stage);
        });
        list = addRenderableWidget(stages);
        addActionLeft(AxonButton.secondary(Component.literal("Manage stages"), b -> {
            if (minecraft != null) {
                minecraft.gui.setScreen(new StageEditorScreen(this));
            }
        }));
    }

    private int countLocked(StageDefinition stage) {
        if (minecraft == null || minecraft.level == null) {
            return 0;
        }
        StageIndex only = new StageIndex(List.of(stage));
        return (int) recipes().stream()
            .filter(shown -> !only.recipe(shown, minecraft.level.registryAccess(), machineMod).isEmpty()).count();
    }

    private int lockedNow(StageDefinition stage) {
        return lockedRecipes.computeIfAbsent(stage, this::countLocked);
    }

    private boolean isLocked(StageDefinition stage) {
        return lockedNow(stage) == recipes().size();
    }

    private StageDefinition with(StageDefinition stage, String entry) {
        StageDefinition copy = stage.copy();
        copy.locks.recipes.removeAll(List.of(entry(), "!" + entry()));
        if (!entry.isEmpty()) {
            copy.locks.recipes.add(entry);
        }
        return copy;
    }

    private void toggle(StageDefinition stage) {
        int wanted = isLocked(stage) ? 0 : recipes().size();
        for (String entry : List.of("", wanted == 0 ? "!" + entry() : entry())) {
            if (countLocked(with(stage, entry)) == wanted) {
                AxonStagesClient.send(StageEditPayload.Action.TOGGLE_RECIPE, stage.id, entry.isEmpty() ? "~" + entry() : entry);
                return;
            }
        }
        if (everyRecipe && !stage.locks.recipes.contains(entry())) {
            AxonStagesClient.send(StageEditPayload.Action.TOGGLE_RECIPE, stage.id, entry());
            return;
        }
        setStatusHint(Component.literal("Another exclusion of " + stage.displayName() + " keeps " + (everyRecipe ? "some free" : "it free")));
    }

    private String note(StageDefinition stage) {
        int locked = lockedNow(stage);
        if (locked > 0 && locked < recipes().size()) {
            return " (" + locked + " of " + recipes().size() + " locked)";
        }
        if (stage.locks.recipes.contains("!" + entry())) {
            return " (excluded)";
        }
        return locked > 0 && !stage.locks.recipes.contains(entry()) ? " (already covered)" : "";
    }

    private void renderRow(GuiGraphicsExtractor graphics, StageDefinition stage, int x, int y, int w, int h, boolean hovered, boolean selected) {
        AxonDrawHelper.drawCheckbox(graphics, x + GAP, y + (h - AxonDrawHelper.CHECKBOX_SIZE) / 2, isLocked(stage), hovered);
        int iconX = x + GAP + AxonDrawHelper.CHECKBOX_SIZE + GAP;
        AxonDrawHelper.drawItem(graphics, StageIcons.of(stage), iconX, y + (h - 16) / 2);
        String text = stage.displayName() + note(stage);
        int textX = iconX + 16 + GAP;
        AxonDrawHelper.drawText(graphics, font, AxonDrawHelper.ellipsize(font, text, x + w - GAP - textX), textX,
            y + (h - AxonTheme.FONT_HEIGHT) / 2, AxonTheme.TEXT_PRIMARY);
    }

    @Override
    protected void renderContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        if (list != null) {
            scroll = list.getScroll();
        }
        int y = captionY;
        String caption = everyRecipe ? output.getHoverName().getString() + ": " + recipes().size() + (recipes().size() == 1 ? " recipe" : " recipes") : recipeId;
        AxonDrawHelper.drawFittedText(graphics, font, caption, panelX(), y, panelWidth(), AxonTheme.TEXT_SECONDARY, mouseX, mouseY);
        List<StageDefinition> stages = list == null ? List.of() : list.getItems();
        if (stages.isEmpty()) {
            AxonDrawHelper.drawFittedText(graphics, font, "No stages yet: create one with Manage stages", panelX(), y + 30, panelWidth(),
                AxonTheme.TEXT_PRIMARY, mouseX, mouseY);
        }
    }

    @Override
    public void onStagesChanged() {
        rebuildWidgets();
    }

    @Override
    public void onStageResult(boolean success, String stageId, String message) {
        setStatusHint(Component.literal(message));
    }
}
