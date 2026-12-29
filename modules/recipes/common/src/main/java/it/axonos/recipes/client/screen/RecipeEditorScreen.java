package it.axonos.recipes.client.screen;

import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import it.axonos.core.client.gui.AxonButton;
import it.axonos.core.client.gui.AxonDrawHelper;
import it.axonos.core.client.gui.AxonScreen;
import it.axonos.core.client.gui.AxonScrollList;
import it.axonos.core.client.gui.AxonSearchBox;
import it.axonos.core.client.gui.AxonTabBar;
import it.axonos.core.client.gui.AxonTheme;
import it.axonos.core.client.gui.AxonToggle;
import it.axonos.core.config.AxonConfigManager;
import it.axonos.core.util.AxonRegistryHelper;
import it.axonos.recipes.client.AxonRecipesClient;
import it.axonos.recipes.data.CustomRecipeEntry;
import it.axonos.recipes.data.RecipeKind;
import it.axonos.recipes.network.RecipeActionPayload;
import it.axonos.recipes.network.RecipeSyncPayload;
import it.axonos.recipes.schema.ParamSpec;
import it.axonos.recipes.schema.RecipeSchema;
import it.axonos.recipes.schema.RecipeSchemas;
import it.axonos.recipes.schema.SlotModel;
import it.axonos.recipes.schema.SlotSpec;
import it.axonos.core.client.gui.AxonTextArea;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.sdl.SDLScancode;
import com.mojang.blaze3d.platform.InputConstants;
import it.axonos.recipes.AxonRecipesCommon;
import net.minecraft.client.gui.screens.Screen;
import it.axonos.recipes.client.preview.PreviewProvider;
import it.axonos.recipes.client.preview.PreviewSlot;
import it.axonos.recipes.client.preview.RecipePreview;
import it.axonos.recipes.client.preview.RecipePreviews;
import net.minecraft.world.item.crafting.RecipeHolder;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

 
public class RecipeEditorScreen extends AxonScreen implements RecipeGridWidget.Host, SchemaSlotsWidget.Host,
    it.axonos.recipes.client.RecipeServerListener {

    private static final int PAD = 8;
    private static final int ROW_HEIGHT = 28;
    private static final int TITLE_ROW = 24;
     
    private static final int MIN_COLUMNS_HEIGHT = 360;
    private static final String NEW_RECIPE_ID = "axonos:new_recipe";

    private static final int TYPE_ALL = 0;
    private static final int TYPE_CRAFTING = 1;
    private static final int TYPE_COOKING = 2;
     
    private static final int TYPE_OTHER = 3;
    private static final int TYPE_CUSTOM = 4;
    private static final int TYPE_DISABLED = 5;

    private static final int SOURCE_ALL = 0;
    private static final int SOURCE_MODDED = 1;
    private static final int SOURCE_VANILLA = 2;

    private static final int TAB_BROWSER = 0;
    private static final int TAB_EDITOR = 1;

    private static final int PICK_ITEMS = 0;
    private static final int PICK_INVENTORY = 1;
    private static final int PICK_TAGS = 2;
    private static final int PICK_FLUIDS = 3;
    private static final int PICK_TYPES = 4;
     
    private static final int PICK_SCHEMA_SLOT = 100;
     
    private static final int PICK_RECIPE_TYPE = 101;

    private static final RecipeKind[] KIND_TABS = {RecipeKind.SHAPED, RecipeKind.SMELTING, RecipeKind.BLASTING, RecipeKind.SMOKING};
     
    private static final String RAW_JSON_TYPE = "*json";

    private record Rect(int x, int y, int w, int h) {
        int right() {
            return x + w;
        }

        int bottom() {
            return y + h;
        }
    }

    private record Label(String text, int x, int y) {
    }

     
    private record KnownType(@Nullable RecipeKind kind, String typeId) {
    }

     
    private record ReadOnlySlot(int x, int y, Ingredient ingredient) {
    }

     

    private CustomRecipeEntry entry;
    private String baselineJson;
    @Nullable
    private Identifier selectedId;
    private boolean idTouched;
     
    private final String[] tagBase = new String[9];
     
    @Nullable
    private BrowserEntry readOnly;
    private List<Ingredient> readOnlyIngredients = List.of();
    private List<String> readOnlyIngredientNames = List.of();
    private final Map<Identifier, KnownType> knownTypes = new java.util.HashMap<>();
     
    private boolean jsonMode;
     
    private boolean visualMode = true;
     
    @Nullable
    private Rect previewRect;
    @Nullable
    private RecipePreview preview;
     
    @Nullable
    private String previewKey;
     
    private boolean previewInvalid;
     
    @Nullable
    private String previewError;
     
    private long previewBuiltAt;
     
    private int previewX;
    private int previewY;
    private float previewScale = 1F;
     
    @Nullable
    private String jsonText;
    @Nullable
    private String jsonError;
     
    private int formFirstRow;
    private boolean formHasMore;
     
    @Nullable
    private Identifier pendingExport;
    @Nullable
    private SlotModel pickModel;
    private int pickIndex;

    private List<BrowserEntry> allEntries = List.of();
    private String browserQuery = "";
    private int typeFilter = TYPE_ALL;
    private int sourceFilter = SOURCE_ALL;
    private double browserScroll;
    private int compactTab = TAB_BROWSER;

    private int pickerSlot = -1;
    private int pickerMode = PICK_ITEMS;
    private String pickerQuery = "";
    @Nullable
    private List<ItemPickerWidget.Entry> itemCache;
    @Nullable
    private List<ItemPickerWidget.Entry> tagCache;


    private String statusMessage = "";
    private boolean statusOk = true;
    @Nullable
    private RecipeActionPayload.Action pending;

     

    @Nullable
    private Rect browserRect;
    @Nullable
    private Rect editorRect;
    @Nullable
    private Rect pickerRect;
    private final List<Label> labels = new ArrayList<>();
    private final List<ReadOnlySlot> readOnlySlots = new ArrayList<>();
    @Nullable
    private AxonScrollList<BrowserEntry> browserList;
    @Nullable
    private RecipeGridWidget grid;
    @Nullable
    private ItemPickerWidget picker;
    @Nullable
    private Rect settingsRect;
    private boolean settingsTitled = true;
    private int viewerScroll;
    private int viewerContentHeight;

     
    @Nullable
    private Identifier focusId;

    public RecipeEditorScreen() {
        this(null);
    }

    private RecipeEditorScreen(@Nullable Screen parent) {
        super(Component.literal("AxonOS Recipes"), AxonTheme.ACCENT_RECIPES, parent);
        loadEntry(newBlankEntry(), null);
    }


    public static RecipeEditorScreen open(@Nullable Screen parent, String focus) {
        RecipeEditorScreen screen = new RecipeEditorScreen(parent);
        if (focus.startsWith(RecipeSyncPayload.NEW_PREFIX)) {
            Identifier item = AxonRegistryHelper.parseId(focus.substring(RecipeSyncPayload.NEW_PREFIX.length()));
            if (item != null) {
                Identifier base = Identifier.fromNamespaceAndPath("axonos", item.getNamespace() + "_" + item.getPath().replace('/', '_'));
                Identifier id = base;
                for (int copy = 2; AxonRecipesClient.customEntries().containsKey(id); copy++) {
                    id = base.withSuffix("_" + copy);
                }
                screen.entry.setId(id.toString());
                screen.idTouched = true;
                screen.entry.setResult(item.toString());
                screen.compactTab = TAB_EDITOR;
            }
        } else if (!focus.isEmpty()) {
            screen.focusId = AxonRegistryHelper.parseId(focus);
        }
        return screen;
    }

     
    public static RecipeEditorScreen focused(Identifier id) {
        RecipeEditorScreen screen = new RecipeEditorScreen();
        screen.focusId = id;
        return screen;
    }

    @Override
    public void tick() {
        super.tick();
        if (focusId != null && !allEntries.isEmpty()) {
            Identifier id = focusId;
            focusId = null;
            allEntries.stream().filter(e -> e.id().equals(id)).findFirst().ifPresent(e -> {
                selectEntry(e);
                rebuildWidgets();
            });
        }
    }

    @Override
    public boolean isPauseScreen() {
         
        return false;
    }

     

    @Override
    public CustomRecipeEntry entry() {
        return entry;
    }

    @Override
    public int accentColor() {
        return accentColor;
    }

    @Override
    public void openPicker(int slot) {
        pickerSlot = slot;
        pickerQuery = "";
        if (slot == RecipeGridWidget.OUTPUT && pickerMode == PICK_TAGS) {
            pickerMode = PICK_ITEMS;
        }
        rebuildWidgets();
    }

    @Override
    public void clearSlot(int slot) {
        if (slot == RecipeGridWidget.OUTPUT) {
            entry.setResult("");
        } else {
            entry.setIngredient(slot, "");
            tagBase[slot] = null;
        }
    }

    @Override
    public void cycleTag(int slot) {
        String value = entry.getIngredient(slot);
        String base = CustomRecipeEntry.isTag(value) ? tagBase[slot] : value;
        if (base == null) {
            List<Item> items = IngredientView.items(value);
            base = items.isEmpty() ? null : AxonRegistryHelper.itemId(items.get(0)).toString();
        }
        if (base == null) {
            return;
        }
        List<TagKey<Item>> tags = AxonRegistryHelper.item(base)
            .map(item -> AxonRegistryHelper.tagsOf(new ItemStack(item)))
            .orElse(List.of());
        if (tags.isEmpty()) {
            setStatus(false, IngredientView.displayName(base) + " has no item tags");
            return;
        }
        int current = -1;
        if (CustomRecipeEntry.isTag(value)) {
            Identifier tagId = CustomRecipeEntry.tagId(value);
            for (int i = 0; i < tags.size(); i++) {
                if (tags.get(i).location().equals(tagId)) {
                    current = i;
                }
            }
        }
        tagBase[slot] = base;
        entry.setIngredient(slot, current + 1 < tags.size() ? CustomRecipeEntry.TAG_PREFIX + tags.get(current + 1).location() : base);
    }

    @Override
    public void changeCount(int delta) {
        entry.setCount(entry.getCount() + delta);
        rebuildWidgets();
    }

     

    private static CustomRecipeEntry newBlankEntry() {
        return new CustomRecipeEntry(NEW_RECIPE_ID, RecipeKind.SHAPED);
    }

    private void loadEntry(CustomRecipeEntry newEntry, @Nullable Identifier id) {
        entry = newEntry;
        selectedId = id;
        idTouched = id != null;
        baselineJson = newEntry.toJson().toString();
        java.util.Arrays.fill(tagBase, null);
        readOnly = null;
        readOnlyIngredients = List.of();
        readOnlyIngredientNames = List.of();
        jsonText = null;
        jsonError = null;
        formFirstRow = 0;
        preview = null;
        previewKey = null;
        jsonMode = newEntry.getKind().isModded() && RecipeSchemas.get(newEntry.rawType()) == null;
    }

     
    @Nullable
    private RecipeSchema schema() {
        return readOnly == null && entry.getKind().isModded() ? RecipeSchemas.get(entry.rawType()) : null;
    }

    private boolean useForm() {
        return schema() != null && !jsonMode;
    }

     
    private boolean useVisual() {
        return useForm() && visualMode && RecipePreviews.provider() != null;
    }

    private boolean isDirty() {
        return !entry.toJson().toString().equals(baselineJson);
    }

    private HolderLookup.Provider registries() {
        return minecraft != null && minecraft.level != null ? minecraft.level.registryAccess() : net.minecraft.core.RegistryAccess.EMPTY;
    }

     
    private void rebuildEntries() {
        Map<Identifier, BrowserEntry> rows = new LinkedHashMap<>();
        Map<Identifier, CustomRecipeEntry> custom = AxonRecipesClient.customEntries();
        Set<Identifier> disabled = AxonRecipesClient.disabledIds();
        HolderLookup.Provider registries = registries();

        if (minecraft != null) {
            for (RecipeHolder<?> holder : RecipeImporter.clientRecipes(minecraft.level)) {
                try {
                    RecipeKind kind = RecipeImporter.kindOf(holder.value());
                    String typeId = RecipeImporter.typeId(holder.value());
                    ItemStack icon = RecipeImporter.safeResult(holder.value(), registries);
                    Identifier id = holder.id().identifier();
                    String name = icon.isEmpty() ? id.toString() : icon.getHoverName().getString();
                    if (icon.isEmpty()) {
                        icon = new ItemStack(Items.KNOWLEDGE_BOOK);
                    }
                    rows.put(id, new BrowserEntry(id, kind, icon, name, custom.containsKey(id),
                        disabled.contains(id), holder, typeId, kind == null && RecipeImporter.isSpecial(holder.value())));
                    knownTypes.put(id, new KnownType(kind, typeId));
                } catch (RuntimeException e) {
                    it.axonos.recipes.AxonRecipesCommon.LOGGER.warn("Recipe browser skipped {}: {}", holder.id(), e.toString());
                }
            }
        }
         
        for (CustomRecipeEntry customEntry : custom.values()) {
            Identifier id = customEntry.parsedId();
            if (id != null && !rows.containsKey(id)) {
                ItemStack icon = IngredientView.displayStack(customEntry.getResult());
                rows.put(id, new BrowserEntry(id, customEntry.getKind(), icon.isEmpty() ? new ItemStack(Items.BARRIER) : icon,
                    icon.isEmpty() ? id.toString() : icon.getHoverName().getString(), true, disabled.contains(id), null,
                    customEntry.getKind().isModded() ? customEntry.rawType() : customEntry.getKind().vanillaType(), false));
            }
        }
        for (Identifier id : disabled) {
            if (!rows.containsKey(id)) {
                KnownType known = knownTypes.get(id);
                rows.put(id, new BrowserEntry(id, known != null ? known.kind() : null, new ItemStack(Items.BARRIER), id.toString(),
                    false, true, null, known != null ? known.typeId() : "", false));
            }
        }
        List<BrowserEntry> sorted = new ArrayList<>(rows.values());
        sorted.sort(Comparator.comparing((BrowserEntry e) -> !e.custom()).thenComparing(e -> e.id().toString()));
        allEntries = sorted;
    }

    private boolean matchesType(BrowserEntry e, int filter) {
        return switch (filter) {
            case TYPE_CRAFTING -> e.isCrafting();
            case TYPE_COOKING -> e.isCooking();
            case TYPE_OTHER -> e.isModdedType();
            case TYPE_CUSTOM -> e.custom();
            case TYPE_DISABLED -> e.disabled();
            default -> true;
        };
    }

    private boolean matchesSource(BrowserEntry e) {
        return switch (sourceFilter) {
            case SOURCE_MODDED -> !e.isVanillaNamespace();
            case SOURCE_VANILLA -> e.isVanillaNamespace();
            default -> true;
        };
    }

    private List<BrowserEntry> filteredEntries() {
        List<BrowserEntry> result = new ArrayList<>();
        for (BrowserEntry e : allEntries) {
            if (matchesType(e, typeFilter) && matchesSource(e) && e.matches(browserQuery)) {
                result.add(e);
            }
        }
        return result;
    }

    private int countType(int filter) {
        int count = 0;
        for (BrowserEntry e : allEntries) {
            if (matchesType(e, filter)) {
                count++;
            }
        }
        return count;
    }

    @Nullable
    private BrowserEntry findEntry(@Nullable Identifier id) {
        if (id == null) {
            return null;
        }
        for (BrowserEntry e : allEntries) {
            if (e.id().equals(id)) {
                return e;
            }
        }
        return null;
    }

    private void selectEntry(BrowserEntry e) {
        CustomRecipeEntry custom = AxonRecipesClient.customEntries().get(e.id());
        if (custom == null && e.isModdedType()) {
             
            selectReadOnly(e);
            if (!e.special() && e.holder() != null) {
                pendingExport = e.id();
                pending = RecipeActionPayload.Action.EXPORT;
                setStatus(true, "Loading recipe...");
                AxonRecipesClient.send(RecipeActionPayload.of(RecipeActionPayload.Action.EXPORT, e.id().toString()));
            }
            return;
        }
        CustomRecipeEntry loaded = custom != null ? custom.copy()
            : e.holder() != null ? RecipeImporter.fromHolder(e.holder(), registries()) : null;
        if (loaded == null) {
             
            loaded = new CustomRecipeEntry(e.id().toString(), RecipeKind.SHAPED);
        }
        loadEntry(loaded, e.id());
        statusMessage = "";
        if (useTabs()) {
            compactTab = TAB_EDITOR;
        }
        rebuildWidgets();
    }

     
    private void selectReadOnly(BrowserEntry e) {
         
        loadEntry(new CustomRecipeEntry(e.id().toString(), RecipeKind.SHAPED), e.id());
        readOnly = e;
        viewerScroll = 0;
        if (e.holder() != null) {
            readOnlyIngredients = RecipeImporter.safeIngredients(e.holder().value());
            List<String> names = new ArrayList<>();
            for (Ingredient ingredient : readOnlyIngredients) {
                String value = RecipeImporter.ingredientString(ingredient);
                if (!value.isEmpty()) {
                    names.add(value);
                }
            }
            readOnlyIngredientNames = names;
        }
        statusMessage = "";
        if (useTabs()) {
            compactTab = TAB_EDITOR;
        }
        rebuildWidgets();
    }

     
    @Override
    public void onRecipeJson(String recipeId, String json, String error) {
        if (pendingExport == null || !pendingExport.toString().equals(recipeId)) {
            return;
        }
        Identifier id = pendingExport;
        pendingExport = null;
        pending = null;
        if (!error.isEmpty() || json.isEmpty()) {
            setStatus(false, error.isEmpty() ? "Recipe not available" : error);
            return;
        }
        try {
            JsonElement parsed = JsonParser.parseString(json);
            if (!parsed.isJsonObject()) {
                throw new IllegalStateException("not a JSON object");
            }
            loadEntry(CustomRecipeEntry.modded(recipeId, parsed.getAsJsonObject()), id);
            statusMessage = "";
        } catch (RuntimeException e) {
            setStatus(false, "Bad recipe JSON from server: " + e.getMessage());
        }
        rebuildWidgets();
    }

     
    private String targetId() {
        return selectedId != null ? selectedId.toString() : entry.getId();
    }

    private boolean targetIsCustom() {
        Identifier id = AxonRegistryHelper.parseId(targetId());
        return id != null && AxonRecipesClient.customEntries().containsKey(id);
    }

    private boolean targetIsDisabled() {
        Identifier id = AxonRegistryHelper.parseId(targetId());
        return id != null && AxonRecipesClient.disabledIds().contains(id);
    }

    private void setStatus(boolean ok, String message) {
        statusOk = ok;
        statusMessage = message;
    }

     

    private void send(RecipeActionPayload payload) {
        pending = payload.action();
        setStatus(true, "Working...");
        AxonRecipesClient.send(payload);
    }

    private void save() {
        if (readOnly != null) {
            return;
        }
        List<String> errors = validateCurrent();
        if (!errors.isEmpty()) {
            setStatus(false, "Cannot save: " + errors.get(0));
            return;
        }
        String json = entry.toJson().toString();
        if (json.length() > RecipeActionPayload.MAX_DATA_LENGTH) {
            setStatus(false, "Recipe too large");
            return;
        }
        send(new RecipeActionPayload(RecipeActionPayload.Action.SAVE, entry.getId(), json));
    }

     
    private List<String> validateCurrent() {
        List<String> errors = new ArrayList<>(IngredientView.validate(entry));
        if (!entry.getKind().isModded()) {
            return errors;
        }
        if (jsonError != null) {
            errors.add("JSON: " + jsonError);
        }
        if (!AxonRegistryHelper.hasRecipeSerializer(entry.rawType()) && !entry.rawType().isEmpty()) {
            errors.add("Unknown recipe type " + entry.rawType() + " (mod not installed?)");
        }
        RecipeSchema schema = schema();
        if (schema != null) {
            for (SlotSpec spec : schema.slots()) {
                SlotModel model = new SlotModel(entry.getRaw(), spec);
                boolean empty = spec.isList() ? model.size() == 0 : model.get(0).isEmpty();
                if (spec.required() && empty) {
                    errors.add("Missing " + spec.label().toLowerCase(Locale.ROOT));
                }
                for (int i = 0; i < model.size(); i++) {
                    String value = model.get(i);
                    if (!SlotView.isResolvable(value)) {
                        errors.add("Unknown " + (SlotView.isFluid(value) ? "fluid " : "") + value);
                    }
                }
            }
        }
        return errors;
    }

     
    private String currentTypeId() {
        if (readOnly != null) {
            return readOnly.typeId();
        }
        return entry.getKind().isModded() ? entry.rawType() : entry.getKind().vanillaType();
    }

     
    @Override
    protected String historyModule() {
        return "recipes";
    }

    @Override
    public void onHistoryChanged() {
        RecipePreviews.invalidate();
        previewKey = null;
        rebuildEntries();
        itemCache = null;
        tagCache = null;
        if (selectedId != null && !isDirty()) {
            BrowserEntry current = findEntry(selectedId);
            if (current != null) {
                selectEntry(current);
                return;
            }
            loadEntry(newBlankEntry(), null);
        }
        rebuildWidgets();
    }


    @Override
    public void onServerSync(boolean success, String message) {
         
        RecipePreviews.invalidate();
        previewKey = null;
        RecipeActionPayload.Action action = pending;
        pending = null;
        if (!message.isEmpty()) {
            setStatus(success, message);
        } else if ("Working...".equals(statusMessage)) {
            statusMessage = "";
        }
        rebuildEntries();
        itemCache = null;
        tagCache = null;
        if (success && action != null) {
            if (action == RecipeActionPayload.Action.SAVE) {
                Identifier id = entry.parsedId();
                selectedId = id;
                idTouched = true;
                baselineJson = entry.toJson().toString();
            } else if (action != RecipeActionPayload.Action.RELOAD && action != RecipeActionPayload.Action.SYNC) {
                 
                BrowserEntry current = findEntry(selectedId);
                if (current != null) {
                    String keep = statusMessage;
                    boolean keepOk = statusOk;
                    selectEntry(current);
                    setStatus(keepOk, keep);
                    return;
                }
            }
        }
        rebuildWidgets();
    }

     

    @Override
    protected void initContent() {
        labels.clear();
        browserRect = null;
        editorRect = null;
        previewRect = null;
        readOnlySlots.clear();
        pickerRect = null;
        browserList = null;
        grid = null;
        picker = null;
        settingsRect = null;
        if (allEntries.isEmpty()) {
            rebuildEntries();
        }

        initHeaderFilters();

        Rect area = new Rect(contentX() + PAD, contentY() + PAD, contentWidth() - 2 * PAD, contentHeight() - 2 * PAD);
        if (pickerSlot >= 0) {
            pickerRect = area;
            initPicker(area);
        } else if (useTabs()) {
            AxonTabBar modes = new AxonTabBar(area.x(), area.y(), area.w(), accentColor)
                .addTab(new AxonTabBar.Tab(Component.literal("Browser")))
                .addTab(new AxonTabBar.Tab(Component.literal("Editor")));
            modes.setSelected(compactTab);
            modes.onSelect(index -> {
                compactTab = index;
                rebuildWidgets();
            });
            addRenderableWidget(modes);
            int top = AxonTheme.CONTROL_HEIGHT + PAD;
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

    private void initHeaderFilters() {
        int left = headerCenterLeft();
        int available = headerCenterRight() - left;
        if (available < 120) {
            return;
        }
        AxonTabBar types = new AxonTabBar(left, headerControlY(), available, accentColor)
            .addTab(new AxonTabBar.Tab(Component.literal("All"), countType(TYPE_ALL)))
            .addTab(new AxonTabBar.Tab(Component.literal("Crafting"), countType(TYPE_CRAFTING)))
            .addTab(new AxonTabBar.Tab(Component.literal("Cooking"), countType(TYPE_COOKING)))
            .addTab(new AxonTabBar.Tab(Component.literal("Other"), countType(TYPE_OTHER)))
            .addTab(new AxonTabBar.Tab(Component.literal("Custom"), countType(TYPE_CUSTOM)))
            .addTab(new AxonTabBar.Tab(Component.literal("Disabled"), countType(TYPE_DISABLED), AxonTheme.STATUS_CONFLICT));
        types.setSelected(typeFilter);
        types.onSelect(index -> {
            typeFilter = index;
            refreshBrowserList();
        });
        addRenderableWidget(types);
    }

    private void initBrowser(Rect r) {
        browserRect = r;
        int innerX = r.x() + PAD;
        int innerW = r.w() - 2 * PAD;

        AxonButton newButton = AxonButton.secondary(Component.literal(useTabs() || innerW < 160 ? "+" : "+ New"), b -> {
            loadEntry(newBlankEntry(), null);
            statusMessage = "";
            if (useTabs()) {
                compactTab = TAB_EDITOR;
            }
            rebuildWidgets();
        });
        addRenderableWidget(newButton);

        int y;
        int searchW;
         
        int sourcesW = Math.min(170, innerW / 2);
        boolean sourcesInline = useTabs() && r.h() < 160 && innerW - newButton.getWidth() - sourcesW - 2 * PAD >= 100;
        if (useTabs()) {
             
            y = r.y() + PAD;
            searchW = innerW - newButton.getWidth() - PAD - (sourcesInline ? sourcesW + PAD : 0);
            newButton.at(r.right() - PAD - newButton.getWidth(), y);
        } else {
            newButton.at(r.right() - PAD - newButton.getWidth(), r.y() + PAD);
            y = r.y() + PAD + TITLE_ROW + PAD;
            searchW = innerW;
        }
        AxonSearchBox search = new AxonSearchBox(font, innerX, y, searchW, Component.literal("Search filter..."));
        search.setValue(browserQuery);
        search.onQueryChanged(query -> {
            browserQuery = query;
            refreshBrowserList();
        });
        addRenderableWidget(search);

        int sourcesX = innerX;
        if (sourcesInline) {
            sourcesX = innerX + searchW + PAD;
        } else {
            y += AxonTheme.CONTROL_HEIGHT + PAD;
            sourcesW = innerW;
        }
        AxonTabBar sources = new AxonTabBar(sourcesX, y, sourcesW, accentColor)
            .addTab(new AxonTabBar.Tab(Component.literal("All")))
            .addTab(new AxonTabBar.Tab(Component.literal("Modded")))
            .addTab(new AxonTabBar.Tab(Component.literal("Vanilla")));
        sources.setSelected(sourceFilter);
        sources.onSelect(index -> {
            sourceFilter = index;
            refreshBrowserList();
        });
        addRenderableWidget(sources);

        y += AxonTheme.CONTROL_HEIGHT + PAD;
        int listH = r.bottom() - PAD - y;
        if (listH < ROW_HEIGHT) {
            return;
        }
        AxonScrollList<BrowserEntry> list = new AxonScrollList<>(innerX, y, innerW, listH, ROW_HEIGHT, accentColor, this::renderBrowserRow);
        list.setItems(filteredEntries());
        list.setSelected(findEntry(selectedId));
        list.setScroll(browserScroll);
        list.onSelect(this::selectEntry);
        browserList = addRenderableWidget(list);
    }

    private void refreshBrowserList() {
        if (browserList != null) {
            browserList.setItems(filteredEntries());
        }
    }

    private void initEditor(Rect r) {
        editorRect = r;
        if (readOnly != null) {
             
            return;
        }
        if (entry.getKind().isModded()) {
            initModdedEditor(r);
            return;
        }
        int innerX = r.x() + PAD;
        int innerW = r.w() - 2 * PAD;
        int y = r.y() + PAD + titleRow();
         
         
        int tabsNeeded = AxonTabBar.GAP * 4;
        for (String label : new String[]{"Crafting", "Furnace", "Blasting", "Smoking", "Other..."}) {
            tabsNeeded += font.width(label) + 2 * AxonTabBar.PADDING_X;
        }
        boolean oneRow = r.h() < 300 && innerW >= 360 && innerW * 55 / 100 >= tabsNeeded;
        int kindsW = oneRow ? innerW * 55 / 100 : innerW;

         
        AxonTabBar kinds = new AxonTabBar(innerX, y, kindsW, accentColor)
            .addTab(new AxonTabBar.Tab(Component.literal("Crafting")))
            .addTab(new AxonTabBar.Tab(Component.literal("Furnace")))
            .addTab(new AxonTabBar.Tab(Component.literal("Blasting")))
            .addTab(new AxonTabBar.Tab(Component.literal("Smoking")))
            .addTab(new AxonTabBar.Tab(Component.literal("Other...")));
        kinds.setSelected(kindTabIndex(entry.getKind()));
        kinds.onSelect(index -> {
            if (index >= KIND_TABS.length) {
                 
                pickerSlot = PICK_RECIPE_TYPE;
                pickerMode = PICK_TYPES;
                pickerQuery = "";
                rebuildWidgets();
                return;
            }
            RecipeKind kind = KIND_TABS[index];
            if (kind == RecipeKind.SHAPED && entry.getKind() == RecipeKind.SHAPELESS) {
                return;
            }
            entry.setKind(kind);
            rebuildWidgets();
        });
        addRenderableWidget(kinds);

         
        int idX = oneRow ? innerX + kindsW + PAD : innerX;
        int idW = oneRow ? innerW - kindsW - PAD : innerW;
        if (!oneRow) {
            y += AxonTheme.CONTROL_HEIGHT + PAD;
        }
        int idLabelW = font.width("ID") + PAD;
        labels.add(new Label("ID", idX, y + (AxonTheme.CONTROL_HEIGHT - AxonTheme.FONT_HEIGHT) / 2));
        AxonSearchBox idField = textField(idX + idLabelW, y, idW - idLabelW, "namespace:path", entry.getId(), 128);
        idField.onQueryChanged(value -> {
            entry.setId(value);
            idTouched = true;
        });

         
         
        y += AxonTheme.CONTROL_HEIGHT + PAD;
        int available = r.bottom() - PAD - y;
        settingsTitled = true;
        settingsTitled = available >= settingsHeight(2);
        int belowH = settingsHeight(2);
        for (int slot = 32; slot >= 20; slot -= 2) {
            int gridW = RecipeGridWidget.preferredWidth(slot);
            if (gridW <= innerW && RecipeGridWidget.preferredHeight(slot) + PAD + belowH <= available) {
                grid = addRenderableWidget(new RecipeGridWidget(innerX + (innerW - gridW) / 2, y, slot, this));
                initSettings(innerX, y + RecipeGridWidget.preferredHeight(slot) + PAD, innerW, false);
                return;
            }
        }
        for (int slot = 32; slot >= 18; slot -= 2) {
            int gridW = RecipeGridWidget.preferredWidth(slot);
            int sideW = innerW - gridW - 2 * PAD;
            boolean stacked = sideW < 230;
            int blockH = Math.max(RecipeGridWidget.preferredHeight(slot), settingsHeight(stacked ? 3 : 2));
            if (sideW >= 156 && (blockH <= available || slot == 18)) {
                grid = addRenderableWidget(new RecipeGridWidget(innerX, y, slot, this));
                initSettings(innerX + gridW + 2 * PAD, y, sideW, stacked);
                return;
            }
        }
        int slot = 18;
        grid = addRenderableWidget(new RecipeGridWidget(innerX + Math.max(0, (innerW - RecipeGridWidget.preferredWidth(slot)) / 2), y, slot, this));
        initSettings(innerX, y + RecipeGridWidget.preferredHeight(slot) + PAD, innerW, innerW < 230);
    }

     
    private record FormRow(int height, java.util.function.IntConsumer place) {
    }

     
    private void initModdedEditor(Rect r) {
        int innerX = r.x() + PAD;
        int innerW = r.w() - 2 * PAD;
        int y = r.y() + PAD + titleRow();
        RecipeSchema schema = schema();

        PreviewProvider viewer = RecipePreviews.provider();
        int tabCount = viewer != null ? 3 : 2;
        int tabsW = schema != null ? Math.min(56 * tabCount, innerW * tabCount / 6) : 0;
        previewRect = null;
        if (schema != null) {
            AxonTabBar modes = new AxonTabBar(innerX, y, tabsW, accentColor);
            if (viewer != null) {
                modes.addTab(new AxonTabBar.Tab(Component.literal(viewer.name())));
            }
            modes.addTab(new AxonTabBar.Tab(Component.literal("Form")))
                .addTab(new AxonTabBar.Tab(Component.literal("JSON")));
            int offset = viewer != null ? 1 : 0;
            modes.setSelected(jsonMode ? 1 + offset : viewer != null && visualMode ? 0 : offset);
            modes.onSelect(tab -> {
                int index = tab - offset;
                if (index <= 0 && jsonError != null) {
                    setStatus(false, "Fix the JSON before switching to the form: " + jsonError);
                    rebuildWidgets();
                    return;
                }
                visualMode = index < 0;
                jsonMode = index == 1;
                jsonText = null;
                formFirstRow = 0;
                rebuildWidgets();
            });
            addRenderableWidget(modes);
        }
        int idX = innerX + (tabsW > 0 ? tabsW + PAD : 0);
        int idW = innerX + innerW - idX;
        int idLabelW = font.width("ID") + PAD;
        labels.add(new Label("ID", idX, y + (AxonTheme.CONTROL_HEIGHT - AxonTheme.FONT_HEIGHT) / 2));
        AxonSearchBox idField = textField(idX + idLabelW, y, idW - idLabelW, "namespace:path", entry.getId(), 128);
        idField.onQueryChanged(value -> {
            entry.setId(value);
            idTouched = true;
        });
        y += AxonTheme.CONTROL_HEIGHT + PAD;
        int bottom = r.bottom() - PAD;

        if (schema == null || jsonMode) {
            MultiLineEditBox area = AxonTextArea.create(font, innerX, y, innerW - 8, Math.max(AxonTheme.CONTROL_HEIGHT, bottom - y),
                Component.literal("Recipe JSON"));
            area.setCharacterLimit(RecipeActionPayload.MAX_DATA_LENGTH);
            area.setValue(jsonText != null ? jsonText : AxonConfigManager.GSON.toJson(entry.getRaw()));
            area.setValueListener(this::onJsonEdited);
            addRenderableWidget(area);
            return;
        }

        List<FormRow> rows = new ArrayList<>();
        int labelW = 0;
        for (SlotSpec spec : schema.slots()) {
            labelW = Math.max(labelW, font.width(spec.label()) + PAD);
        }
        int slotLabelW = Math.min(labelW, innerW / 3);
        boolean visual = useVisual();
        for (SlotSpec spec : visual ? List.<SlotSpec>of() : schema.slots()) {
            SlotModel model = new SlotModel(entry.getRaw(), spec);
            int slotsW = innerW - slotLabelW;
            rows.add(new FormRow(SchemaSlotsWidget.heightFor(slotsW, model), ry -> {
                labels.add(new Label(AxonDrawHelper.ellipsize(font, spec.label(), slotLabelW - PAD), innerX,
                    ry + (SchemaSlotsWidget.SLOT - AxonTheme.FONT_HEIGHT) / 2));
                addRenderableWidget(new SchemaSlotsWidget(innerX + slotLabelW, ry, slotsW, model, this));
            }));
        }
        boolean twoColumns = innerW >= 260;
        List<ParamSpec> params = schema.params();
        for (int i = 0; i < params.size(); i++) {
            ParamSpec first = params.get(i);
            if (first.type() == ParamSpec.Type.CHEMICAL || !twoColumns || i + 1 >= params.size()
                || params.get(i + 1).type() == ParamSpec.Type.CHEMICAL) {
                rows.add(new FormRow(AxonTheme.CONTROL_HEIGHT, ry -> initParam(first, innerX, ry, innerW)));
            } else {
                ParamSpec second = params.get(++i);
                int colW = (innerW - PAD) / 2;
                rows.add(new FormRow(AxonTheme.CONTROL_HEIGHT, ry -> {
                    initParam(first, innerX, ry, colW);
                    initParam(second, innerX + colW + PAD, ry, colW);
                }));
            }
        }
        if (visual) {
             
            int paramsH = 0;
            for (FormRow row : rows) {
                paramsH += row.height() + PAD;
            }
            int previewH = Math.max(56, bottom - y - paramsH);
            previewRect = new Rect(innerX, y, innerW, Math.min(previewH, bottom - y));
            y += previewRect.h() + PAD;
            if (rows.isEmpty()) {
                formFirstRow = 0;
                formHasMore = false;
                return;
            }
        }
        formFirstRow = Math.max(0, Math.min(formFirstRow, rows.size() - 1));
        formHasMore = false;
        int ry = y;
        for (int i = formFirstRow; i < rows.size(); i++) {
            FormRow row = rows.get(i);
            if (ry + row.height() > bottom && i > formFirstRow) {
                formHasMore = true;
                break;
            }
            row.place().accept(ry);
            ry += row.height() + PAD;
        }
    }

    private void onJsonEdited(String text) {
        jsonText = text;
        try {
            JsonElement parsed = JsonParser.parseString(text);
            if (!parsed.isJsonObject()) {
                jsonError = "the recipe must be a JSON object";
                return;
            }
            entry.setRaw(parsed.getAsJsonObject());
            jsonError = null;
        } catch (RuntimeException e) {
            String message = e.getMessage() == null ? "invalid JSON" : e.getMessage();
            jsonError = message.replaceFirst("^.*?: ", "");
        }
    }

     
    private String paramValue(ParamSpec param) {
        JsonElement value = entry.getRaw().get(param.key());
        if (value == null || !value.isJsonPrimitive()) {
            return param.defaultValue();
        }
        if (param.type() == ParamSpec.Type.FLOAT) {
            return trimFloat(value.getAsFloat());
        }
        return value.getAsString();
    }

     
    private void initParam(ParamSpec param, int x, int y, int w) {
        JsonObject raw = entry.getRaw();
        switch (param.type()) {
            case INT -> labeledField(x, y, w, param.label(), paramValue(param), 7, "\\d{0,7}", value -> {
                if (!value.isEmpty()) {
                    raw.addProperty(param.key(), (int) Math.max(param.min(), Math.min(param.max(), Long.parseLong(value))));
                }
            });
            case FLOAT -> labeledField(x, y, w, param.label(), paramValue(param), 9, "\\d{0,6}(\\.\\d{0,3})?", value -> {
                if (!value.isEmpty() && !value.equals(".")) {
                    raw.addProperty(param.key(), (float) Math.max(param.min(), Math.min(param.max(), Double.parseDouble(value))));
                }
            });
            case BOOL -> {
                AxonToggle toggle = new AxonToggle(x, y, w, Component.literal(param.label()), Boolean.parseBoolean(paramValue(param)), accentColor);
                toggle.onChange((t, value) -> raw.addProperty(param.key(), value));
                addRenderableWidget(toggle);
            }
            case ENUM -> {
                String current = paramValue(param);
                AxonButton button = new AxonButton(x, y, w, AxonTheme.CONTROL_HEIGHT,
                    Component.literal(param.label() + ": " + current.toUpperCase(Locale.ROOT)), AxonButton.Variant.SECONDARY,
                    AxonTheme.BORDER_FOCUS, b -> {
                        List<String> values = param.values();
                        String next = values.get((values.indexOf(paramValue(param)) + 1) % values.size());
                        if (next.equals(param.defaultValue())) {
                            raw.remove(param.key());
                        } else {
                            raw.addProperty(param.key(), next);
                        }
                        rebuildWidgets();
                    });
                addRenderableWidget(button);
            }
            case CHEMICAL -> {
                JsonElement element = raw.get(param.key());
                JsonObject chemical = element != null && element.isJsonObject() ? element.getAsJsonObject() : new JsonObject();
                String id = chemical.has("tag") ? "#" + chemical.get("tag").getAsString()
                    : chemical.has("chemical") ? chemical.get("chemical").getAsString() : "";
                String amount = chemical.has("amount") ? chemical.get("amount").getAsString() : "1";
                int amountW = Math.min(110, w / 3);
                labeledField(x, y, w - amountW - PAD, param.label(), id, 128, null, value -> {
                    JsonObject next = new JsonObject();
                    JsonElement oldAmount = currentChemical(param).get("amount");
                    next.addProperty("amount", oldAmount != null ? oldAmount.getAsLong() : 1);
                    next.addProperty(value.startsWith("#") ? "tag" : "chemical", value.startsWith("#") ? value.substring(1) : value);
                    raw.add(param.key(), next);
                });
                labeledField(x + w - amountW, y, amountW, "mB", amount, 9, "\\d{0,9}", value -> {
                    if (!value.isEmpty()) {
                        JsonObject current = currentChemical(param);
                        current.addProperty("amount", Math.max(1, Long.parseLong(value)));
                        raw.add(param.key(), current);
                    }
                });
            }
        }
    }

    private JsonObject currentChemical(ParamSpec param) {
        JsonElement element = entry.getRaw().get(param.key());
        return element != null && element.isJsonObject() ? element.getAsJsonObject() : new JsonObject();
    }

     

    @Override
    public void openSlotPicker(SlotModel model, int index) {
        pickModel = model;
        pickIndex = index;
        pickerSlot = PICK_SCHEMA_SLOT;
        pickerQuery = "";
        if ((pickerMode == PICK_TAGS && !model.spec().allowsTags()) || (pickerMode == PICK_FLUIDS && !model.spec().allowsFluids())
            || pickerMode == PICK_TYPES) {
            pickerMode = PICK_ITEMS;
        }
        rebuildWidgets();
    }

    @Override
    public void slotsChanged() {
        rebuildWidgets();
    }

     
    private int settingsHeight(int rows) {
        return settingsTitleRow() + rows * (AxonTheme.CONTROL_HEIGHT + AxonTheme.GRID) + AxonTheme.GRID;
    }

     
    private int settingsTitleRow() {
        return settingsTitled ? TITLE_ROW : AxonTheme.GRID;
    }

     
    private boolean useTabs() {
        return isCompactMode() || height < MIN_COLUMNS_HEIGHT;
    }

     
    private int titleRow() {
        return useTabs() ? 0 : TITLE_ROW;
    }

    private static int kindTabIndex(RecipeKind kind) {
        return switch (kind) {
            case SMELTING -> 1;
            case BLASTING -> 2;
            case SMOKING -> 3;
            default -> 0;
        };
    }

     
    private void initSettings(int x, int y, int w, boolean stacked) {
         
        settingsRect = new Rect(x, y, w, settingsHeight(stacked ? 3 : 2));
        if (settingsTitled) {
            labels.add(new Label("Recipe settings", x + PAD, y + PAD));
        }
        x += PAD;
        w -= 2 * PAD;
        int rowY = y + settingsTitleRow();
        int colW = stacked ? w : (w - PAD) / 2;
        int col2X = stacked ? x : x + colW + PAD;
        int step = AxonTheme.CONTROL_HEIGHT + AxonTheme.GRID;

        if (entry.getKind().isCrafting()) {
            AxonToggle shapeless = new AxonToggle(x, rowY, colW, Component.literal("Shapeless"),
                entry.getKind() == RecipeKind.SHAPELESS, accentColor);
            shapeless.onChange((toggle, value) -> entry.setKind(value ? RecipeKind.SHAPELESS : RecipeKind.SHAPED));
            addRenderableWidget(shapeless);
            int row2 = stacked ? rowY + step : rowY;
            labeledField(col2X, row2, colW, "Count", String.valueOf(entry.getCount()), 2, "\\d{0,2}", value -> {
                if (!value.isEmpty()) {
                    entry.setCount(Integer.parseInt(value));
                }
            });
            rowY = stacked ? row2 + step : rowY + step;
        } else {
            labeledField(x, rowY, colW, "XP", trimFloat(entry.getExperience()), 6, "\\d{0,3}(\\.\\d{0,2})?", value -> {
                if (!value.isEmpty() && !value.equals(".")) {
                    entry.setExperience(Float.parseFloat(value));
                }
            });
            int row2 = stacked ? rowY + step : rowY;
            labeledField(col2X, row2, colW, "Ticks", String.valueOf(entry.getCookingTime()), 5, "\\d{0,5}", value -> {
                if (!value.isEmpty()) {
                    entry.setCookingTime(Integer.parseInt(value));
                }
            });
            rowY = stacked ? row2 + step : rowY + step;
        }
        labeledField(x, rowY, w, "Group", entry.getGroup(), 64, null, entry::setGroup);
    }

    private static String trimFloat(float value) {
        String text = String.format(Locale.ROOT, "%.2f", value);
        return text.contains(".") ? text.replaceAll("0+$", "").replaceAll("\\.$", "") : text;
    }

    private void labeledField(int x, int y, int w, String label, String value, int maxLength, @Nullable String pattern,
                              java.util.function.Consumer<String> onChange) {
        int labelW = font.width(label + ":") + PAD;
        labels.add(new Label(label + ":", x, y + (AxonTheme.CONTROL_HEIGHT - AxonTheme.FONT_HEIGHT) / 2));
        AxonSearchBox field = textField(x + labelW, y, w - labelW, "", value, maxLength);
        if (pattern != null) {
            field.setFilter(text -> text.matches(pattern));
        }
        field.onQueryChanged(onChange);
    }

    private AxonSearchBox textField(int x, int y, int w, String placeholder, String value, int maxLength) {
        AxonSearchBox field = new AxonSearchBox(font, x, y, Math.max(24, w), Component.literal(placeholder));
        field.setIconVisible(false);
        field.setMaxLength(maxLength);
        field.setValue(value);
        return addRenderableWidget(field);
    }

    private void initPicker(Rect r) {
        int innerX = r.x() + PAD;
        int innerW = r.w() - 2 * PAD;
        int y = r.y() + PAD + TITLE_ROW;
        boolean output = pickerSlot == RecipeGridWidget.OUTPUT;
         
        List<Integer> tabModes = new ArrayList<>();
        if (pickerSlot == PICK_RECIPE_TYPE) {
            tabModes.add(PICK_TYPES);
        } else {
            tabModes.add(PICK_ITEMS);
            tabModes.add(PICK_INVENTORY);
            boolean tags = pickerSlot == PICK_SCHEMA_SLOT ? pickModel != null && pickModel.spec().allowsTags() : !output;
            if (tags) {
                tabModes.add(PICK_TAGS);
            }
            if (pickerSlot == PICK_SCHEMA_SLOT && pickModel != null && pickModel.spec().allowsFluids()) {
                tabModes.add(PICK_FLUIDS);
            }
        }
        if (!tabModes.contains(pickerMode)) {
            pickerMode = tabModes.get(0);
        }

        AxonButton cancel = AxonButton.secondary(Component.literal("Cancel"), b -> closePicker());
        cancel.at(r.right() - PAD - cancel.getWidth(), r.y() + PAD - AxonTheme.GRID);
        addRenderableWidget(cancel);

        int tabsW = tabModes.size() == 1 ? 0 : Math.min(innerW / 2, tabModes.size() * 76);
        String hint = switch (pickerMode) {
            case PICK_TAGS -> "Search tags...";
            case PICK_FLUIDS -> "Search fluids...";
            case PICK_TYPES -> "Search recipe types, @mod...";
            default -> "Search items, @mod...";
        };
        AxonSearchBox search = new AxonSearchBox(font, innerX, y, innerW - tabsW - (tabsW > 0 ? PAD : 0), Component.literal(hint));
        search.setValue(pickerQuery);
        search.onQueryChanged(query -> {
            pickerQuery = query;
            refreshPicker();
        });
        addRenderableWidget(search);
        setInitialFocus(search);

        if (tabsW > 0) {
            AxonTabBar modes = new AxonTabBar(innerX + innerW - tabsW, y, tabsW, accentColor);
            for (int mode : tabModes) {
                modes.addTab(new AxonTabBar.Tab(Component.literal(switch (mode) {
                    case PICK_INVENTORY -> "Inventory";
                    case PICK_TAGS -> "Tags";
                    case PICK_FLUIDS -> "Fluids";
                    default -> "Items";
                })));
            }
            modes.setSelected(tabModes.indexOf(pickerMode));
            modes.onSelect(index -> {
                pickerMode = tabModes.get(index);
                rebuildWidgets();
            });
            addRenderableWidget(modes);
        }

        y += AxonTheme.CONTROL_HEIGHT + PAD;
        picker = addRenderableWidget(new ItemPickerWidget(innerX, y, innerW, r.bottom() - PAD - y, accentColor, this::onPicked));
        refreshPicker();
    }

    private void closePicker() {
        pickerSlot = -1;
        pickModel = null;
        rebuildWidgets();
    }

    private void onPicked(String value) {
        if (pickerSlot == PICK_SCHEMA_SLOT) {
            if (pickModel != null) {
                pickModel.set(pickIndex, value);
            }
        } else if (pickerSlot == PICK_RECIPE_TYPE) {
            RecipeSchema schema = RecipeSchemas.get(value);
            JsonObject json = schema != null ? schema.newRecipeJson() : new JsonObject();
            if (schema == null) {
                json.addProperty("type", "modid:recipe_type");
            }
            loadEntry(CustomRecipeEntry.modded(NEW_RECIPE_ID, json), null);
            statusMessage = "";
        } else if (pickerSlot == RecipeGridWidget.OUTPUT) {
            entry.setResult(value);
            Identifier item = AxonRegistryHelper.parseId(value);
            if (!idTouched && selectedId == null && item != null) {
                entry.setId("axonos:" + item.getPath());
            }
        } else if (pickerSlot >= 0) {
            entry.setIngredient(pickerSlot, value);
            tagBase[pickerSlot] = CustomRecipeEntry.isTag(value) ? null : value;
        }
        closePicker();
    }

    private void refreshPicker() {
        if (picker == null) {
            return;
        }
        String query = pickerQuery.trim().toLowerCase(Locale.ROOT);
        List<ItemPickerWidget.Entry> source = switch (pickerMode) {
            case PICK_TAGS -> tagEntries();
            case PICK_INVENTORY -> inventoryEntries();
            case PICK_FLUIDS -> fluidEntries();
            case PICK_TYPES -> typeEntries();
            default -> itemEntries();
        };
        List<ItemPickerWidget.Entry> filtered = new ArrayList<>();
        for (ItemPickerWidget.Entry e : source) {
            if (matchesPickerQuery(e, query)) {
                filtered.add(e);
            }
        }
        picker.setEntries(filtered, pickerMode == PICK_TAGS || pickerMode == PICK_TYPES);
    }

    private static boolean matchesPickerQuery(ItemPickerWidget.Entry e, String query) {
        if (query.isEmpty()) {
            return true;
        }
        if (query.startsWith("@")) {
            String value = e.value().startsWith("#") ? e.value().substring(1) : e.value();
            return value.startsWith(query.substring(1));
        }
        String plain = query.startsWith("#") ? query.substring(1) : query;
        return e.label().toLowerCase(Locale.ROOT).contains(plain) || e.value().contains(plain);
    }

    private List<ItemPickerWidget.Entry> itemEntries() {
        if (itemCache == null) {
            List<ItemPickerWidget.Entry> list = new ArrayList<>();
            AxonRegistryHelper.allItems().forEach(item -> list.add(itemEntry(item)));
            itemCache = list;
        }
        return itemCache;
    }

    private static ItemPickerWidget.Entry itemEntry(Item item) {
        ItemStack stack = new ItemStack(item);
        String id = AxonRegistryHelper.itemId(item).toString();
        return new ItemPickerWidget.Entry(id, stack, stack.getHoverName().getString(), id);
    }

     
    private static List<ItemPickerWidget.Entry> fluidEntries() {
        List<ItemPickerWidget.Entry> list = new ArrayList<>();
        for (net.minecraft.world.level.material.Fluid fluid : AxonRegistryHelper.sourceFluids()) {
            String id = AxonRegistryHelper.fluidId(fluid).toString();
            ItemStack icon = AxonRegistryHelper.fluidIcon(fluid);
            list.add(new ItemPickerWidget.Entry(SlotModel.FLUID_PREFIX + id, icon.isEmpty() ? new ItemStack(Items.BUCKET) : icon,
                id, "fluid"));
        }
        return list;
    }

     
    private static List<ItemPickerWidget.Entry> typeEntries() {
        List<ItemPickerWidget.Entry> list = new ArrayList<>();
        for (RecipeSchema schema : RecipeSchemas.all()) {
            if (AxonRegistryHelper.hasRecipeSerializer(schema.typeId())) {
                ItemStack icon = AxonRegistryHelper.item(schema.icon()).map(ItemStack::new).orElse(new ItemStack(Items.PAPER));
                list.add(new ItemPickerWidget.Entry(schema.typeId(), icon, schema.label(), schema.typeId()));
            }
        }
        list.add(new ItemPickerWidget.Entry(RAW_JSON_TYPE, new ItemStack(Items.WRITABLE_BOOK), "Other type (raw JSON)", "any mod"));
        return list;
    }

    private List<ItemPickerWidget.Entry> inventoryEntries() {
        Set<Item> items = new LinkedHashSet<>();
        if (minecraft != null && minecraft.player != null) {
            Inventory inventory = minecraft.player.getInventory();
            for (int i = 0; i < inventory.getContainerSize(); i++) {
                ItemStack stack = inventory.getItem(i);
                if (!stack.isEmpty()) {
                    items.add(stack.getItem());
                }
            }
        }
        return items.stream().map(RecipeEditorScreen::itemEntry).toList();
    }

    private List<ItemPickerWidget.Entry> tagEntries() {
        if (tagCache == null) {
            List<ItemPickerWidget.Entry> list = new ArrayList<>();
            for (TagKey<Item> tag : AxonRegistryHelper.allItemTags()) {
                List<Item> items = AxonRegistryHelper.tagItems(tag);
                if (!items.isEmpty()) {
                    String value = CustomRecipeEntry.TAG_PREFIX + tag.location();
                    list.add(new ItemPickerWidget.Entry(value, new ItemStack(items.get(0)), value, items.size() + " items"));
                }
            }
            tagCache = list;
        }
        return tagCache;
    }

    private void initActionBar() {
        boolean compact = isCompactMode();
        addActionLeft(AxonButton.secondary(Component.literal(compact ? "Reload" : "Hot-reload"),
            b -> send(RecipeActionPayload.of(RecipeActionPayload.Action.RELOAD, ""))));

        boolean editable = readOnly == null;
        boolean modded = editable && entry.getKind().isModded();
        AxonButton reset = addActionRight(AxonButton.secondary(Component.literal(compact || modded ? "Reset" : "Reset grid"), b -> {
            if (entry.getKind().isModded()) {
                 
                CustomRecipeEntry original = CustomRecipeEntry.fromJson(JsonParser.parseString(baselineJson));
                boolean keepJson = jsonMode;
                loadEntry(original, selectedId);
                jsonMode = keepJson;
                rebuildWidgets();
                return;
            }
            entry.clearIngredients();
            java.util.Arrays.fill(tagBase, null);
        }));
        reset.active = editable;

        boolean disabled = targetIsDisabled();
        AxonButton disable = disabled
            ? AxonButton.secondary(Component.literal(compact ? "On" : "Enable"),
                b -> send(RecipeActionPayload.of(RecipeActionPayload.Action.ENABLE, targetId())))
            : AxonButton.danger(Component.literal(compact ? "Off" : "Disable"),
                b -> send(RecipeActionPayload.of(RecipeActionPayload.Action.DISABLE, targetId())));
        disable.active = AxonRegistryHelper.parseId(targetId()) != null && targetId().contains(":");
        addActionRight(disable);

        AxonButton delete = AxonButton.danger(Component.literal(compact ? "Del" : "Delete"),
            b -> send(RecipeActionPayload.of(RecipeActionPayload.Action.DELETE, targetId())));
        delete.active = targetIsCustom();
        addActionRight(delete);

        addActionRight(AxonButton.secondary(Component.literal(compact ? "JSON" : "Export JSON"), b -> exportJson())).active = editable;
        addActionRight(AxonButton.primary(Component.literal(compact ? "Save" : "Save & reload"), accentColor, b -> save())).active = editable;
    }

    private void exportJson() {
        List<String> errors = entry.validate();
        if (!errors.isEmpty()) {
            setStatus(false, "Cannot export: " + errors.get(0));
            return;
        }
        if (minecraft != null) {
            minecraft.keyboardHandler.setClipboard(AxonConfigManager.GSON.toJson(entry.toRecipeJson()));
            setStatus(true, "Datapack JSON of " + entry.getId() + " copied to clipboard");
        }
    }

     

    @Override
    public boolean keyPressed(KeyEvent event) {
        int keyCode = event.key();
        int modifiers = event.modifiers();
        if (keyCode == SDLScancode.SDL_SCANCODE_ESCAPE && pickerSlot >= 0) {
            closePicker();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();
        int button = event.button();
        if (pickerRect == null && previewTarget(mouseX, mouseY) instanceof PreviewHit hit) {
            if (hit.target() == null) {
                setStatus(false, "This slot can't be edited from the " + viewerName() + " view: use FORM or JSON");
                return true;
            }
            SlotModel model = hit.target().model();
            int index = hit.target().index();
            if (button == InputConstants.MOUSE_BUTTON_RIGHT) {
                if (index < model.size()) {
                    model.remove(index);
                    slotsChanged();
                }
                return true;
            }
            if (button == InputConstants.MOUSE_BUTTON_LEFT) {
                openSlotPicker(model, index);
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (pickerRect == null && scrollY != 0 && previewTarget(mouseX, mouseY) instanceof PreviewHit hit && hit.target() != null) {
            SlotModel model = hit.target().model();
            int index = hit.target().index();
            if (index < model.size()) {
                int dir = scrollY > 0 ? 1 : -1;
                if (Minecraft.getInstance().hasControlDown() && model.spec().hasChance()) {
                    model.addChance(index, dir * 0.05F);
                } else if (model.isFluid(index)) {
                    model.addCount(index, dir * (Minecraft.getInstance().hasShiftDown() ? 500 : 50));
                } else {
                    model.addCount(index, dir * (Minecraft.getInstance().hasShiftDown() ? 8 : 1));
                }
            }
            return true;
        }
        if (super.mouseScrolled(mouseX, mouseY, scrollX, scrollY)) {
            return true;
        }
        Rect er = editorRect;
        if (readOnly != null && er != null && AxonDrawHelper.isInside(mouseX, mouseY, er.x(), er.y(), er.w(), er.h())) {
            viewerScroll = Math.max(0, viewerScroll - (int) (scrollY * 20));
            return true;
        }
        if (readOnly == null && er != null && useForm() && AxonDrawHelper.isInside(mouseX, mouseY, er.x(), er.y(), er.w(), er.h())) {
             
            if (scrollY < 0 && formHasMore) {
                formFirstRow++;
                rebuildWidgets();
            } else if (scrollY > 0 && formFirstRow > 0) {
                formFirstRow--;
                rebuildWidgets();
            }
            return true;
        }
        return false;
    }

    @Override
    public void removed() {
        super.removed();
        if (browserList != null) {
            browserScroll = browserList.getScroll();
        }
    }

    @Override
    protected void rebuildWidgets() {
        if (browserList != null) {
            browserScroll = browserList.getScroll();
        }
        super.rebuildWidgets();
    }

     

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        float partialTick = graphics.partialTicks();
        setStatusHint(Component.literal(statusLine()));
        super.extractRenderState(graphics);
        renderTooltips(graphics, mouseX, mouseY);
    }

    private String statusLine() {
        if (!statusMessage.isEmpty()) {
            return (statusOk ? "Status: " : "Error: ") + statusMessage;
        }
        String state = isDirty() ? "Status: unsaved changes" : "Status: unchanged";
        return state + " | " + AxonRecipesClient.customEntries().size() + " custom | "
            + AxonRecipesClient.disabledIds().size() + " disabled";
    }

    @Override
    protected void renderContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        if (pickerRect != null) {
            String pickerTitle = pickerSlot == PICK_RECIPE_TYPE ? "New recipe - select recipe type"
                : pickerSlot == PICK_SCHEMA_SLOT ? "Select " + (pickModel != null ? pickModel.spec().label() : "Item")
                : pickerSlot == RecipeGridWidget.OUTPUT ? "Select output item" : "Select ingredient - slot " + (pickerSlot + 1);
            drawPanelFrame(graphics, pickerRect, pickerTitle, true, mouseX, mouseY);
            return;
        }
        if (browserRect != null) {
            int visible = browserList != null ? browserList.getItems().size() : 0;
            drawPanelFrame(graphics, browserRect, "Recipe browser (" + visible + ")", !useTabs(), mouseX, mouseY);
        }
        if (editorRect != null) {
            String kind = switch (entry.getKind()) {
                case SHAPED -> "Crafting";
                case SHAPELESS -> "Crafting (shapeless)";
                case SMELTING -> "Furnace";
                case BLASTING -> "Blasting";
                case SMOKING -> "Smoking";
                case MODDED -> schema() != null ? schema().label() : entry.rawType().isEmpty() ? "Raw JSON" : entry.rawType();
            };
            if (readOnly != null) {
                renderReadOnly(graphics, editorRect, readOnly, mouseX, mouseY);
            } else {
                drawPanelFrame(graphics, editorRect, kind, !useTabs(), mouseX, mouseY);
                if (previewRect != null && useVisual()) {
                    renderPreview(graphics, previewRect, mouseX, mouseY, partialTick);
                }
                if (useForm() && (formHasMore || formFirstRow > 0)) {
                    String hint = (formFirstRow > 0 ? "\u25B2 " : "") + (formHasMore ? "\u25BC " : "") + "Scroll";
                    AxonDrawHelper.drawText(graphics, font, hint, editorRect.right() - PAD - font.width(hint),
                        editorRect.bottom() - PAD - AxonTheme.FONT_HEIGHT, AxonTheme.TEXT_MUTED);
                }
            }
            if (settingsRect != null) {
                AxonDrawHelper.drawPanel(graphics, settingsRect.x(), settingsRect.y(), settingsRect.w(), settingsRect.h(),
                    AxonTheme.BG_SURFACE, AxonTheme.BORDER_SUBTLE);
            }
        }
        for (Label label : labels) {
            boolean header = label.text().equals("Recipe settings");
            AxonDrawHelper.drawText(graphics, font, label.text(), label.x(), label.y(), header ? AxonTheme.TEXT_SECONDARY : AxonTheme.TEXT_MUTED);
        }
    }

    private void drawPanelFrame(GuiGraphicsExtractor graphics, Rect r, String title, boolean showTitle, int mouseX, int mouseY) {
        AxonDrawHelper.drawPanel(graphics, r.x(), r.y(), r.w(), r.h(), AxonTheme.BG_SURFACE, AxonTheme.BORDER_SUBTLE);
        if (!showTitle) {
            return;
        }
        AxonDrawHelper.drawFittedText(graphics, font, title, r.x() + PAD, r.y() + PAD + (AxonTheme.CONTROL_HEIGHT - AxonTheme.FONT_HEIGHT) / 2,
            r.w() - 2 * PAD - 32, AxonTheme.TEXT_PRIMARY, mouseX, mouseY);
    }

     
    private record PreviewHit(PreviewSlot slot, @Nullable PreviewSlotMapper.Target target) {
    }

    private String viewerName() {
        PreviewProvider viewer = RecipePreviews.provider();
        return viewer != null ? viewer.name() : "viewer";
    }

     
    private boolean previewInteractive() {
        PreviewProvider viewer = RecipePreviews.provider();
        return viewer != null && viewer.supportsLive();
    }

    @Nullable
    private PreviewHit previewTarget(double mouseX, double mouseY) {
        Rect r = previewRect;
        RecipePreview current = preview;
        RecipeSchema schema = schema();
        if (r == null || current == null || schema == null || !useVisual() || !previewInteractive()
            || !AxonDrawHelper.isInside(mouseX, mouseY, r.x(), r.y(), r.w(), r.h())) {
            return null;
        }
        PreviewSlot slot = current.slotAt((mouseX - previewX) / previewScale, (mouseY - previewY) / previewScale);
        return slot == null ? null : new PreviewHit(slot, PreviewSlotMapper.map(current, slot, entry.getRaw(), schema));
    }

     
    private void refreshPreview() {
        String key = entry.getRaw().toString() + "|" + entry.getId();
        long now = net.minecraft.util.Util.getMillis();
        boolean retry = preview == null && previewError != null && previewError.contains("loading") && now - previewBuiltAt >= 1000L;
        if (key.equals(previewKey) && !retry) {
            return;
        }
        previewKey = key;
        previewBuiltAt = now;
        Identifier id = AxonRegistryHelper.parseId(entry.getId());
        if (id == null) {
            id = Identifier.fromNamespaceAndPath(AxonRecipesCommon.MOD_ID, "preview");
        }
         
         
        RecipeHolder<?> live = hasRequiredSlots() ? RecipePreviews.decode(id, entry.getRaw()) : null;
        previewInvalid = live == null;
        RecipePreview created = RecipePreviews.create(id, live);
        previewError = created == null ? (hasRequiredSlots() ? RecipePreviews.lastFailure()
            : "Fill the required inputs and outputs in Form first") : null;
        if (created != null || !previewInvalid) {
             
            preview = created;
        }
    }

     
    private boolean hasRequiredSlots() {
        RecipeSchema schema = schema();
        if (schema == null) {
            return true;
        }
        for (SlotSpec spec : schema.slots()) {
            SlotModel model = new SlotModel(entry.getRaw(), spec);
            if (spec.required() && (spec.isList() ? model.size() == 0 : model.get(0).isEmpty())) {
                return false;
            }
        }
        return true;
    }

    private void renderPreview(GuiGraphicsExtractor graphics, Rect r, int mouseX, int mouseY, float partialTick) {
        refreshPreview();
        AxonDrawHelper.drawPanel(graphics, r.x(), r.y(), r.w(), r.h(), AxonTheme.BG_ELEVATED, AxonTheme.BORDER_SUBTLE);
        boolean live = previewInteractive();
        String hint = !live ? viewerName() + " shows the saved recipe: edit it in Form, then Save to refresh"
            : previewInvalid ? "Incomplete recipe: showing the last valid state"
            : "Click: replace  Right: remove  Wheel: count";
        int hintY = r.bottom() - PAD - AxonTheme.FONT_HEIGHT;
        AxonDrawHelper.drawFittedText(graphics, font, hint, r.x() + PAD, hintY, r.w() - 2 * PAD,
            !live || previewInvalid ? AxonTheme.STATUS_CONFLICT : AxonTheme.TEXT_MUTED, mouseX, mouseY);
        RecipePreview current = preview;
        int areaH = hintY - AxonTheme.GRID - (r.y() + PAD);
        int areaW = r.w() - 2 * PAD;
        if (current == null || current.width() <= 0 || current.height() <= 0) {
            String reason = previewError != null ? previewError : viewerName() + " has no view for this recipe";
            List<FormattedCharSequence> lines = font.split(Component.literal(reason + ". Use Form to edit it."), areaW);
            for (int i = 0; i < Math.min(lines.size(), Math.max(1, areaH / 10)); i++) {
                AxonDrawHelper.drawText(graphics, font, lines.get(i), r.x() + PAD, r.y() + PAD + i * 10, AxonTheme.TEXT_SECONDARY);
            }
            return;
        }
         
        float fit = Math.min((float) areaW / current.width(), (float) areaH / current.height());
        previewScale = fit >= 2F ? 2F : fit >= 1F ? 1F : Math.max(0.25F, fit);
        int drawW = Math.round(current.width() * previewScale);
        int drawH = Math.round(current.height() * previewScale);
        previewX = r.x() + PAD + (areaW - drawW) / 2;
        previewY = r.y() + PAD + Math.max(0, (areaH - drawH) / 2);
        int localX = (int) ((mouseX - previewX) / previewScale);
        int localY = (int) ((mouseY - previewY) / previewScale);
        AxonDrawHelper.enableScissor(graphics, r.x() + 1, r.y() + 1, r.w() - 2, hintY - AxonTheme.GRID / 2 - r.y() - 1);
        graphics.pose().pushMatrix();
        graphics.pose().translate(previewX, previewY);
        graphics.pose().scale(previewScale, previewScale);
        try {
            current.extractRenderState(graphics, localX, localY, partialTick);
        } catch (RuntimeException e) {
             
            preview = null;
            previewError = viewerName() + " failed to draw this recipe: " + e;
            RecipePreviews.fail(previewError, e);
        }
        PreviewHit hit = previewTarget(mouseX, mouseY);
        if (hit != null) {
            PreviewSlot slot = hit.slot();
            graphics.outline(slot.x() - 1, slot.y() - 1, slot.w() + 2, slot.h() + 2,
                hit.target() != null ? accentColor : AxonTheme.STATUS_CONFLICT);
        }
        graphics.pose().popMatrix();
        graphics.disableScissor();
        if (hit != null) {
            List<Component> lines = new ArrayList<>();
            PreviewSlot slot = hit.slot();
            if (!slot.items().isEmpty()) {
                lines.add(slot.items().get((int) (net.minecraft.util.Util.getMillis() / 1000L % slot.items().size())).getHoverName());
            } else if (slot.fluid()) {
                lines.add(Component.literal("Fluid"));
            } else {
                lines.add(Component.literal(slot.output() ? "Empty output" : "Empty input"));
            }
            if (hit.target() != null) {
                SlotModel model = hit.target().model();
                int index = hit.target().index();
                lines.add(Component.literal(model.spec().label() + (index < model.size() ? "" : " (new)")).withColor(AxonTheme.TEXT_SECONDARY));
                if (index < model.size() && !model.get(index).isEmpty()) {
                    lines.add(Component.literal(model.get(index)).withColor(AxonTheme.TEXT_MUTED));
                }
                lines.add(Component.literal("Left: replace  Right: remove  Wheel: count").withColor(AxonTheme.TEXT_MUTED));
            } else {
                lines.add(Component.literal("Not editable here: use FORM or JSON").withColor(AxonTheme.STATUS_CONFLICT));
            }
            AxonDrawHelper.showTooltip(graphics, lines);
        }
    }

    private void renderBrowserRow(GuiGraphicsExtractor graphics, BrowserEntry e, int x, int y, int w, int h, boolean hovered, boolean selected) {
        AxonDrawHelper.drawItem(graphics, e.icon(), x + AxonTheme.GRID, y + (h - 16) / 2);
        int textX = x + AxonTheme.GRID + 16 + PAD;
        int badgeRight = x + w - AxonTheme.GRID;
        int badgeY = y + (h - AxonTheme.BADGE_HEIGHT) / 2;
        if (e.disabled()) {
            badgeRight -= AxonDrawHelper.drawBadge(graphics, font, "Off", badgeRight - AxonDrawHelper.badgeWidth(font, "Off"), badgeY,
                AxonTheme.STATUS_CONFLICT, true) + AxonTheme.GRID;
        }
        if (e.custom()) {
            badgeRight -= AxonDrawHelper.drawBadge(graphics, font, "Custom", badgeRight - AxonDrawHelper.badgeWidth(font, "Custom"), badgeY,
                accentColor, false) + AxonTheme.GRID;
        }
        if (e.isReadOnly()) {
            String label = AxonDrawHelper.badgeWidth(font, "Read-only") <= (badgeRight - textX) / 2 ? "Read-only" : "Ro";
            badgeRight -= AxonDrawHelper.drawBadge(graphics, font, label, badgeRight - AxonDrawHelper.badgeWidth(font, label), badgeY,
                AxonTheme.TEXT_SECONDARY, false) + AxonTheme.GRID;
        }
        else if (e.isModdedType()) {
             
            String label = RecipeSchemas.get(e.typeId()) != null ? "Form" : "JSON";
            badgeRight -= AxonDrawHelper.drawBadge(graphics, font, label, badgeRight - AxonDrawHelper.badgeWidth(font, label), badgeY,
                AxonTheme.TEXT_SECONDARY, false) + AxonTheme.GRID;
        }
        int textW = badgeRight - textX - AxonTheme.GRID;
        String name = AxonDrawHelper.ellipsize(font, e.name(), textW);
        String id = AxonDrawHelper.ellipsize(font, e.id().toString(), textW);
        AxonDrawHelper.drawText(graphics, font, name, textX, y + 5, e.disabled() ? AxonTheme.TEXT_SECONDARY : AxonTheme.TEXT_PRIMARY);
        AxonDrawHelper.drawText(graphics, font, id, textX, y + 16, AxonTheme.TEXT_MUTED);
        if (hovered && (!name.equals(e.name()) || !id.equals(e.id().toString()) || e.isReadOnly())) {
             
            List<Component> lines = new ArrayList<>();
            lines.add(Component.literal(e.name()));
            lines.add(Component.literal(e.id().toString()).withColor(AxonTheme.TEXT_MUTED));
            if (!e.typeId().isEmpty()) {
                lines.add(Component.literal("Type: " + e.typeId()).withColor(AxonTheme.TEXT_SECONDARY));
            }
            if (e.isReadOnly()) {
                lines.add(Component.literal("Read-only: this recipe type can only be disabled").withColor(AxonTheme.TEXT_SECONDARY));
            }
            AxonDrawHelper.showTooltip(graphics, lines);
        }
    }

     
    private void renderReadOnly(GuiGraphicsExtractor graphics, Rect r, BrowserEntry e, int mouseX, int mouseY) {
        drawPanelFrame(graphics, r, "Recipe viewer - read-only", !useTabs(), mouseX, mouseY);
        int x = r.x() + PAD;
        int w = r.w() - 2 * PAD;
        int top = r.y() + PAD + titleRow();
        AxonDrawHelper.enableScissor(graphics, r.x() + 1, top, r.w() - 2, r.bottom() - 1 - top);
        readOnlySlots.clear();
         
        viewerScroll = Math.max(0, Math.min(viewerScroll, viewerContentHeight - (r.bottom() - PAD - top)));
        int y = top - viewerScroll;
        int textW = w - 2 * PAD;

         
        String type = e.typeId().isEmpty() ? "unknown" : e.typeId();
        String serializer = e.holder() != null ? RecipeImporter.serializerId(e.holder().value()) : type;
        List<FormattedCharSequence> note = font.split(Component.literal(e.holder() == null
            ? "This recipe is disabled, so its data is not loaded. Enable restores it."
            : "This recipe type has no 3x3 or furnace layout, so it cannot be edited here. You can disable it."), textW);
        int noteLines = Math.min(3, note.size());
        int typeH = 20 + 2 * 12 + AxonTheme.GRID + noteLines * 10 + AxonTheme.GRID;
        AxonDrawHelper.drawPanel(graphics, x, y, w, typeH);
        AxonDrawHelper.drawText(graphics, font, "Unsupported recipe type", x + PAD, y + PAD, AxonTheme.TEXT_SECONDARY);
        AxonDrawHelper.drawFittedText(graphics, font, "Type: " + type, x + PAD, y + 20, textW, accentColor, mouseX, mouseY);
        AxonDrawHelper.drawFittedText(graphics, font, "Serializer: " + serializer, x + PAD, y + 32, textW, AxonTheme.TEXT_PRIMARY, mouseX, mouseY);
        for (int i = 0; i < noteLines; i++) {
            AxonDrawHelper.drawText(graphics, font, note.get(i), x + PAD, y + 48 + i * 10, AxonTheme.TEXT_MUTED);
        }
        y += typeH + PAD;

        if (e.holder() == null) {
            viewerContentHeight = y + viewerScroll - top;
            AxonDrawHelper.disableScissor(graphics);
            return;
        }

         
        ItemStack result = RecipeImporter.safeResult(e.holder().value(), registries());
        int outH = 20 + 18 + AxonTheme.GRID;
        AxonDrawHelper.drawPanel(graphics, x, y, w, outH);
        AxonDrawHelper.drawText(graphics, font, "Output", x + PAD, y + PAD, AxonTheme.TEXT_SECONDARY);
        if (result.isEmpty()) {
            AxonDrawHelper.drawText(graphics, font, "No fixed output (special or computed recipe)", x + PAD, y + 24, AxonTheme.TEXT_MUTED);
        } else {
            AxonDrawHelper.drawItemWithCount(graphics, font, result, x + PAD, y + 20);
            String label = (result.getCount() > 1 ? result.getCount() + "x " : "") + result.getHoverName().getString();
            AxonDrawHelper.drawFittedText(graphics, font, label, x + PAD + 16 + PAD, y + 24, textW - 16 - PAD, AxonTheme.TEXT_PRIMARY, mouseX, mouseY);
            readOnlySlots.add(new ReadOnlySlot(x + PAD, y + 20, Ingredient.of(result.getItem())));
        }
        y += outH + PAD;

         
        int slot = 18;
        int perRow = Math.max(1, (textW + AxonTheme.GRID) / (slot + AxonTheme.GRID));
        int count = readOnlyIngredients.size();
        int rows = Math.max(1, (count + perRow - 1) / perRow);
        int inH = 20 + rows * (slot + AxonTheme.GRID) + AxonTheme.GRID;
        AxonDrawHelper.drawPanel(graphics, x, y, w, inH);
        AxonDrawHelper.drawText(graphics, font, "Inputs (" + count + ")", x + PAD, y + PAD, AxonTheme.TEXT_SECONDARY);
        if (count == 0) {
            AxonDrawHelper.drawText(graphics, font, "None exposed by this recipe type", x + PAD, y + 22, AxonTheme.TEXT_MUTED);
        }
        for (int i = 0; i < count; i++) {
            int sx = x + PAD + (i % perRow) * (slot + AxonTheme.GRID);
            int sy = y + 20 + (i / perRow) * (slot + AxonTheme.GRID);
            AxonDrawHelper.drawPanel(graphics, sx, sy, slot, slot, AxonTheme.BG_SURFACE, AxonTheme.BORDER_SUBTLE);
            AxonDrawHelper.drawItem(graphics, RecipeImporter.displayStack(readOnlyIngredients.get(i)), sx + 1, sy + 1);
            readOnlySlots.add(new ReadOnlySlot(sx, sy, readOnlyIngredients.get(i)));
        }
        y += inH + PAD;
        viewerContentHeight = y + viewerScroll - top;
        AxonDrawHelper.disableScissor(graphics);
    }


    private void renderTooltips(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        if (picker != null && picker.isMouseOver(mouseX, mouseY)) {
            ItemPickerWidget.Entry e = picker.entryAt(mouseX, mouseY);
            if (e != null) {
                AxonDrawHelper.showTooltip(graphics, List.of(Component.literal(e.label()),
                    Component.literal(e.detail()).withColor(AxonTheme.TEXT_MUTED)));
            }
            return;
        }
        Rect er = editorRect;
        if (readOnly != null && er != null && AxonDrawHelper.isInside(mouseX, mouseY, er.x(), er.y(), er.w(), er.h())) {
            for (ReadOnlySlot slot : readOnlySlots) {
                if (AxonDrawHelper.isInside(mouseX, mouseY, slot.x(), slot.y(), 18, 18)
                    && mouseY >= er.y() + PAD + titleRow() && mouseY < er.bottom() - 1) {
                    ItemStack[] stacks = RecipeImporter.items(slot.ingredient());
                    List<Component> lines = new ArrayList<>();
                    String value = RecipeImporter.ingredientString(slot.ingredient());
                    if (CustomRecipeEntry.isTag(value)) {
                        lines.add(Component.literal(value).withColor(accentColor));
                    }
                    for (int i = 0; i < Math.min(6, stacks.length); i++) {
                        lines.add(stacks[i].getHoverName());
                    }
                    if (stacks.length > 6) {
                        lines.add(Component.literal("+" + (stacks.length - 6) + " more").withColor(AxonTheme.TEXT_MUTED));
                    }
                    AxonDrawHelper.showTooltip(graphics, lines);
                    return;
                }
            }
        }
        if (grid != null && grid.isMouseOver(mouseX, mouseY)) {
            int slot = grid.slotAt(mouseX, mouseY);
            if (slot < 0) {
                return;
            }
            String value = slot == RecipeGridWidget.OUTPUT ? entry.getResult() : entry.getIngredient(slot);
            List<Component> lines = new ArrayList<>();
            if (value.isEmpty()) {
                lines.add(Component.literal(slot == RecipeGridWidget.OUTPUT ? "Output: empty" : "Empty slot"));
            } else if (CustomRecipeEntry.isTag(value)) {
                lines.add(Component.literal(value).withColor(accentColor));
                lines.add(Component.literal(IngredientView.items(value).size() + " items").withColor(AxonTheme.TEXT_MUTED));
            } else {
                lines.add(Component.literal(IngredientView.displayName(value)));
                lines.add(Component.literal(value).withColor(AxonTheme.TEXT_MUTED));
            }
            if (slot == RecipeGridWidget.OUTPUT) {
                lines.add(Component.literal("Left: pick  Right: clear" + (entry.getKind().isCrafting() ? "  Wheel: count" : ""))
                    .withColor(AxonTheme.TEXT_SECONDARY));
            } else {
                lines.add(Component.literal("Left: pick  Right: clear  [#] / Shift: cycle tags").withColor(AxonTheme.TEXT_SECONDARY));
            }
            AxonDrawHelper.showTooltip(graphics, lines);
        }
    }
}
