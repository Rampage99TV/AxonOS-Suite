package it.axonos.stages.client.gui;

import it.axonos.core.client.gui.AxonDrawHelper;
import it.axonos.core.client.gui.AxonTheme;
import it.axonos.core.util.AxonRegistryHelper;
import it.axonos.stages.client.ClientRecipes;
import it.axonos.stages.model.LockType;
import it.axonos.stages.model.Selector;
import it.axonos.stages.model.StageDefinition;
import it.axonos.stages.model.StageIndex;
import it.axonos.stages.model.UnlockCondition;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;


public final class StageIcons {

    public static final int ACCENT = AxonTheme.ACCENT_HUD;
    public static final int LOCK_SIZE = 13;

    private static final int BUTTON_OUTLINE = 0xFF373737;
    private static final int BUTTON_FACE = 0xFF8B8B8B;
    private static final int BUTTON_HOVER = 0xFFA5AFD6;
    private static final int LOCK_CLOSED = 0xFFFFD34D;
    private static final int LOCK_OPEN = 0xFFE0E0E0;
    private static final int LOCK_SHADE = 0xFF2B2B2B;

    private static final Map<ResourceLocation, ItemStack> PROCESSES = new HashMap<>();

    private StageIcons() {
    }

    public static ItemStack of(StageDefinition stage) {
        return AxonRegistryHelper.item(stage.icon).map(ItemStack::new).orElseGet(() -> new ItemStack(Items.BOOK));
    }

    public static ItemStack ofLock(LockType type, String raw) {
        Selector selector = Selector.parse(raw);
        if (selector == null) {
            return new ItemStack(Items.BARRIER);
        }
        if (selector.kind() == Selector.Kind.MOD) {
            return new ItemStack(Items.BOOKSHELF);
        }
        ResourceLocation id = ResourceLocation.parse(selector.value());
        if (selector.kind() == Selector.Kind.TAG) {
            return type == LockType.BLOCKS ? firstBlock(id) : firstItem(id);
        }
        return switch (type) {
            case ITEMS -> itemOrPaper(id);
            case BLOCKS -> blockIcon(BuiltInRegistries.BLOCK.get(id));
            case DIMENSIONS -> dimension(selector.value());
            case RECIPES -> switch (selector.kind()) {
                case OUTPUT -> itemOrPaper(id);
                case TYPE -> process(id);
                default -> recipe(id);
            };
        };
    }

    public static ItemStack ofCondition(@Nullable UnlockCondition.Type type, String target) {
        Selector selector = Selector.parse(target);
        if (type == null || selector == null) {
            return new ItemStack(Items.BARRIER);
        }
        if (selector.kind() == Selector.Kind.MOD) {
            return new ItemStack(Items.BOOKSHELF);
        }
        ResourceLocation id = ResourceLocation.parse(selector.value());
        boolean tag = selector.kind() == Selector.Kind.TAG;
        return switch (type) {
            case ITEM, CRAFT -> tag ? firstItem(id) : itemOrPaper(id);
            case KILL -> tag ? new ItemStack(Items.IRON_SWORD) : entity(id);
            case DIMENSION -> dimension(selector.value());
            case ADVANCEMENT -> advancement(id);
        };
    }

    private static ItemStack process(ResourceLocation type) {
        ItemStack known = PROCESSES.get(type);
        if (known != null) {
            return known;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null) {
            for (RecipeHolder<?> recipe : ClientRecipes.all()) {
                if (type.equals(AxonRegistryHelper.recipeTypeId(recipe.value().getType()))) {
                    ItemStack icon = StageCandidates.processIcon(type, recipe);
                    PROCESSES.put(type, icon);
                    return icon;
                }
            }
        }
        return new ItemStack(Items.PAPER);
    }

    public static ItemStack itemOrPaper(ResourceLocation id) {
        return AxonRegistryHelper.item(id).map(ItemStack::new).orElseGet(() -> new ItemStack(Items.PAPER));
    }

    public static ItemStack blockIcon(Block block) {
        Item item = block.asItem();
        return item == Items.AIR ? new ItemStack(Items.STRUCTURE_VOID) : new ItemStack(item);
    }

    private static ItemStack firstItem(ResourceLocation tag) {
        List<Item> items = AxonRegistryHelper.tagItems(AxonRegistryHelper.itemTag(tag));
        return new ItemStack(items.isEmpty() ? Items.NAME_TAG : items.get(0));
    }

    private static ItemStack firstBlock(ResourceLocation tag) {
        return BuiltInRegistries.BLOCK.getTag(TagKey.create(Registries.BLOCK, tag))
            .flatMap(set -> set.stream().findFirst())
            .map(holder -> blockIcon(holder.value()))
            .orElseGet(() -> new ItemStack(Items.NAME_TAG));
    }

    private static ItemStack recipe(ResourceLocation id) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return new ItemStack(Items.PAPER);
        }
        return ClientRecipes.byId(id)
            .map(recipe -> StageIndex.resultOf(recipe, minecraft.level.registryAccess()))
            .filter(stack -> !stack.isEmpty())
            .orElseGet(() -> new ItemStack(Items.PAPER));
    }

    public static ItemStack entity(ResourceLocation id) {
        SpawnEggItem egg = BuiltInRegistries.ENTITY_TYPE.getOptional(id).map(SpawnEggItem::byId).orElse(null);
        return new ItemStack(egg == null ? Items.IRON_SWORD : egg);
    }

    public static boolean hasEgg(EntityType<?> type) {
        return SpawnEggItem.byId(type) != null;
    }

    public static ItemStack dimension(String id) {
        return new ItemStack(switch (id) {
            case "minecraft:overworld" -> Items.GRASS_BLOCK;
            case "minecraft:the_nether" -> Items.NETHERRACK;
            case "minecraft:the_end" -> Items.END_STONE;
            default -> Items.ENDER_PEARL;
        });
    }

    private static ItemStack advancement(ResourceLocation id) {
        Minecraft minecraft = Minecraft.getInstance();
        AdvancementNode node = minecraft.getConnection() == null ? null : minecraft.getConnection().getAdvancements().getTree().get(id);
        return node == null ? new ItemStack(Items.KNOWLEDGE_BOOK)
            : node.advancement().display().map(display -> display.getIcon().copy()).orElseGet(() -> new ItemStack(Items.KNOWLEDGE_BOOK));
    }

    public static void drawLockButton(GuiGraphics graphics, int x, int y, boolean locked, boolean hovered) {
        AxonDrawHelper.fill(graphics, x, y, LOCK_SIZE, LOCK_SIZE, BUTTON_OUTLINE);
        AxonDrawHelper.fill(graphics, x + 1, y + 1, LOCK_SIZE - 2, LOCK_SIZE - 2, hovered ? BUTTON_HOVER : BUTTON_FACE);
        drawPadlock(graphics, x + 3, y + 2, locked);
    }

    public static void drawPadlock(GuiGraphics graphics, int x, int y, boolean locked) {
        int color = locked ? LOCK_CLOSED : LOCK_OPEN;
        AxonDrawHelper.fill(graphics, x + 2, y, 3, 1, LOCK_SHADE);
        AxonDrawHelper.fill(graphics, x + 1, y + 1, 1, locked ? 3 : 2, LOCK_SHADE);
        AxonDrawHelper.fill(graphics, x + 5, y + 1, 1, 3, LOCK_SHADE);
        AxonDrawHelper.fill(graphics, x, y + 4, 7, 5, LOCK_SHADE);
        AxonDrawHelper.fill(graphics, x + 1, y + 5, 5, 3, color);
        AxonDrawHelper.fill(graphics, x + 3, y + 6, 1, 1, LOCK_SHADE);
    }
}
