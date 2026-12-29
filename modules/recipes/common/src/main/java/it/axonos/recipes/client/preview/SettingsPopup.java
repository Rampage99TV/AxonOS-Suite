package it.axonos.recipes.client.preview;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import it.axonos.core.client.gui.AxonDrawHelper;
import it.axonos.core.client.gui.AxonTheme;
import it.axonos.core.util.AxonRegistryHelper;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;


final class SettingsPopup {

    private static final int PAD = 4;

    private static final int PANEL_TEXT = 0xFF404040;

    private static final int FIELD_TEXT = 0xFFE0E0E0;
    private static final int ROW_H = 14;
    private static final int BOX_W = 96;
    private static final int LABEL_MAX = 140;
    private static final Set<String> ID_KEYS = Set.of("item", "fluid", "id", "tag");

    private record Row(String label, EditBox box) {
    }

    private final String title;
    private final List<Row> rows = new ArrayList<>();
    private int x;
    private int y;
    private int w;
    private int h;
    private int labelW;

    private SettingsPopup(String title) {
        this.title = title;
    }


    static SettingsPopup forSlot(Font font, JsonObject obj, Runnable changed) {
        SettingsPopup popup = new SettingsPopup("Slot settings");
        String idKey = ID_KEYS.stream().filter(k -> obj.has(k) && obj.get(k).isJsonPrimitive()).findFirst().orElse(null);
        if (idKey != null) {
            String current = idKey.equals("tag") ? "#" + obj.get("tag").getAsString() : obj.get(idKey).getAsString();
            popup.add(font, idKey.equals("tag") ? "Tag / item" : "Item / #tag", current, text -> {
                if (text.isBlank()) {
                    return false;
                }
                ID_KEYS.forEach(obj::remove);
                if (text.startsWith("#")) {
                    obj.addProperty("tag", text.substring(1));
                } else {
                    String key = idKey.equals("tag") ? (!obj.has("amount") ? "item"
                        : AxonRegistryHelper.fluid(text).isPresent() ? "fluid" : "chemical") : idKey;
                    obj.addProperty(key, text);
                }
                changed.run();
                return true;
            });
        }
        popup.addPrimitives(font, obj, ID_KEYS, changed);
        return popup;
    }


    static SettingsPopup forRecipe(Font font, JsonObject recipe, Runnable changed) {
        SettingsPopup popup = new SettingsPopup("Recipe settings");
        popup.addPrimitives(font, recipe, Set.of("type"), changed);

        for (Map.Entry<String, JsonElement> entry : recipe.entrySet()) {
            if (entry.getValue().isJsonObject() && !looksLikeIngredient(entry.getValue().getAsJsonObject())
                && !entry.getKey().equals("key")) {
                popup.addPrimitives(font, entry.getValue().getAsJsonObject(), Set.of("type"), changed, entry.getKey() + ".");
            }
        }
        return popup;
    }

    private static boolean looksLikeIngredient(JsonObject obj) {
        return ID_KEYS.stream().anyMatch(obj::has) || obj.has("chemical") || obj.has("gas");
    }

    private void addPrimitives(Font font, JsonObject obj, Set<String> skip, Runnable changed) {
        addPrimitives(font, obj, skip, changed, "");
    }

    private void addPrimitives(Font font, JsonObject obj, Set<String> skip, Runnable changed, String prefix) {
        for (Map.Entry<String, JsonElement> entry : List.copyOf(obj.entrySet())) {
            String key = entry.getKey();
            if (skip.contains(key) || !entry.getValue().isJsonPrimitive()) {
                continue;
            }
            JsonPrimitive original = entry.getValue().getAsJsonPrimitive();
            add(font, prefix + key, original.getAsString(), text -> {
                JsonPrimitive value = parse(original, text);
                if (value == null) {
                    return false;
                }
                obj.add(key, value);
                changed.run();
                return true;
            });
        }
    }


    private static JsonPrimitive parse(JsonPrimitive original, String text) {
        String t = text.trim();
        if (original.isBoolean()) {
            return t.equalsIgnoreCase("true") || t.equalsIgnoreCase("false") ? new JsonPrimitive(Boolean.parseBoolean(t)) : null;
        }
        if (original.isNumber()) {
            try {
                if (t.contains(".") || t.contains("e") || t.contains("E")) {
                    return new JsonPrimitive(Double.parseDouble(t));
                }
                return new JsonPrimitive(Long.parseLong(t));
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return new JsonPrimitive(text);
    }

    private void add(Font font, String label, String value, java.util.function.Predicate<String> apply) {
        EditBox box = new EditBox(font, 0, 0, BOX_W, ROW_H - 2, Component.literal(label));
        box.setMaxLength(256);
        box.setValue(value);
        box.setResponder(text -> box.setTextColor(apply.test(text) ? FIELD_TEXT : AxonTheme.STATUS_CONFLICT));
        rows.add(new Row(label, box));
    }

    boolean isEmpty() {
        return rows.isEmpty();
    }

    List<EditBox> boxes() {
        return rows.stream().map(Row::box).toList();
    }


    void place(Font font, int mouseX, int mouseY, int screenW, int screenH) {


        int labelRoom = Math.max(40, Math.min(LABEL_MAX, screenW - 8 - 2 * PAD - 4 - BOX_W));
        labelW = Math.min(labelRoom, rows.stream().mapToInt(r -> font.width(r.label())).max().orElse(0));
        w = Math.min(screenW - 8, Math.max(font.width(title), labelW + 4 + BOX_W) + 2 * PAD);
        int maxRows = Math.max(1, (screenH - 8 - 2 * PAD - 12) / ROW_H);
        while (rows.size() > maxRows) {
            rows.remove(rows.size() - 1);
        }
        h = 2 * PAD + 12 + rows.size() * ROW_H;
        x = Math.max(4, Math.min(mouseX, screenW - w - 4));
        y = Math.max(4, Math.min(mouseY + 4, screenH - h - 4));
        for (int i = 0; i < rows.size(); i++) {
            EditBox box = rows.get(i).box();
            box.setX(x + PAD + labelW + 4);
            box.setY(y + PAD + 12 + i * ROW_H);
        }
    }

    boolean contains(double mouseX, double mouseY) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    void render(GuiGraphics g, Font font, int mouseX, int mouseY, float partialTick) {
        g.pose().pushPose();
        g.pose().translate(0, 0, 400);
        ViewerEditScreen.drawJeiPanel(g, x, y, w, h);
        AxonDrawHelper.drawFlatText(g, font, AxonDrawHelper.ellipsize(font, title, w - 2 * PAD), x + PAD, y + PAD + 1, PANEL_TEXT);
        String hoveredLabel = null;
        for (Row row : rows) {
            String label = AxonDrawHelper.ellipsize(font, row.label(), labelW);
            int ly = row.box().getY() + 2;
            AxonDrawHelper.drawFlatText(g, font, label, x + PAD, ly, PANEL_TEXT);
            if (!label.equals(row.label()) && mouseX >= x + PAD && mouseX < x + PAD + labelW && mouseY >= ly - 2 && mouseY < ly + 10) {
                hoveredLabel = row.label();
            }
            row.box().render(g, mouseX, mouseY, partialTick);
        }
        if (hoveredLabel != null) {

            g.renderTooltip(font, Component.literal(hoveredLabel), mouseX, mouseY);
        }
        g.pose().popPose();
    }
}
