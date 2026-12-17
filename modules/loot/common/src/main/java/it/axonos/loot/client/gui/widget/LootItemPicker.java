package it.axonos.loot.client.gui.widget;

import it.axonos.core.client.gui.AxonButton;
import it.axonos.core.client.gui.AxonDrawHelper;
import it.axonos.core.client.gui.AxonSearchBox;
import it.axonos.core.client.gui.AxonTabBar;
import it.axonos.core.client.gui.AxonTheme;
import it.axonos.core.util.AxonRegistryHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;

 
public final class LootItemPicker {

     
    public record Frame(int x, int y, int w, int h) {
    }

     
    @FunctionalInterface
    public interface PickListener {
        void pick(String id, boolean tag);
    }

    private static final int MODE_ITEMS = 0;
    private static final int MODE_TAGS = 1;
    private static final int MODE_INVENTORY = 2;
    private static final int CELL = 18;
    private static final int TAG_ROW = 14;
    private static final int CONTROL = 20;

    private int mode = MODE_ITEMS;
    private String query = "";
    private int scroll;
    private List<Item> items = List.of();
    private List<String> tags = List.of();
    @Nullable
    private Frame list;
    @Nullable
    private PickListener listener;

     
    public void reset() {
        mode = MODE_ITEMS;
        query = "";
        scroll = 0;
        items = List.of();
        tags = List.of();
    }

     
    public void init(Consumer<AbstractWidget> host, Font font, Frame frame, int accentColor, PickListener onPick, Runnable onClose) {
        this.listener = onPick;
        int y = frame.y();
        AxonButton close = AxonButton.secondary(Component.literal("X"), b -> onClose.run());
        close.setHeight(CONTROL);
        close.setPosition(frame.x() + frame.w() - close.getWidth(), y);
        host.accept(close);
        AxonSearchBox search = new AxonSearchBox(font, frame.x(), y, frame.w() - close.getWidth() - 4, CONTROL,
            Component.literal(mode == MODE_TAGS ? "Search tags..." : "Search items..."));
        search.setValue(query);
        search.onQueryChanged(value -> {
            query = value;
            scroll = 0;
            refilter();
        });
        host.accept(search);
        search.setFocused(true);
        y += CONTROL + 4;
        AxonTabBar tabs = new AxonTabBar(frame.x(), y, frame.w(), CONTROL, accentColor)
            .addTab(new AxonTabBar.Tab(Component.literal("Items")))
            .addTab(new AxonTabBar.Tab(Component.literal("Tags")))
            .addTab(new AxonTabBar.Tab(Component.literal("Inventory")));
        tabs.setSelected(mode);
        tabs.onSelect(index -> {
            mode = index;
            scroll = 0;
            refilter();
        });
        host.accept(tabs);
        y += CONTROL + 4;
        list = new Frame(frame.x(), y, frame.w(), Math.max(CELL, frame.y() + frame.h() - y));
        refilter();
    }

    private void refilter() {
        String q = query.trim().toLowerCase(Locale.ROOT);
        if (mode == MODE_TAGS) {
            List<String> result = new ArrayList<>();
            for (TagKey<Item> tag : AxonRegistryHelper.allItemTags()) {
                String id = tag.location().toString();
                if (q.isEmpty() || id.contains(q)) {
                    result.add(id);
                }
            }
            tags = result;
            return;
        }
        List<Item> source;
        if (mode == MODE_INVENTORY) {
            Set<Item> unique = new LinkedHashSet<>();
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player != null) {
                Inventory inventory = minecraft.player.getInventory();
                for (int i = 0; i < inventory.getContainerSize(); i++) {
                    ItemStack stack = inventory.getItem(i);
                    if (!stack.isEmpty()) {
                        unique.add(stack.getItem());
                    }
                }
            }
            source = new ArrayList<>(unique);
        } else {
            source = AxonRegistryHelper.allItems().toList();
        }
        if (q.isEmpty()) {
            items = source;
            return;
        }
        List<Item> result = new ArrayList<>();
        for (Item item : source) {
            if (AxonRegistryHelper.itemId(item).toString().contains(q)
                || new ItemStack(item).getHoverName().getString().toLowerCase(Locale.ROOT).contains(q)) {
                result.add(item);
            }
        }
        items = result;
    }

    private int columns() {
        return list == null ? 1 : Math.max(1, list.w() / CELL);
    }

    private int visibleRows() {
        return list == null ? 0 : Math.max(1, list.h() / (mode == MODE_TAGS ? TAG_ROW : CELL));
    }

    private int totalRows() {
        return mode == MODE_TAGS ? tags.size() : (items.size() + columns() - 1) / columns();
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double scrollY) {
        Frame f = list;
        if (f == null || !AxonDrawHelper.isInside(mouseX, mouseY, f.x(), f.y(), f.w(), f.h())) {
            return false;
        }
        scroll = Math.max(0, Math.min(Math.max(0, totalRows() - visibleRows()), scroll - (int) Math.signum(scrollY) * 2));
        return true;
    }

     
    public boolean mouseClicked(double mouseX, double mouseY) {
        Frame f = list;
        if (f == null || listener == null || !AxonDrawHelper.isInside(mouseX, mouseY, f.x(), f.y(), f.w(), f.h())) {
            return false;
        }
        if (mode == MODE_TAGS) {
            int index = scroll + (int) ((mouseY - f.y()) / TAG_ROW);
            if (index >= 0 && index < tags.size()) {
                click();
                listener.pick(tags.get(index), true);
                return true;
            }
            return false;
        }
        int col = (int) ((mouseX - f.x()) / CELL);
        int row = (int) ((mouseY - f.y()) / CELL);
        if (col >= columns()) {
            return false;
        }
        int index = (scroll + row) * columns() + col;
        if (index >= 0 && index < items.size()) {
            click();
            listener.pick(AxonRegistryHelper.itemId(items.get(index)).toString(), false);
            return true;
        }
        return false;
    }

    private static void click() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    public void extractRenderState(GuiGraphicsExtractor graphics, Font font, int mouseX, int mouseY) {
        Frame f = list;
        if (f == null) {
            return;
        }
        AxonDrawHelper.drawPanel(graphics, f.x(), f.y(), f.w(), f.h(), AxonTheme.BG_ELEVATED, AxonTheme.BORDER_SUBTLE);
        AxonDrawHelper.enableScissor(graphics, f.x() + 1, f.y() + 1, f.w() - 2, f.h() - 2);
        int visible = visibleRows();
        if (mode == MODE_TAGS) {
            for (int i = 0; i < visible && scroll + i < tags.size(); i++) {
                int y = f.y() + i * TAG_ROW;
                String tag = tags.get(scroll + i);
                boolean hover = AxonDrawHelper.isInside(mouseX, mouseY, f.x(), y, f.w(), TAG_ROW);
                if (hover) {
                    AxonDrawHelper.fill(graphics, f.x() + 1, y, f.w() - 2, TAG_ROW, AxonTheme.BG_HOVER);
                }
                AxonDrawHelper.drawText(graphics, font, AxonDrawHelper.ellipsize(font, "#" + tag, f.w() - 8), f.x() + 4, y + 3,
                    hover ? AxonTheme.TEXT_PRIMARY : AxonTheme.TEXT_SECONDARY);
            }
            if (tags.isEmpty()) {
                AxonDrawHelper.drawText(graphics, font, "No tags", f.x() + 4, f.y() + 4, AxonTheme.TEXT_MUTED);
            }
        } else {
            int cols = columns();
            Item hovered = null;
            for (int row = 0; row < visible; row++) {
                for (int col = 0; col < cols; col++) {
                    int index = (scroll + row) * cols + col;
                    if (index >= items.size()) {
                        break;
                    }
                    int x = f.x() + col * CELL;
                    int y = f.y() + row * CELL;
                    if (AxonDrawHelper.isInside(mouseX, mouseY, x, y, CELL, CELL)) {
                        AxonDrawHelper.fill(graphics, x, y, CELL, CELL, AxonTheme.BG_HOVER);
                        hovered = items.get(index);
                    }
                    AxonDrawHelper.drawItem(graphics, new ItemStack(items.get(index)), x + 1, y + 1);
                }
            }
            if (items.isEmpty()) {
                AxonDrawHelper.drawText(graphics, font, mode == MODE_INVENTORY ? "Inventory is empty" : "No items", f.x() + 4, f.y() + 4,
                    AxonTheme.TEXT_MUTED);
            }
            if (hovered != null) {
                AxonDrawHelper.showTooltip(graphics, List.of(new ItemStack(hovered).getHoverName(),
                    Component.literal(AxonRegistryHelper.itemId(hovered).toString()).withColor(AxonTheme.TEXT_MUTED)));
            }
        }
        AxonDrawHelper.disableScissor(graphics);
    }
}
