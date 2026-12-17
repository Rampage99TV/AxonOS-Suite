package it.axonos.loot.client.gui.widget;

import it.axonos.core.client.gui.AxonDrawHelper;
import it.axonos.core.client.gui.AxonTheme;
import it.axonos.core.util.AxonRegistryHelper;
import it.axonos.loot.sim.LootTableView;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

 
public final class LootGui {

     
    public static final int ACCENT = AxonTheme.ACCENT_LOOT;

    private LootGui() {
    }

     
    public static void drawProbabilityBar(GuiGraphicsExtractor graphics, int x, int y, int width, double fraction, int color) {
        AxonDrawHelper.fillRounded(graphics, x, y, width, 2, AxonTheme.BORDER_SUBTLE);
        int filled = (int) Math.round(width * Math.max(0, Math.min(1, fraction)));
        if (filled > 0) {
            AxonDrawHelper.fillRounded(graphics, x, y, Math.max(2, filled), 2, color);
        }
    }

     
    public static ItemStack iconOf(String id) {
        if (id.startsWith("#")) {
            Identifier tag = AxonRegistryHelper.parseId(id.substring(1));
            if (tag != null) {
                List<Item> items = AxonRegistryHelper.tagItems(AxonRegistryHelper.itemTag(tag));
                if (!items.isEmpty()) {
                    return new ItemStack(items.get(0));
                }
            }
            return new ItemStack(Items.NAME_TAG);
        }
        return AxonRegistryHelper.item(id).map(ItemStack::new).orElse(ItemStack.EMPTY);
    }

    public static ItemStack iconOf(LootTableView.Entry entry) {
        return switch (entry.kind()) {
            case ITEM -> iconOf(entry.id());
            case TAG -> iconOf("#" + entry.id());
            case TABLE -> new ItemStack(Items.CHEST);
            case EMPTY -> ItemStack.EMPTY;
            case CUSTOM -> new ItemStack(Items.STRUCTURE_VOID);
        };
    }

     
    public static String nameOf(String id) {
        if (id.startsWith("#")) {
            return id;
        }
        ItemStack stack = iconOf(id);
        return stack.isEmpty() ? id : stack.getHoverName().getString();
    }

    public static String nameOf(LootTableView.Entry entry) {
        return switch (entry.kind()) {
            case ITEM -> nameOf(entry.id());
            case TAG -> "#" + entry.id();
            case TABLE -> "Loot table " + entry.id();
            case EMPTY -> "Nothing (empty roll)";
            case CUSTOM -> "Custom entry";
        };
    }

     
    public static ItemStack tableIcon(Identifier table) {
        String path = table.getPath();
        String name = path.substring(path.lastIndexOf('/') + 1);
        if (path.startsWith("entities/")) {
            Optional<Item> egg = AxonRegistryHelper.item(Identifier.fromNamespaceAndPath(table.getNamespace(), name + "_spawn_egg"));
            return new ItemStack(egg.orElse(Items.ROTTEN_FLESH));
        }
        if (path.startsWith("blocks/")) {
            return new ItemStack(AxonRegistryHelper.item(Identifier.fromNamespaceAndPath(table.getNamespace(), name)).orElse(Items.STONE));
        }
        if (path.startsWith("chests/")) {
            return new ItemStack(Items.CHEST);
        }
        if (path.startsWith("gameplay/fishing")) {
            return new ItemStack(Items.FISHING_ROD);
        }
        return new ItemStack(Items.PAPER);
    }

     
    public static String friendlyName(Identifier table) {
        String path = table.getPath();
        String name = path.substring(path.lastIndexOf('/') + 1);
        StringBuilder out = new StringBuilder();
        for (String word : name.split("_")) {
            if (word.isEmpty()) {
                continue;
            }
            if (!out.isEmpty()) {
                out.append(' ');
            }
            out.append(word.substring(0, 1).toUpperCase(Locale.ROOT)).append(word.substring(1));
        }
        if (path.startsWith("entities/") && path.indexOf('/') == path.lastIndexOf('/')) {
            out.append(" Drop");
        }
        return out.toString();
    }

     
    public static String percent(double value) {
        if (value >= 99.95) {
            return "100%";
        }
        return String.format(Locale.ROOT, "%.1f%%", value);
    }
}
